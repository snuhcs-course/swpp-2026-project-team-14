"""Stateless chat previews. Only the existing POST /outfits/ saves a result."""
from __future__ import annotations

import json
import uuid
from datetime import date, datetime
from threading import BoundedSemaphore

from django.utils import timezone
from django.views.decorators.http import require_POST

from apps.body_profiles.profile import body_or_unknown
from apps.users.auth import require_auth
from apps.usage.recording import record_recommendations
from apps.wardrobe.models import Garment
from recommendation import chat_intent, chat_reasons, chat_save, intent, season, trip, weather
from recommendation.search import RecommendError, Request, recommend
from recommendation.stylist import _want_score
from recommendation.vocab import WARDROBE_CATEGORY

from . import views

SLOTS = ('top', 'bottom', 'outerwear')
DIRECTIONS = ('brighter', 'darker', 'warmer', 'cooler', 'formal', 'casual', 'looser', 'fitted', 'colorful', 'simpler', 'different')
OPPOSITES = [('brighter', 'darker'), ('warmer', 'cooler'), ('formal', 'casual'), ('looser', 'fitted'), ('colorful', 'simpler')]
SLOTS_GATE = BoundedSemaphore(2)


def read(data, request):
    body = body_or_unknown(request, data)
    profile = data.get('body') or {}
    current = views._strings(data.get('garment_ids'), 3, 40)
    locked = views._strings(data.get('locked_ids'), 3, 40)
    if not current or not set(locked) <= set(current):
        raise ValueError('Invalid current outfit or locks')
    directions = views._strings(data.get('directions'), 6, 20, DIRECTIONS)
    text = data.get('text', '')
    if not isinstance(text, str) or len(text) > 400 or not (text.strip() or directions):
        raise ValueError('A message or direction is required')
    history = data.get('history', [])
    if not isinstance(history, list) or len(history) > 6 or any(
        not isinstance(h, dict) or set(h) != {'role', 'text'} or h['role'] not in ('user', 'assistant')
        or not isinstance(h['text'], str) or len(h['text']) > 500 for h in history):
        raise ValueError('Invalid history')
    pref_fit = data.get('pref_fit', profile.get('preferred_fit', 'regular'))
    if pref_fit not in views.PREF_FITS:
        raise ValueError('Invalid fit')
    styles = views._strings(data.get('styles', profile.get('preferred_styles')), 6, 20, views.PROFILE_STYLES)
    temp, wet, context = views._weather(data)
    taste = views._preference(data.get('preference'))
    seen = views._strings(data.get('seen_keys'), views.MAX_SEEN, 400)
    return body, current, locked, directions, text.strip(), history, pref_fit, styles, temp, wet, context, taste, seen


def preview(garments, items, context, reasons=None, key=None):
    key = key or '+'.join(sorted(i.id for i in items))
    return {'id': str(uuid.uuid5(uuid.NAMESPACE_URL, 'stylemate/chat/' + key)), 'key': key,
            'source': 'chat', 'saved': False, 'name': '', 'score': None, 'components': {},
            'reasons': reasons or [], 'context': context, 'feedback': None, 'created_at': timezone.now().isoformat(),
            'items': [{'garment_id': i.id[2:], 'slot': views.SLOT_CODE[i.slot],
                       'name': garments[i.id[2:]].attributes.get('name', ''),
                       'image_url': f'/api/wardrobe/items/{i.id[2:]}/image/',
                       'note': i.fit_note or ''} for i in sorted(items, key=lambda i: views.SLOT_ORDER.index(views.SLOT_CODE[i.slot]))]}


def planned_weather(plan, temp, wet, context, notes, now=None):
    """The named day's forecast at the named place (Seoul when only a day is named) in place of the
    current weather. Without a place or a later day, or when the forecast is unavailable, the
    current weather stays and a note says why."""
    context = {**context, **({'occasion': plan.occasion} if plan.occasion else {})}
    today = (now or datetime.now(trip.KST)).astimezone(trip.KST).date()
    day = plan.day or today
    if not plan.place and day == today:
        return temp, wet, context
    place = plan.place or '서울'
    label = trip.day_label(day, today)
    if (day - today).days >= weather.FORECAST_DAYS:
        notes.append(f'{label} 예보는 아직 없어 지금 날씨로 골랐어요.')
        return temp, wet, context
    try:
        forecast = weather.daily(*(plan.coords or weather.SEOUL), day.isoformat(), timeout=5)
    except weather.WeatherError:
        notes.append(f'{label} {place} 예보를 가져오지 못해 지금 날씨로 골랐어요.')
        return temp, wet, context
    wet = '눈' if forecast.snow else '비' if forecast.rain else None
    sky = f'비 {forecast.rain_chance}%' if forecast.rain else '눈' if forecast.snow else forecast.label
    notes.append(f'{label} {place} 최저 {forecast.temp_min:.0f}° · 최고 {forecast.temp_max:.0f}° · {sky} 날씨에 맞춰 골랐어요.')
    if forecast.spread >= 10:
        notes.append(f'일교차가 {forecast.spread:.0f}°예요. 겉옷을 챙기세요.')
    temp = max(-40, min(50, forecast.apparent))
    return temp, wet, {**context, 'temp': temp, 'label': sky[:20], 'wet': wet,
                       'day': day.isoformat(), 'place': place}


