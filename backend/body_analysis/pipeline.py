# AI-generated with Claude Code (Claude Opus 5.5), 2026-09-24, reviewed by Dongkun Moon
"""End-to-end analysis: image bytes in, measurements out. Photos stay in memory only."""

from __future__ import annotations

import numpy as np

from .geometry import largest_component, vertical_extent
from .measurer import RawMeasurements, measure
from .pose import PoseEstimator, PoseResult
from .prior import BodyPrior, Estimate
from .silhouette import features as silhouette_features
from .silhouette_model import SilhouetteModel
from .clothing import ClothingDetector
from .reference import ReferenceSet, erase_marker
from .regressor import MeasurementCorrector
from .types import (
    AnalysisError,
    AnalysisInput,
    AnalysisResult,
    ClothingAssessment,
    Group,
    Confidence,
    Gender,
    Measurement,
    MeasurementType,
)

PIPELINE_VERSION = "baseline-geometric-1.0"
MAX_SIDE_PX = 1280
REQUIRED_LANDMARKS = (
    "nose",
    "left_shoulder",
    "right_shoulder",
    "left_hip",
    "right_hip",
    "left_knee",
    "right_knee",
    "left_ankle",
    "right_ankle",
)
MIN_VISIBILITY = 0.5
LOW_VISIBILITY = 0.8  # below this (on average) every measurement loses one confidence level


def decode_image(data: bytes) -> np.ndarray:
    """Decodes JPEG/PNG bytes to an RGB array, downscaled to MAX_SIDE_PX. Never touches disk."""
    import cv2

    if not data:  # cv2.imdecode raises (→ 500) on an empty buffer instead of returning None
        raise AnalysisError("invalid_image")
    array = np.frombuffer(data, dtype=np.uint8)
    bgr = cv2.imdecode(array, cv2.IMREAD_COLOR)
    if bgr is None:
        raise AnalysisError("invalid_image")
    h, w = bgr.shape[:2]
    factor = MAX_SIDE_PX / max(h, w)
    if factor < 1:
        bgr = cv2.resize(bgr, (round(w * factor), round(h * factor)), interpolation=cv2.INTER_AREA)
    return cv2.cvtColor(bgr, cv2.COLOR_BGR2RGB)


def check_quality(pose: PoseResult | None, view: str) -> PoseResult:
    """Rejects photos we cannot measure. `view` is "front" or "side"."""
    if pose is None:
        raise AnalysisError("no_person", view)
    if pose.num_people > 1:
        raise AnalysisError("multiple_people", view)
    lm = pose.landmarks
    # Upside-down or sideways photos still find a pose, but every measurement would be nonsense
    # (an upside-down front photo gave a 176 cm chest). The head must be clearly above the ankles.
    ankle_x = (lm["left_ankle"].x + lm["right_ankle"].x) / 2
    ankle_y = (lm["left_ankle"].y + lm["right_ankle"].y) / 2
    if lm["nose"].y >= ankle_y or abs(lm["nose"].x - ankle_x) > (ankle_y - lm["nose"].y):
        raise AnalysisError("not_upright", view)
    mask = largest_component(pose.mask)
    top, bottom = vertical_extent(mask)

    # Orientation first: in a wrongly-oriented photo half the body is hidden, which would otherwise
    # be reported as "body cropped" and give the user the wrong retake hint.
    shoulder_spread = abs(lm["left_shoulder"].x - lm["right_shoulder"].x) / max(bottom - top, 1)
    if view == "front" and shoulder_spread < 0.12:
        raise AnalysisError("not_frontal", view)
    if view == "side" and shoulder_spread > 0.10:
        raise AnalysisError("not_side_view", view)

    if view == "front":
        visible = all(lm[name].visibility >= MIN_VISIBILITY for name in REQUIRED_LANDMARKS)
    else:
        # In profile one side of the body is hidden, so either side counts.
        visible = lm["nose"].visibility >= MIN_VISIBILITY and all(
            max(lm[f"left_{part}"].visibility, lm[f"right_{part}"].visibility) >= MIN_VISIBILITY
            for part in ("shoulder", "hip", "knee", "ankle")
        )
    if not visible or top <= 1 or bottom >= mask.shape[0] - 2:
        raise AnalysisError("body_cropped", view)
    return pose


