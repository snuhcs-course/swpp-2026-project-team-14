import json
from datetime import datetime, timedelta
from unittest.mock import patch

from django.test import TestCase

from apps.users.auth import issue_token
from apps.users.models import User
from apps.wardrobe.models import Garment
from recommendation import chat_intent, trip, weather
from .models import Outfit
from .tests import BODY, garment


class ChatFixture(TestCase):
    def setUp(self):
        self.user = User.objects.create_user('chat_owner', 'test-password')
        _, token = issue_token(self.user)
        self.client.defaults['HTTP_AUTHORIZATION'] = f'Bearer {token}'
        self.top = garment(self.user, '검정 티', 'top', 'tshirt', '#202020', chest_width_half=55, total_length=65, sleeve_length=20)
        self.bright = garment(self.user, '흰 셔츠', 'top', 'shirt', '#FFFFFF', chest_width_half=55, total_length=68, sleeve_length=60)
        self.bottom = garment(self.user, '슬랙스', 'bottom', 'slacks', '#202020', hip_width_half=55, inseam=72)
        self.jeans = garment(self.user, '청바지', 'bottom', 'jeans', '#3975C6', hip_width_half=55, inseam=72)
        self.outer = garment(self.user, '코트', 'outerwear', 'coat', '#795548', chest_width_half=60, total_length=100)
        self.ids = [str(self.top.id), str(self.bottom.id)]

    def post(self, **changes):
        payload = dict(body=BODY, temp=16, garment_ids=self.ids, locked_ids=[], directions=['brighter'])
        return self.client.post('/api/outfits/chat/', json.dumps(payload | changes), content_type='application/json')