@require_POST
@require_auth
def chat_view(request):
    try:
        data = views._read(request)
        args = read(data, request)
        garments = {str(g.id): g for g in Garment.objects.filter(user=request.user, saved=True)}
    except views.TooLarge:
        return views._error('BODY_TOO_LARGE', 413)
    except views.NotJson:
        return views._error('JSON_REQUIRED', 415)
    except (ValueError, KeyError, TypeError, UnicodeDecodeError, OverflowError):
        return views._error('INVALID_CHAT_REQUEST', 400, '코디와 수정 요청을 확인해 주세요.')
    if not SLOTS_GATE.acquire(blocking=False):
        return views._error('CHAT_BUSY', 429, '지금 대화 요청이 많아요. 30초쯤 뒤에 다시 보내 주세요.')
    try:
        response = process(garments, *args)
        payload = json.loads(response.content)
        if payload.get('status') == 'updated' and payload.get('outfit'):
            record_recommendations(request.user, [payload['outfit']['key']], data.get('seen_keys'), 'chat')
        return response
    except chat_intent.ChatModelError:
        return views._error('CHAT_MODEL_UNAVAILABLE', 503, '문장을 해석하는 AI가 잠시 응답하지 않아요. 입력창의 조건 선택으로 바꿔 보거나 30초쯤 뒤에 다시 보내 주세요.')
    finally:
        SLOTS_GATE.release()