# Clothing only ever makes the outline larger, and it shows most on the torso and thighs. One of these
# more than GUARD_SIGMAS spreads above the size estimate is taken to be the garment, even when the
# detector missed it (a long loose top over the hips). Other measurements keep their photo value:
# BodyM and our synthetic bodies define the limbs slightly differently, so a tight check there would
# replace good values (issue #129).
GUARDED = frozenset({MeasurementType.CHEST, MeasurementType.WAIST, MeasurementType.HIP, MeasurementType.THIGH})
GUARD_SIGMAS = 3.0
MIN_RELATIVE_SD = 0.06  # the spread never counts as tighter than this share of the estimate
# Any other measurement is replaced only when it is absurd: this far from the estimate, either way
# (the 11/30 tester's 57.5 cm calf for 158 cm / 50 kg).
ABSURD_SHARE = 0.3
# Typical ratios of the geometric underbust and armhole to the chest (synthetic bodies in underwear), used
# when the chest had to be estimated and these two, measured on the same garment, cannot be trusted.
DERIVED_FROM_CHEST = {MeasurementType.UNDERBUST: 0.918, MeasurementType.ARMHOLE: 0.378}
# Share of the real-people silhouette model in a circumference measured in fitted clothing, when a
# pipeline is given one; the rest is the learned correction. Not deployed: the team kept the synthetic
# model for fitted clothing (docs/body-analysis/08-size-estimate.md §5); scripts can pass the model in.
SILHOUETTE_SHARE = 0.5


def blend_silhouette(values: dict[MeasurementType, float], silhouette: dict[MeasurementType, float],
                     distorted: set[MeasurementType], share: float = SILHOUETTE_SHARE) -> set[MeasurementType]:
    """Mixes the real-people model into each circumference the photo measured in fitted clothing, in
    place. Returns the measurements it touched."""
    blended = set()
    for type_, value in silhouette.items():
        if type_ in values and type_ not in distorted:
            values[type_] = (1 - share) * values[type_] + share * value
            blended.add(type_)
    return blended


def apply_size_estimate(
    values: dict[MeasurementType, float],
    estimates: dict[MeasurementType, Estimate],
    distorted: set[MeasurementType],
) -> set[MeasurementType]:
    """Replaces, in place, photo values that cannot be trusted by the height/weight/gender estimate:
    those detected loose clothing distorts, and torso and thigh circumferences far above the spread of
    people of this size. Returns the measurements that were estimated."""
    estimated = set()
    for type_, estimate in estimates.items():
        value = values.get(type_)
        band = GUARD_SIGMAS * max(estimate.sd_cm, MIN_RELATIVE_SD * estimate.value_cm)
        if value is None:
            implausible = False
        elif type_ in GUARDED:
            implausible = value - estimate.value_cm > band
        else:
            implausible = abs(value - estimate.value_cm) > ABSURD_SHARE * estimate.value_cm
        # Includes a measurement the photo could not give (the bicep under a loose sleeve).
        if type_ in distorted or implausible:
            # A garment only ever makes a circumference larger, so the outline is an upper bound: a thin
            # person in a slightly loose top keeps a photo value below the estimate for their size.
            upper_bound = type_ in distorted and not implausible and type_.group is Group.CIRCUMFERENCE
            values[type_] = min(value, estimate.value_cm) if upper_bound and value is not None else estimate.value_cm
            estimated.add(type_)
    if MeasurementType.CHEST in estimated:
        chest = values[MeasurementType.CHEST]
        for type_, ratio in DERIVED_FROM_CHEST.items():
            if type_ in values:
                values[type_] = ratio * chest
                estimated.add(type_)
    return estimated


def score_confidence(type_: MeasurementType, clothing: ClothingAssessment, mean_visibility: float,
                     estimated: set[MeasurementType] = frozenset()) -> Confidence:
    if type_ in estimated:
        return Confidence.LOW  # from height, weight and gender, not from the photo
    confidence = type_.base_confidence
    if type_ in clothing.affected():
        confidence = confidence.downgrade()
    if mean_visibility < LOW_VISIBILITY:
        confidence = confidence.downgrade()
    return confidence


def build_warnings(input_: AnalysisInput, clothing: ClothingAssessment, raw: RawMeasurements,
                   estimated: set[MeasurementType] = frozenset()) -> list[str]:
    warnings = []
    if clothing.top_loose:
        warnings.append("loose_top")
    if clothing.bottom_loose:
        warnings.append("loose_bottom")
    if input_.weight_kg is None:
        warnings.append("no_weight")
    if estimated:
        warnings.append("estimated_from_size")
    return warnings + raw.warnings


def _derived_from(values: dict[MeasurementType, float], height_cm: float) -> dict[str, float]:
    """Ratios that depend only on measurements (recomputed after a learned correction)."""
    return {
        "waist_hip_ratio": round(values[MeasurementType.WAIST] / values[MeasurementType.HIP], 3),
        "torso_leg_ratio": round(values[MeasurementType.TORSO_LENGTH] / values[MeasurementType.INSEAM], 3),
        "inseam_height_ratio": round(values[MeasurementType.INSEAM] / height_cm, 3),
    }