class ChatApiTests(ChatFixture):

    def test_button_locks_and_preview_do_not_save(self):
        with patch('recommendation.chat_intent.parse', side_effect=AssertionError('buttons must not call AI')):
            response = self.post(locked_ids=[str(self.bottom.id)])
        self.assertEqual(response.status_code, 200)
        data = response.json()
        self.assertEqual(data['status'], 'updated')
        self.assertEqual({i['garment_id'] for i in data['outfit']['items'] if i['slot'] == 'bottom'}, {str(self.bottom.id)})
        self.assertIn(str(self.bright.id), data['changed_ids'])
        # why it changed: the requested direction and the colour that moved
        self.assertEqual(data['changes'], [{'slot': 'top', 'from': '검정 티', 'to': '흰 셔츠',
                                            'reason': '요청하신 더 밝은 색으로 바꿨어요 (블랙 → 화이트).'}])
        self.assertFalse(Outfit.objects.exists())

    def test_works_without_a_body_profile(self):
        for body in (None, {'preferred_fit': 'regular', 'preferred_styles': []}):
            response = self.post(body=body, locked_ids=[str(self.bottom.id)])
            self.assertEqual(response.status_code, 200, body)
            self.assertEqual(response.json()['status'], 'updated')

    def test_locked_outer_survives_hot_weather_with_complete_outfit(self):
        response = self.post(garment_ids=self.ids + [str(self.outer.id)], locked_ids=[str(self.outer.id), str(self.bottom.id)], temp=30)
        self.assertEqual(response.status_code, 200)
        data = response.json()
        self.assertEqual(data['status'], 'updated')
        self.assertEqual({i['slot'] for i in data['outfit']['items']}, {'outerwear', 'top', 'bottom'})
        self.assertIn(str(self.outer.id), {i['garment_id'] for i in data['outfit']['items']})

    def test_free_text_requests_unlock_before_change(self):
        parsed = chat_intent.empty() | {'change_slots': ['bottom'], 'wants': [{'slot': 'bottom', 'want': 'casual'}]}
        with patch('recommendation.chat_intent.parse', return_value=(parsed, 'gemini', None)):
            data = self.post(locked_ids=[str(self.bottom.id)], directions=[], text='바지도 바꿔줘').json()
        self.assertEqual(data['status'], 'unlock')
        self.assertEqual(data['unlock_ids'], [str(self.bottom.id)])
        self.assertIsNone(data['outfit'])

    def test_clarification_answer_keeps_history_and_provides_confirmed_sleeve_options(self):
        self.bright.labels = {'sleeve': '긴팔'}
        self.bright.save(update_fields=['labels'])
        history = [{'role': 'user', 'text': 'long sleeves'},
                   {'role': 'assistant', 'text': '어떤 종류의 긴팔 상의를 원하세요?'}]
        parsed = chat_intent.empty() | {'target_garment_ids': [str(self.bright.id)]}
        with patch('recommendation.chat_intent.parse', return_value=(parsed, 'gemini', None)) as parse:
            response = self.post(text='anything', directions=[], history=history,
                                 locked_ids=[str(self.bottom.id)])
        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.json()['status'], 'updated')
        self.assertEqual(response.json()['changed_ids'], [str(self.bright.id)])
        text, context = parse.call_args.args
        self.assertEqual(text, 'anything')
        self.assertEqual(context['history'], history)
        inventory = {row['id']: row for row in context['wardrobe']}
        self.assertEqual(inventory[str(self.bright.id)]['sleeve'], '긴팔')
        self.assertIsNone(inventory[str(self.top.id)]['sleeve'])
        self.assertEqual(context['locked_slots'], ['bottom'])
        self.assertFalse(Outfit.objects.exists())

    def test_the_only_matching_current_garment_is_reported_as_unchanged(self):
        parsed = chat_intent.empty() | {'target_garment_ids': [str(self.top.id)]}
        with patch('recommendation.chat_intent.parse', return_value=(parsed, 'gemini', None)):
            data = self.post(text='anything', directions=[], locked_ids=[str(self.bottom.id)]).json()
        self.assertEqual(data['status'], 'unchanged')
        self.assertIsNone(data['outfit'])
        self.assertEqual(data['locked_ids'], [str(self.bottom.id)])

    def test_text_keep_applies_to_this_edit_without_creating_a_lock(self):
        parsed = chat_intent.empty() | {'change_slots': ['top'], 'keep_slots': ['bottom'],
                                      'wants': [{'slot': 'top', 'want': 'brighter'}]}
        with patch('recommendation.chat_intent.parse', return_value=(parsed, 'gemini', None)):
            data = self.post(directions=[], text='바지는 그대로, 상의만 밝게').json()
        self.assertEqual(data['status'], 'updated')
        self.assertEqual(data['locked_ids'], [])
        self.assertEqual({i['garment_id'] for i in data['outfit']['items'] if i['slot'] == 'bottom'}, {str(self.bottom.id)})
        self.assertEqual(data['changed_ids'], [str(self.bright.id)])

    def test_all_locked_or_no_matching_clothes_never_unlock(self):
        data = self.post(locked_ids=self.ids).json()
        self.assertEqual(data['status'], 'unlock')
        self.assertEqual(data['unlock_ids'], self.ids)
        self.assertEqual(data['locked_ids'], self.ids)
        self.assertIsNone(data['outfit'])
        data = self.post(locked_ids=[str(self.bottom.id)], directions=['colorful']).json()
        self.assertEqual(data['status'], 'unchanged')
        self.assertIsNone(data['outfit'])
        self.assertEqual(data['locked_ids'], [str(self.bottom.id)])

    def test_add_outerwear_keeps_all_locked_current_garments(self):
        parsed = chat_intent.empty() | {'change_slots': ['outerwear']}
        with patch('recommendation.chat_intent.parse', return_value=(parsed, 'gemini', None)):
            data = self.post(text='아우터 추가해줘', directions=[], locked_ids=self.ids).json()
        self.assertEqual(data['status'], 'updated')
        self.assertEqual({item['garment_id'] for item in data['outfit']['items']},
                         set(self.ids + [str(self.outer.id)]))
        self.assertEqual(data['locked_ids'], self.ids)
        self.assertEqual(data['changed_ids'], [str(self.outer.id)])
        self.assertFalse(Outfit.objects.exists())

    def test_add_outerwear_without_a_candidate_does_not_unlock_or_replace_current_garments(self):
        self.outer.delete()
        parsed = chat_intent.empty() | {'change_slots': ['outerwear']}
        with patch('recommendation.chat_intent.parse', return_value=(parsed, 'gemini', None)):
            data = self.post(text='아우터 추가해줘', directions=[], locked_ids=self.ids).json()
        self.assertEqual(data['status'], 'unchanged')
        self.assertEqual(data['locked_ids'], self.ids)
        self.assertIsNone(data['outfit'])
        self.assertFalse(Outfit.objects.exists())

    def test_missing_garment_and_invalid_requests(self):
        self.assertEqual(self.post(locked_ids=[str(self.bright.id)]).status_code, 400)
        self.assertEqual(self.post(directions=['invented']).status_code, 400)
        self.assertEqual(self.post(text='a' * 401).status_code, 400)
        self.top.delete()
        self.assertEqual(self.post().status_code, 422)

    def test_model_failure_is_retryable_and_does_not_modify_database(self):
        with patch('recommendation.chat_intent.parse', side_effect=chat_intent.ChatModelError):
            response = self.post(text='상의만 화사하게', directions=[])
        self.assertEqual(response.status_code, 503)
        self.assertFalse(Outfit.objects.exists())
        self.assertEqual(Garment.objects.count(), 5)

    def test_negated_colour_is_not_selected(self):
        parsed = chat_intent.empty() | {'change_slots': ['top'], 'avoid_colors': ['블랙']}
        with patch('recommendation.chat_intent.parse', return_value=(parsed, 'gemini', None)):
            data = self.post(text='검정 상의는 싫어', directions=[]).json()
        self.assertEqual(data['status'], 'updated')
        self.assertNotIn(str(self.top.id), {i['garment_id'] for i in data['outfit']['items']})

    def test_save_retry_returns_same_saved_chat_outfit(self):
        payload = {'garment_ids': self.ids, 'source': 'chat', 'context': {'chat_save_id': 'retry-token'}}
        first = self.client.post('/api/outfits/', json.dumps(payload), content_type='application/json')
        second = self.client.post('/api/outfits/', json.dumps(payload), content_type='application/json')
        self.assertEqual(first.status_code, 201)
        self.assertEqual(second.status_code, 200)
        self.assertEqual(first.json()['id'], second.json()['id'])
        self.assertEqual(Outfit.objects.count(), 1)

    def test_account_chat_cannot_use_another_accounts_clothes(self):
        other = User.objects.create_user('another_chat_owner', 'test-password')
        other_top = garment(other, '다른 계정 티', 'top', 'tshirt', '#FFFFFF')
        other_bottom = garment(other, '다른 계정 바지', 'bottom', 'jeans', '#3975C6')
        response = self.post(garment_ids=[str(other_top.id), str(other_bottom.id)])
        self.assertEqual(response.status_code, 422)

    def test_chat_requires_login_and_guest_preview_is_removed(self):
        self.client.defaults.pop('HTTP_AUTHORIZATION')
        self.assertEqual(self.post().status_code, 401)
        self.assertEqual(self.client.post('/api/outfits/preview/chat/').status_code, 404)
        self.assertFalse(Outfit.objects.exists())

    def test_schema_rejects_invented_or_conflicting_values(self):
        with self.assertRaises(ValueError):
            chat_intent.validate(chat_intent.empty() | {'change_slots': ['shoes']})
        with self.assertRaises(ValueError):
            chat_intent.validate(chat_intent.empty() | {'change_slots': ['top'], 'keep_slots': ['top']})

    def test_named_garment_is_used_and_unasked_slots_stay(self):
        parsed = chat_intent.empty() | {'target_garment_ids': [str(self.jeans.id)]}
        with patch('recommendation.chat_intent.parse', return_value=(parsed, 'gemini', None)):
            data = self.post(text='하의를 청바지로 바꿔줘', directions=[]).json()
        self.assertEqual(data['status'], 'updated')
        self.assertEqual({i['garment_id'] for i in data['outfit']['items']}, {str(self.top.id), str(self.jeans.id)})

    def test_removing_outerwear_does_not_replace_other_slots(self):
        parsed = chat_intent.empty() | {'change_slots': ['outerwear'], 'remove_outerwear': True}
        with patch('recommendation.chat_intent.parse', return_value=(parsed, 'gemini', None)):
            data = self.post(garment_ids=self.ids + [str(self.outer.id)], text='겉옷은 빼줘', directions=[]).json()
        self.assertEqual(data['status'], 'updated')
        self.assertEqual({i['garment_id'] for i in data['outfit']['items']}, set(self.ids))

    def test_model_inferred_keep_does_not_relock_a_manually_unlocked_item(self):
        parsed = chat_intent.empty() | {'change_slots': ['top'], 'keep_slots': ['bottom'],
                                      'target_garment_ids': [str(self.bright.id)]}
        history = [{'role': 'user', 'text': 'I want skirts'},
                   {'role': 'assistant', 'text': '현재 치마가 없어요.'}]
        with patch('recommendation.chat_intent.parse', return_value=(parsed, 'gemini', None)):
            data = self.post(garment_ids=self.ids + [str(self.outer.id)],
                locked_ids=[str(self.outer.id)], text="ok I don't want knit", directions=[], history=history).json()
        self.assertEqual(data['status'], 'updated')
        self.assertEqual(data['locked_ids'], [str(self.outer.id)])
        current_ids = [i['garment_id'] for i in data['outfit']['items']]
        # The next turn can change the bottom with no unlock confirmation.
        parsed = chat_intent.empty() | {'target_garment_ids': [str(self.jeans.id)]}
        with patch('recommendation.chat_intent.parse', return_value=(parsed, 'gemini', None)):
            following = self.post(garment_ids=current_ids, locked_ids=data['locked_ids'],
                text='하의를 청바지로 바꿔줘', directions=[]).json()
        self.assertEqual(following['status'], 'updated')
        self.assertEqual(following['locked_ids'], [str(self.outer.id)])
        self.assertIn(str(self.jeans.id), following['changed_ids'])


