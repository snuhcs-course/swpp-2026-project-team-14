# AI-generated with Claude Code (Claude Opus 5.5), 2026-12-01, reviewed by Dongkun Moon
"""Save and unsave requests in chat are read by rules (issue #131)."""

import pytest

from recommendation.chat_save import SAVE, UNSAVE, read


@pytest.mark.parametrize('text', ['코디북에 저장해줘', '이거 저장', '저장해 줘', '이 코디 코디북에 담아줘', '찜해줘',
                                  '저장', '코디북에 넣어 주세요'])
def test_save_requests_need_no_edit(text):
    assert read(text) == (SAVE, '')


@pytest.mark.parametrize('text', ['저장 취소해줘', '코디북에서 빼줘', '저장한 거 지워줘', '찜 해제'])
def test_unsave_requests(text):
    assert read(text) == (UNSAVE, '')


@pytest.mark.parametrize('text, rest', [
    ('밝게 바꾸고 저장해줘', '밝게 바꾸고'),
    ('하의만 치마로 바꿔서 코디북에 넣어줘', '하의만 치마로 바꿔서'),
    ('아우터 추가하고 저장', '아우터 추가하고'),
])
def test_an_edit_and_a_save_keep_the_edit(text, rest):
    assert read(text) == (SAVE, rest)


@pytest.mark.parametrize('text', ['상의를 흰색으로 바꿔줘', '저장된 코디처럼 바꿔줘', '저장했던 거랑 비슷하게', '', '더 따뜻하게'])
def test_other_requests_are_not_saves(text):
    assert read(text) == (None, text)
