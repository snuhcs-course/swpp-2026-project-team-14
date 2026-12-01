# AI-generated with Claude Code (Claude Opus 5.5), 2026-11-30, reviewed by Dongkun Moon
"""Height/weight/gender size estimate and how the pipeline uses it (issue #129)."""

import json

import pytest

from body_analysis import AnalysisInput, BodyAnalysisPipeline, Confidence, Gender, MeasurementType as M
from body_analysis.pipeline import apply_size_estimate
from body_analysis.prior import BodyPrior, Estimate
from body_analysis.types import ClothingAssessment

from . import synthetic as syn
from .test_pipeline import IMAGE, FakeDetector, FakeEstimator

# What the 11/30 alpha tester (158 cm, 50 kg, loose top detected) got from the photos.
LOOSE_TOP_RESULT = {
    M.SHOULDER_WIDTH: 38.5, M.SLEEVE_LENGTH: 43.5, M.TORSO_LENGTH: 33.5, M.RISE: 41.5, M.INSEAM: 70.0,
    M.OUTSEAM: 103.0, M.NECK: 49.5, M.CHEST: 106.5, M.UNDERBUST: 103.0, M.WAIST: 82.5, M.HIP: 143.5,
    M.THIGH: 89.5, M.CALF: 57.5,
}


@pytest.fixture(scope="module")
def prior():
    loaded = BodyPrior.load()
    assert loaded is not None, "body_analysis/models/body_prior.json is shipped with the code"
    return loaded


def test_shipped_prior_gives_plausible_sizes(prior):
    woman = prior.estimate(AnalysisInput(158, 50, Gender.FEMALE))
    man = prior.estimate(AnalysisInput(178, 75, Gender.MALE))
    assert 80 <= woman[M.CHEST].value_cm <= 90 and 85 <= woman[M.HIP].value_cm <= 97
    assert 92 <= man[M.CHEST].value_cm <= 104
    assert woman[M.INSEAM].value_cm < man[M.INSEAM].value_cm
    assert all(e.sd_cm > 0 for e in woman.values())


def test_heavier_means_larger_circumferences(prior):
    light = prior.estimate(AnalysisInput(165, 50, Gender.FEMALE))
    heavy = prior.estimate(AnalysisInput(165, 80, Gender.FEMALE))
    for type_ in (M.CHEST, M.WAIST, M.HIP, M.THIGH):
        assert heavy[type_].value_cm > light[type_].value_cm + 5


def test_unknown_gender_is_between_and_less_certain(prior):
    female = prior.estimate(AnalysisInput(170, 62, Gender.FEMALE))[M.SHOULDER_WIDTH]
    male = prior.estimate(AnalysisInput(170, 62, Gender.MALE))[M.SHOULDER_WIDTH]
    unknown = prior.estimate(AnalysisInput(170, 62, Gender.UNSPECIFIED))[M.SHOULDER_WIDTH]
    assert min(female.value_cm, male.value_cm) < unknown.value_cm < max(female.value_cm, male.value_cm)
    assert unknown.sd_cm > female.sd_cm


def test_without_weight_the_spread_is_wider(prior):
    with_weight = prior.estimate(AnalysisInput(165, 55, Gender.FEMALE))[M.CHEST]
    without = prior.estimate(AnalysisInput(165, None, Gender.FEMALE))[M.CHEST]
    assert without.sd_cm > 1.5 * with_weight.sd_cm


def test_missing_model_file_means_no_prior(tmp_path):
    assert BodyPrior.load(tmp_path / "missing.json") is None


def test_loose_top_tester_gets_body_sized_values(prior):
    values = dict(LOOSE_TOP_RESULT)
    estimated = apply_size_estimate(values, prior.estimate(AnalysisInput(158, 50, Gender.FEMALE)),
                                    ClothingAssessment(top_loose=True).affected())
    assert 80 <= values[M.CHEST] <= 92 and 65 <= values[M.WAIST] <= 80 and 84 <= values[M.HIP] <= 98
    assert values[M.UNDERBUST] < values[M.CHEST]
    # The hip, thigh and calf were inflated by a long top although the bottom was not flagged.
    assert {M.CHEST, M.UNDERBUST, M.WAIST, M.HIP, M.THIGH, M.CALF, M.BICEP} <= estimated
    # Lengths that look right stay as measured.
    assert values[M.INSEAM] == 70.0 and M.INSEAM not in estimated


def test_fitted_values_close_to_the_estimate_are_kept():
    estimates = {M.CHEST: Estimate(86, 4), M.HIP: Estimate(91, 3), M.CALF: Estimate(33, 2)}
    values = {M.CHEST: 92.0, M.HIP: 88.0, M.CALF: 36.0}
    assert apply_size_estimate(values, estimates, set()) == set()
    assert values == {M.CHEST: 92.0, M.HIP: 88.0, M.CALF: 36.0}


def test_torso_check_is_one_sided_and_limbs_only_catch_absurd_values():
    estimates = {M.WAIST: Estimate(70, 3), M.CALF: Estimate(33, 2)}
    small = {M.WAIST: 55.0, M.CALF: 25.0}  # small but possible: never the garment
    assert apply_size_estimate(small, estimates, set()) == set()
    absurd = {M.WAIST: 95.0, M.CALF: 50.0}
    assert apply_size_estimate(absurd, estimates, set()) == {M.WAIST, M.CALF}
    assert absurd == {M.WAIST: 70, M.CALF: 33}


