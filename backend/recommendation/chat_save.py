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
_SAVE = re.compile(
    rf'(?:{_BOOK}\s*(?:에|으로|로)?\s*(?:저장|담|넣|추가|보관|킵|등록)\S*'
    # "저장된 코디처럼" or "저장했던 거" names an outfit, it does not ask for a save.
    r'|(?:이거|이\s*코디|지금\s*코디|코디)?\s*(?:저장|보관|찜|킵)(?!된|되|한|했|돼)(?:해|하|할|좀|\s)*\S*'
    r'|(?:이거|이\s*코디|지금\s*코디)\s*(?:담아|넣어)\S*)')
# Words that carry no edit request once the save phrase is gone.
_FILLER = re.compile(r'(?:이거|이\s*코디|지금\s*코디|이대로|그대로|코디|좀|그냥|해\s*줘|해\s*주세요|해줘요|줘|주세요|요|'
                     r'하고|그리고|고|랑|및|다음|그다음|나서|에|도|[.,!?~\s])+')


def read(text: str) -> tuple[str | None, str]:
    """Returns (SAVE, UNSAVE or None, the rest of the request without the save phrase)."""
    if not text:
        return None, text
    for action, pattern in ((UNSAVE, _UNSAVE), (SAVE, _SAVE)):
        match = pattern.search(text)
        if match:
            rest = (text[:match.start()] + ' ' + text[match.end():]).strip()
            return action, '' if _FILLER.fullmatch(rest + ' ') or not rest else rest
    return None, text