class BodyAnalysisPipeline:
    def __init__(
        self,
        estimator: PoseEstimator,
        corrector: MeasurementCorrector | None = None,
        detector: ClothingDetector | None = None,
        references: ReferenceSet | None = None,
        prior: BodyPrior | None = None,
        silhouette: SilhouetteModel | None = None,
        silhouette_share: float = SILHOUETTE_SHARE,
    ):
        """`corrector`: learned correction (MeasurementCorrector.load()); None = pure geometry.
        `detector`: loose-clothing detector (ClothingDetector.load()); None = assume fitted clothing.
        `references`: benchmark bodies with known measurements (ReferenceSet.load()); None = never
        report a reference.
        `prior`: height/weight/gender size estimate (BodyPrior.load()); None = trust the photo values.
        `silhouette`: circumferences learned on real people (SilhouetteModel.load()); None = leave out."""
        self.estimator = estimator
        self.corrector = corrector
        self.detector = detector
        self.references = references
        self.prior = prior
        self.silhouette = silhouette
        self.silhouette_share = silhouette_share

    def analyze_images(
        self,
        front_rgb: np.ndarray,
        side_rgb: np.ndarray,
        input_: AnalysisInput,
    ) -> tuple[AnalysisResult, RawMeasurements]:
        if side_rgb is None:
            raise AnalysisError("side_photo_required", "side")
        reference = None
        if self.references is not None:
            reference = self.references.match(front_rgb, side_rgb)
            front_rgb, side_rgb = erase_marker(front_rgb), erase_marker(side_rgb)  # no-op without a marker
        front = check_quality(self.estimator.estimate(front_rgb), "front")
        side = check_quality(self.estimator.estimate(side_rgb), "side")

        raw = measure(front, side, input_.height_cm)
        version = PIPELINE_VERSION
        clothing = ClothingAssessment()
        if self.detector is not None:
            clothing = self.detector.assess(raw.features, input_.gender)
            version += f"+{self.detector.version}"
        if clothing.top_loose:
            # A loose sleeve covers the upper arm, so the "bicep" would be the sleeve (a 53 cm bicep for a
            # 25 cm arm in the benchmark). Leave it out, as when the arms touch the body.
            raw.values.pop(MeasurementType.BICEP, None)
        if self.corrector is not None:
            raw.values = self.corrector.correct(raw.values, raw.features, input_, skip=clothing.affected())
            raw.derived.update(_derived_from(raw.values, input_.height_cm))
            version += f"+{self.corrector.version}"
        if self.silhouette is not None and self.prior is not None:
            shape = silhouette_features(largest_component(front.mask), largest_component(side.mask))
            if shape is not None:
                # BodyM measures some places differently: scale to the app's definitions as the prior does.
                factors = {t: m[True].definition_factor for t, m in self.prior.models.items()}
                real = {t: v * factors.get(t, 1.0) for t, v in self.silhouette.predict(shape, input_).items()}
                blend_silhouette(raw.values, real, clothing.affected(), self.silhouette_share)
                version += f"+{self.silhouette.version}"
        estimated: set[MeasurementType] = set()
        if self.prior is not None:
            estimated = apply_size_estimate(raw.values, self.prior.estimate(input_), clothing.affected())
            if {MeasurementType.WAIST, MeasurementType.HIP, MeasurementType.TORSO_LENGTH,
                    MeasurementType.INSEAM} <= raw.values.keys():
                raw.derived.update(_derived_from(raw.values, input_.height_cm))
            version += f"+{self.prior.version}"
        mean_visibility = float(np.mean([front.landmarks[n].visibility for n in REQUIRED_LANDMARKS]))
        measurements = [
            Measurement(
                type=type_,
                value_cm=round(value * 2) / 2,  # 0.5 cm steps
                confidence=score_confidence(type_, clothing, mean_visibility, estimated),
            )
            for type_, value in raw.values.items()
            if type_ is not MeasurementType.UNDERBUST or input_.gender is Gender.FEMALE
        ]
        measurements.sort(key=lambda m: list(MeasurementType).index(m.type))
        result = AnalysisResult(
            measurements=measurements,
            derived=raw.derived,
            warnings=build_warnings(input_, clothing, raw, estimated),
            pipeline_version=version,
            clothing=clothing,
            reference=reference,
        )
        return result, raw

    def analyze(self, front: bytes, side: bytes, input_: AnalysisInput) -> AnalysisResult:
        if not side:
            raise AnalysisError("side_photo_required", "side")
        front_rgb = decode_image(front)
        side_rgb = decode_image(side)
        try:
            result, _ = self.analyze_images(front_rgb, side_rgb, input_)
        finally:
            # Drop pixel data as soon as possible (photos may show underwear).
            del front_rgb, side_rgb
        return result