def process(garments, body, current_ids, locked, directions, text, history, pref_fit, styles, temp, wet, context, taste, seen):
    if any(gid not in garments for gid in current_ids):
        return views._error('CURRENT_GARMENT_MISSING', 422, '수정 중인 옷이 삭제됐어요. 홈에서 코디를 다시 골라 주세요.')
    current = {garments[gid].attributes.get('category'): gid for gid in current_ids}
    if len(current) != len(current_ids) or not {'top', 'bottom'} <= set(current) or not set(current) <= set(SLOTS):
        return views._error('INVALID_OUTFIT', 400)
    items = [i for i in (views._garment_item(g, body) for g in garments.values()) if i]
    by_id = {i.id[2:]: i for i in items}
    before = {slot: by_id[gid] for slot, gid in current.items()}
    # "코디북에 저장해줘" is read by rules; what is left (if anything) is the edit request (issue #131).
    save_action, text = chat_save.read(text)
    only_save = not text and not [d for d in directions if d != 'different']
    if save_action == chat_save.UNSAVE:
        # Chat only saves; taking a save back stays with the star in the top bar. Read anyway, so that
        # "저장 취소해줘" is never taken for a save.
        save_action = None
        if only_save:
            return views._json({'status': 'clarify', 'outfit': None, 'changed_ids': [], 'locked_ids': locked,
                                'unlock_ids': [], 'notes': [], 'parsed_by': 'rules', 'save_action': None,
                                'message': '코디북에서 빼려면 오른쪽 위 별을 다시 눌러 주세요.'})
    if save_action and only_save:
        return views._json({'status': save_action, 'outfit': None, 'changed_ids': [], 'locked_ids': locked,
                            'unlock_ids': [], 'notes': [], 'parsed_by': 'rules', 'save_action': save_action,
                            'message': '지금 코디를 코디북에 저장했어요. 오른쪽 위 별로 확인할 수 있어요.'})
    extraction, parsed_by, notice = (chat_intent.parse(text, {
        'current': [{'slot': slot, 'name': i.name} for slot, i in before.items()],
        'locked_slots': [slot for slot, gid in current.items() if gid in locked], 'history': history,
        'wardrobe': [{'id': i.id[2:], 'slot': views.SLOT_CODE[i.slot], 'name': i.name,
                      'category': i.attrs.get('카테고리'), 'color': i.attrs.get('색상'),
                      'fit': i.attrs.get('핏'),
                      'sleeve': (garments[i.id[2:]].labels or {}).get('sleeve')}
                     for i in items[:100]],
    }) if text else (chat_intent.empty(), 'buttons', None))
    notes = [notice] if notice else []
    def response(status, message, **extra):
        # A save asked together with an edit applies to the edited outfit, so only once it exists.
        if save_action and status != 'updated':
            extra['notes'] = [*extra.get('notes', notes), '코디가 바뀌지 않아 코디북에는 저장하지 않았어요.']
        return views._json({'status': status, 'message': message, 'outfit': None, 'changed_ids': [],
                            'locked_ids': locked, 'unlock_ids': [], 'notes': notes, 'parsed_by': parsed_by,
                            'save_action': save_action if status == 'updated' else None, **extra})
    if extraction['action'] == 'undo':
        return response('undo', '이전 코디로 되돌릴게요.')
    if extraction['action'] == 'clarify':
        return response('clarify', extraction['question'] or '어떤 부분을 바꾸고 싶으세요?')
    extraction['wants'] += [{'slot': None, 'want': d} for d in directions if d != 'different']
    wants_set = {w['want'] for w in extraction['wants']}
    if any(a in wants_set and b in wants_set for a, b in OPPOSITES):
        return response('clarify', '서로 반대인 수정 조건이 있어요. 원하는 방향을 하나만 골라 주세요.')
    plan = trip.parse(text) if text else trip.Trip()
    occasion_want = intent.OCCASION_WANTS.get(plan.occasion)
    if occasion_want and occasion_want not in wants_set and not any(
            {occasion_want, w} in ({a, b} for a, b in OPPOSITES) for w in wants_set):
        extraction['wants'].append({'slot': None, 'want': occasion_want})
        wants_set.add(occasion_want)
    temp, wet, context = planned_weather(plan, temp, wet, context, notes)
    target_ids = extraction['target_garment_ids']
    if any(gid not in by_id for gid in target_ids):
        return response('clarify', '말씀하신 옷을 찾지 못했어요. 옷장에 등록한 이름으로 알려 주세요.')
    targets = {views.SLOT_CODE[by_id[gid].slot]: gid for gid in target_ids}
    if len(targets) != len(target_ids):
        return response('clarify', '같은 종류의 옷은 한 벌만 골라 주세요.')
    requested = set(extraction['change_slots']) | set(targets)
    conflict = [gid for slot, gid in current.items() if gid in locked and slot in requested]
    if conflict:
        names = ' · '.join(garments[gid].attributes['name'] for gid in conflict)
        return response('unlock', f'{names}도 다른 옷으로 바꿔 볼까요?', unlock_ids=conflict)
    kept = {slot for slot in extraction['keep_slots'] if slot in current}
    if requested & kept:
        return response('clarify', '그대로 입을 옷과 바꿀 옷을 다시 골라 주세요.')
    if extraction['remove_outerwear'] and 'outerwear' not in current:
        return response('unchanged', '지금 코디에는 아우터가 없어요.')
    adding_slots = requested - set(current)
    # An explicit single-slot edit also fixes every unrequested slot for this turn.
    fixed_slots = {slot for slot, gid in current.items() if gid in locked} | kept
    if requested:
        fixed_slots |= set(current) - requested
    fixed = {WARDROBE_CATEGORY[slot]: 'w:' + current[slot] for slot in fixed_slots}
    fixed.update({WARDROBE_CATEGORY[slot]: 'w:' + gid for slot, gid in targets.items()})
    if set(current) <= fixed_slots and not adding_slots:
        if locked:
            return response('unlock', '지금 옷은 모두 그대로 입도록 선택되어 있어요. 다른 옷으로도 바꿔 볼까요?',
                            unlock_ids=locked)
        return response('clarify', '지금 입은 옷은 모두 유지하는 요청이에요. 추가할 옷이나 바꿀 부분을 알려 주세요.')
    if extraction['remove_outerwear'] and 'outerwear' in fixed_slots:
        return response('unlock', '선택한 아우터도 빼 볼까요?', unlock_ids=[current['outerwear']])
    # Textual keep constraints apply to this edit only. Persistent locks are user-owned.
    new_locked = list(locked)
    allowed = []
    for item in items:
        slot = views.SLOT_CODE[item.slot]
        if slot in fixed_slots:
            if item.id[2:] == current[slot]:
                allowed.append(item)
            continue
        if requested and slot not in requested and slot not in current:
            continue
        if extraction['remove_outerwear'] and slot == 'outerwear':
            continue
        if slot in targets and item.id[2:] != targets[slot]:
            continue
        color = item.attrs.get('색상')
        if color in extraction['avoid_colors'] or (extraction['target_colors'] and color not in extraction['target_colors']):
            continue
        allowed.append(item)
    # Colour/fit/style requests should not silently return an opposite direction.
    by_slot = {s: [i for i in allowed if i.slot == s] for s in WARDROBE_CATEGORY.values()}
    for slot in by_slot:
        if slot in fixed:
            continue
        wishes = [w['want'] for w in extraction['wants'] if w['slot'] in (None, views.SLOT_CODE[slot])]
        for want in wishes:
            if want in ('warmer', 'cooler'):
                continue
            positive = [i for i in by_slot[slot] if _want_score(want, i, before.get(views.SLOT_CODE[slot])) > 0]
            by_slot[slot] = positive
    allowed = [i for pool in by_slot.values() for i in pool]
    if 'outerwear' in adding_slots and not by_slot.get(WARDROBE_CATEGORY['outerwear']):
        return response('unchanged', '옷장에서 조건에 맞는 아우터를 찾지 못했어요. 아우터를 등록하거나 조건을 바꿔 주세요.')
    shift = 5 if 'warmer' in wants_set else -5 if 'cooler' in wants_set else 0
    try:
        result = recommend(views.models(), Request(body=body, pref_fit=pref_fit, styles=styles,
            temp=max(-40, min(50, temp - shift)), wet=wet, mode='wardrobe', wardrobe=allowed,
            preference=taste, seen_outfits=list(dict.fromkeys([*seen, '+'.join(sorted('w:' + gid for gid in current_ids))])),
            count=5, fixed=fixed, required_slots={WARDROBE_CATEGORY[s] for s in adding_slots},
            directions={s: [w['want'] for w in extraction['wants']
                    if w['slot'] in (None, views.SLOT_CODE[s])] for s in by_slot}))
    except RecommendError:
        return response('unchanged', '지금 옷장에는 조건에 맞는 다른 코디가 없어요. 조건이나 그대로 입을 옷의 선택을 바꿔 보세요.', locked_ids=new_locked)
    choices = [o for o in result['outfits'] if {'상의', '하의'} <= {i['slot'] for i in o['items']}
               and all(any(i['id'] == gid for i in o['items']) for gid in fixed.values())]
    if not choices:
        return response('unchanged', '그대로 입을 옷을 포함한 다른 코디를 찾지 못했어요. 조건이나 선택한 옷을 바꿔 보세요.', locked_ids=new_locked)
    changed = next((o for o in choices if {i['id'][2:] for i in o['items']} != set(current_ids)), None)
    if changed is None:
        return response('unchanged', '현재 코디가 조건에 가장 가까워요. 다른 조건으로 바꿔 볼까요?', locked_ids=new_locked)
    selected = [by_id[i['id'][2:]] for i in changed['items']]
    changed_ids = [i.id[2:] for i in selected if i.id[2:] not in current_ids]
    removed = [slot for slot, gid in current.items() if gid not in {i.id[2:] for i in selected} and slot == 'outerwear' and extraction['remove_outerwear']]
    descriptions = [f'{views.SLOT_CODE[i.slot]}' for i in selected if i.id[2:] in changed_ids]
    labels = {'top': '상의', 'bottom': '하의', 'outerwear': '아우터'}
    message = ' · '.join(labels[s] for s in descriptions) + '를 바꿨어요.' if descriptions else '아우터를 뺐어요.'
    if removed and descriptions:
        message += ' 아우터는 뺐어요.'
    if new_locked:
        message += ' 잠근 옷은 그대로 유지했어요.'
    planned = None
    if context.get('place') and context.get('day'):
        today = datetime.now(trip.KST).date()
        planned = f"{trip.day_label(date.fromisoformat(context['day']), today)} {context['place']}"
    changes = chat_reasons.reasons(before, selected, extraction['wants'], target_colors=extraction['target_colors'],
                                   avoid_colors=extraction['avoid_colors'], targets=targets, requested=requested,
                                   removed_outerwear=bool(removed), plan_label=planned)
    context = {**context, 'pref_fit': pref_fit, 'styles': styles}
    out = preview(garments, selected, context, changed['reasons'], changed['key'])
    return response('updated', message, outfit=out, changed_ids=changed_ids, locked_ids=new_locked,
                    notes=notes + result['notes'], changes=changes)