def write_prior(tmp_path, chest: float):
    """A prior that predicts a constant chest, so pipeline tests do not depend on the shipped model."""
    model = {"coef": [chest, 0, 0, 0, 0, 0, 0], "sd_cm": 3.0}
    path = tmp_path / "prior.json"
    path.write_text(json.dumps({"version": "test-prior", "measurements": {"chest": {
        "with_weight": model, "without_weight": {"coef": [chest, 0, 0, 0], "sd_cm": 9.0}}}}))
    return BodyPrior.load(path)


def analyze(prior, detector=None, **input_kwargs):
    pipeline = BodyAnalysisPipeline(FakeEstimator(syn.front_pose(), syn.side_pose()), detector=detector, prior=prior)
    result, _ = pipeline.analyze_images(IMAGE, IMAGE, AnalysisInput(height_cm=syn.HEIGHT_CM, **input_kwargs))
    return result


def test_pipeline_uses_the_estimate_for_a_loose_top_and_says_so(tmp_path):
    result = analyze(write_prior(tmp_path, 88.0), FakeDetector(ClothingAssessment(top_loose=True)), weight_kg=60)
    chest = next(m for m in result.measurements if m.type is M.CHEST)
    assert chest.value_cm == 88.0 and chest.confidence is Confidence.LOW
    assert "estimated_from_size" in result.warnings and "loose_top" in result.warnings
    assert result.pipeline_version.endswith("+test-prior")


def test_pipeline_keeps_a_plausible_fitted_photo_value(tmp_path):
    plain = analyze(None, weight_kg=60)
    measured = next(m.value_cm for m in plain.measurements if m.type is M.CHEST)
    result = analyze(write_prior(tmp_path, measured + 2), weight_kg=60)
    assert next(m.value_cm for m in result.measurements if m.type is M.CHEST) == measured
    assert "estimated_from_size" not in result.warnings


@pytest.mark.parametrize('gender', [Gender.FEMALE, Gender.MALE, Gender.UNSPECIFIED])
def test_no_estimate_explodes_outside_the_data(prior, gender):
    """A 160 cm / 80 kg woman got a 21 cm torso from a BMI² term fitted on BMI 16-30 (review of #130).
    Every estimate stays within the human range for any height and weight the app accepts."""
    for height in range(100, 221, 10):
        for weight in (30, 45, 60, 80, 100, 130, 160, 200):
            for type_, e in prior.estimate(AnalysisInput(height, weight, gender)).items():
                ratio = e.value_cm / height
                assert 0.05 < ratio < 1.0, (height, weight, type_, e.value_cm)
    heavy = prior.estimate(AnalysisInput(160, 80, Gender.FEMALE))
    assert 26 <= heavy[M.TORSO_LENGTH].value_cm <= 34
    assert 36 <= heavy[M.SHOULDER_WIDTH].value_cm <= 46


def test_lengths_barely_follow_weight(prior):
    light = prior.estimate(AnalysisInput(165, 45, Gender.FEMALE))
    heavy = prior.estimate(AnalysisInput(165, 110, Gender.FEMALE))
    for type_ in (M.TORSO_LENGTH, M.INSEAM, M.SLEEVE_LENGTH, M.OUTSEAM):
        assert abs(heavy[type_].value_cm - light[type_].value_cm) < 0.1 * light[type_].value_cm


def test_under_a_loose_top_a_photo_value_below_the_estimate_is_kept():
    """The garment's outline is an upper bound on the body: a thin person in a slightly loose top keeps
    the photo's smaller value; lengths, which a garment can shift either way, take the estimate."""
    estimates = {M.CHEST: Estimate(86, 4), M.WAIST: Estimate(68, 3), M.TORSO_LENGTH: Estimate(33, 1.5)}
    values = {M.CHEST: 78.0, M.WAIST: 74.0, M.TORSO_LENGTH: 30.0}
    estimated = apply_size_estimate(values, estimates, {M.CHEST, M.WAIST, M.TORSO_LENGTH})
    assert values == {M.CHEST: 78.0, M.WAIST: 68, M.TORSO_LENGTH: 33}
    assert estimated == {M.CHEST, M.WAIST, M.TORSO_LENGTH}


def test_silhouette_profiles_leave_out_the_arms_and_scale_with_the_body():
    import numpy as np
    from body_analysis.silhouette import features, front_profile
    mask = np.zeros((400, 300), bool)
    mask[20:380, 120:180] = True          # body 60 px wide, 360 px tall
    mask[100:250, 60:80] = True           # an arm hanging apart from the body
    profile = front_profile(mask)
    assert np.allclose(profile, 60 / 359, atol=0.01)     # the arm is not counted
    small = mask[::2, ::2]
    assert np.allclose(front_profile(small), profile, atol=0.02)  # independent of image size
    assert features(mask, mask)["se_10"] > 0


def test_blending_touches_only_fitted_circumferences():
    from body_analysis.pipeline import blend_silhouette
    values = {M.CHEST: 80.0, M.WAIST: 70.0}
    touched = blend_silhouette(values, {M.CHEST: 84.0, M.WAIST: 90.0, M.HIP: 95.0}, {M.WAIST}, share=0.5)
    assert values == {M.CHEST: 82.0, M.WAIST: 70.0} and touched == {M.CHEST}
