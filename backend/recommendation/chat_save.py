# AI-generated with Claude Code (Claude Opus 5.5), 2026-12-01, reviewed by Dongkun Moon
"""Saving to the 코디북 from chat (issue #131): "코디북에 저장해줘", "이거 담아줘", "저장 취소해줘".

Read by rules, not by the language model: the phrases are few and fixed, a save must never be a model
guess, and a pure save request then needs no model call at all. What is left after the save phrase is
the edit request, if any ("밝게 바꾸고 저장해줘" → edit "밝게 바꾸고", then save the result).
"""

from __future__ import annotations

import re

SAVE, UNSAVE = 'save', 'unsave'

_BOOK = r'(?:코디\s*북|코디북|북마크)'
# "저장 취소", "코디북에서 빼줘", "저장한 거 지워줘": taking a save back. Checked first.
_UNSAVE = re.compile(
    rf'(?:{_BOOK}\s*(?:에서|에선)?\s*(?:빼|삭제|지워|없애|제외|내려)\S*'
    r'|저장(?:한\s*(?:거|것|코디)?\s*)?\s*(?:취소|해제|삭제|지워|빼|안\s*할)\S*'
    r'|찜\s*(?:취소|해제)\S*)')
# Match requests, not arbitrary suffixes such as "저장하지마", "저장된" or "찜닭".
_PLEASE = r'(?:\s*좀)?\s*(?:줘(?:요)?|주세요|줄래(?:요)?|주라|주십시오)'
_DO = rf'(?:\s*좀\s*)?(?:해(?:{_PLEASE}|요)?|하고|하기|하자)?'
_BOUNDARY = r'(?=$|[\s.,!?~])'
_SAVE = re.compile(
    rf'(?:{_BOOK}\s*(?:에|으로|로)?\s*'
    rf'(?:(?:저장|추가|보관|킵|등록){_DO}|(?:담아|넣어)(?:{_PLEASE}|요)?)'
    rf'|(?:이거|이\s*코디|지금\s*코디|코디)?\s*(?:저장|보관|찜|킵){_DO}'
    rf'|(?:이거|이\s*코디|지금\s*코디)\s*(?:담아|넣어)(?:{_PLEASE}|요)?){_BOUNDARY}')
_NEGATED = re.compile(r'(?:저장|추가|보관|찜|킵|등록)\s*(?:은|는|을|를)?\s*'
                      r'(?:하지\s*(?:마|말|않)|안\s*(?:해|하|할)|말아|금지)')
# Words that carry no edit request once the save phrase is gone.
_FILLER = re.compile(r'(?:이거|이\s*코디|지금\s*코디|이대로|그대로|코디|좀|그냥|해\s*줘|해\s*주세요|해줘요|줘|주세요|요|'
                     r'하고|그리고|고|랑|및|다음|그다음|나서|에|도|[.,!?~\s])+')


def read(text: str) -> tuple[str | None, str]:
    """Returns (SAVE, UNSAVE or None, the rest of the request without the save phrase)."""
    if not text:
        return None, text
    excluded = [match.span() for match in _NEGATED.finditer(text)]
    for action, pattern in ((UNSAVE, _UNSAVE), (SAVE, _SAVE)):
        for match in pattern.finditer(text):
            if action == SAVE and any(start < match.end() and match.start() < end for start, end in excluded):
                continue
            rest = (text[:match.start()] + ' ' + text[match.end():]).strip()
            return action, '' if _FILLER.fullmatch(rest + ' ') or not rest else rest
    return None, text