class ChatTripTests(ChatFixture):
    """Days, places and plans named in chat ("내일 부산 여행")."""

    def forecast(self, day, **changes):
        values = dict(day=day.isoformat(), temp_min=6.0, temp_max=17.0, apparent_min=3.0, apparent_max=15.0,
                      rain_chance=70, rain=True, snow=False, label='흐림')
        return weather.DayForecast(**(values | changes))

    def ask(self, text, parsed=None, **daily):
        parsed = parsed or chat_intent.empty()
        with patch('recommendation.chat_intent.parse', return_value=(parsed, 'gemini', None)), \
                patch('recommendation.weather.daily', **daily) as lookup:
            return self.post(text=text, directions=[]).json(), lookup

    def test_named_place_and_day_use_that_forecast(self):
        tomorrow = datetime.now(trip.KST).date() + timedelta(days=1)
        data, lookup = self.ask('내일 부산 여행 가는데 뭐 입지?', return_value=self.forecast(tomorrow))
        lookup.assert_called_once_with(*trip.PLACES['부산'], tomorrow.isoformat(), timeout=5)
        self.assertEqual(data['status'], 'updated')
        self.assertTrue(any('부산 최저 6° · 최고 17° · 비 70%' in n for n in data['notes']))
        self.assertTrue(any('일교차가 11°' in n for n in data['notes']))
        context = data['outfit']['context']
        self.assertEqual((context['place'], context['day'], context['temp'], context['wet'], context['occasion']),
                         ('부산', tomorrow.isoformat(), 9.0, '비', '여행'))

    def test_day_without_place_uses_seoul_and_today_alone_keeps_current_weather(self):
        later = datetime.now(trip.KST).date() + timedelta(days=2)
        data, lookup = self.ask('모레 출근할 때 입을 거', return_value=self.forecast(later, rain=False, rain_chance=10))
        lookup.assert_called_once_with(*weather.SEOUL, later.isoformat(), timeout=5)
        self.assertEqual(data['outfit']['context']['place'], '서울')
        _, lookup = self.ask('오늘 상의만 밝게', chat_intent.empty() | {'wants': [{'slot': 'top', 'want': 'brighter'}]})
        lookup.assert_not_called()

    def test_unavailable_or_too_far_forecast_keeps_current_weather_with_a_note(self):
        data, _ = self.ask('내일 제주 여행', side_effect=weather.WeatherError('down'))
        self.assertEqual(data['status'], 'updated')
        self.assertIn('제주 예보를 가져오지 못해 지금 날씨로 골랐어요.', data['notes'][0])
        self.assertEqual(data['outfit']['context']['temp'], 16)
        data, lookup = self.ask('30일 뒤 결혼식 하객룩')
        lookup.assert_not_called()
        self.assertIn('예보는 아직 없어 지금 날씨로 골랐어요.', data['notes'][0])

    def test_occasion_adds_a_direction_unless_the_request_says_the_opposite(self):
        tomorrow = datetime.now(trip.KST).date() + timedelta(days=1)
        data, _ = self.ask('내일 면접 보러 가', return_value=self.forecast(tomorrow, rain=False))
        self.assertEqual(data['status'], 'updated')
        self.assertIn(str(self.bright.id), {i['garment_id'] for i in data['outfit']['items']})
        casual = chat_intent.empty() | {'wants': [{'slot': None, 'want': 'casual'}]}
        data, _ = self.ask('결혼식인데 편하게', casual)
        self.assertNotEqual(data['status'], 'clarify')

    def test_buttons_never_look_up_a_forecast(self):
        with patch('recommendation.weather.daily') as lookup:
            self.post()
        lookup.assert_not_called()


