# AI-generated with Claude Code (Claude Opus 5.5), 2026-12-03, reviewed by Dongkun Moon
"""Which garments count as a step towards "더 밝게", "편하게" and the other chat directions."""
import pytest

from recommendation.catalog import Item
from recommendation.stylist import _want_score


def item(style=None, warmth=1.0, **attrs):
    garment = Item(id="x", slot="상의", attrs=attrs, style=style)
    garment.warmth = warmth  # otherwise worked out from the attributes
    return garment


@pytest.mark.parametrize("want, towards, away", [
    ("brighter", item(색상="화이트"), item(색상="블랙")),
    ("darker", item(색상="블랙"), item(색상="화이트")),
    ("formal", item("클래식", 카테고리="셔츠"), item("스트리트", 카테고리="후드티")),
    ("casual", item("스트리트", 카테고리="후드티"), item("클래식", 카테고리="셔츠")),
    ("looser", item(핏="오버사이즈"), item(핏="스키니")),
    ("fitted", item(핏="타이트"), item(핏="루즈")),
    ("colorful", item(색상="레드"), item(색상="블랙")),
    ("simpler", item(프린트=["무지"]), item(프린트=["체크"])),
])
def test_a_direction_prefers_the_garments_people_mean(want, towards, away):
    assert _want_score(want, towards, None) > 0 > _want_score(want, away, None)


def test_warmer_is_one_step_not_a_jump_to_winter():
    now = item(warmth=1.0)
    assert _want_score("warmer", item(warmth=2.0), now) > _want_score("warmer", item(warmth=5.0), now)
    assert _want_score("cooler", item(warmth=0.5), now) > 0 > _want_score("cooler", item(warmth=2.0), now)


def test_an_unknown_direction_changes_nothing():
    assert _want_score("sparkly", item(색상="레드"), None) == 0.0
