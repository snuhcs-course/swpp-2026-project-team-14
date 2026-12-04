# AI-generated with Claude Code (Claude Opus 5.5), 2026-12-02, reviewed by Dongkun Moon
"""Issue #129: the saved-profile ranges stop impossible values but keep very thin, large, short and tall bodies."""
import pytest

from apps.body_profiles.profile import body_from_request


@pytest.mark.parametrize("body", [
    {"height": 150, "chest": 70, "waist": 52, "hip": 75, "thigh": 32, "shoulder": 32, "inseam": 62},   # very thin
    {"height": 175, "chest": 160, "waist": 170, "hip": 180, "thigh": 95, "shoulder": 55},             # very large
    {"height": 120, "inseam": 45, "outseam": 70, "torso_length": 40, "sleeve_length": 40},            # very short
    {"height": 225, "inseam": 110, "outseam": 140, "torso_length": 80, "sleeve_length": 95},          # very tall
])
def test_extreme_but_real_bodies_are_accepted(body):
    assert body_from_request(None, {"body": body}).height == body["height"]


@pytest.mark.parametrize("field, value", [("waist", -5), ("chest", 999), ("thigh", 0), ("inseam", 300)])
def test_impossible_values_are_refused(field, value):
    with pytest.raises(ValueError, match=f"Invalid {field}"):
        body_from_request(None, {"body": {"height": 170, field: value}})