class ChatSaveTests(ChatFixture):
    """"코디북에 저장해줘" in chat (issue #131): read by rules; the app does the save itself."""

    def test_a_save_request_needs_no_model_and_saves_nothing_on_the_server(self):
        with patch('recommendation.chat_intent.parse', side_effect=AssertionError('a save needs no AI')):
            data = self.post(text='코디북에 저장해줘', directions=[]).json()
            self.assertEqual((data['status'], data['save_action'], data['parsed_by']), ('save', 'save', 'rules'))
            self.assertIsNone(data['outfit'])
            # Chat only saves: taking it back is the star's job, and the phrase is never read as a save.
            data = self.post(text='저장 취소해줘', directions=[]).json()
            self.assertEqual((data['status'], data['save_action']), ('clarify', None))
            self.assertIn('별', data['message'])
        self.assertFalse(Outfit.objects.exists())

    def test_an_edit_with_a_save_edits_first_and_asks_to_save_the_result(self):
        parsed = chat_intent.empty() | {'change_slots': ['top'], 'wants': [{'slot': 'top', 'want': 'brighter'}]}
        with patch('recommendation.chat_intent.parse', return_value=(parsed, 'gemini', None)) as parse:
            data = self.post(text='상의 밝게 바꾸고 저장해줘', directions=[]).json()
        self.assertEqual(parse.call_args.args[0], '상의 밝게 바꾸고')  # the save phrase never reaches the model
        self.assertEqual((data['status'], data['save_action']), ('updated', 'save'))
        self.assertIn(str(self.bright.id), {i['garment_id'] for i in data['outfit']['items']})

    def test_a_save_with_a_failed_edit_says_nothing_was_saved(self):
        parsed = chat_intent.empty() | {'action': 'clarify', 'question': '어떤 색으로 바꿀까요?'}
        with patch('recommendation.chat_intent.parse', return_value=(parsed, 'gemini', None)):
            data = self.post(text='색 바꾸고 저장해줘', directions=[]).json()
        self.assertEqual(data['status'], 'clarify')
        self.assertIsNone(data['save_action'])
        self.assertIn('코디북에는 저장하지 않았어요', ' '.join(data['notes']))

    def test_a_save_with_direction_buttons_edits_then_saves(self):
        with patch('recommendation.chat_intent.parse', side_effect=AssertionError('buttons and a save need no AI')):
            data = self.post(text='저장해줘', directions=['brighter'], locked_ids=[str(self.bottom.id)]).json()
        self.assertEqual((data['status'], data['save_action']), ('updated', 'save'))

    def test_negation_and_saved_outfit_references_reach_the_parser_without_saving(self):
        parsed = chat_intent.empty() | {'action': 'clarify', 'question': '요청을 확인해 주세요.'}
        for text in ('저장하지마', '코디북에 저장하지마', '코디북에 저장된 코디처럼 바꿔줘'):
            with self.subTest(text=text), patch('recommendation.chat_intent.parse', return_value=(parsed, 'rules', None)) as parse:
                data = self.post(text=text, directions=[]).json()
                self.assertEqual(data['status'], 'clarify')
                self.assertIsNone(data['save_action'])
                self.assertEqual(parse.call_args.args[0], text)
        self.assertFalse(Outfit.objects.exists())
