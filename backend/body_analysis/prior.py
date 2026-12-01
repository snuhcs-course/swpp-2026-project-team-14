# AI-generated with Claude Code (Claude Opus 5.5), 2026-11-30, reviewed by Dongkun Moon
"""Body-size estimate from height, weight and gender alone (issue #129).

The photo measures the outline of whatever the person wears. In loose clothing that outline is the
garment, not the body: on 11/30 a 158 cm / 50 kg tester got a 106.5 cm chest and a 143.5 cm hip. Height,
weight and gender alone predict circumferences of real people within about 2-3 cm on average (BodyM,
2,505 people), so this estimate is used

- instead of the photo for measurements that detected loose clothing distorts, and
- as a plausibility check: a photo value far outside the spread of people of the same size is
  replaced by the estimate (e.g. a long loose top that also inflates the hip).

Circumferences of the limbs and torso are fitted on BodyM (real people, CC BY-NC 4.0); lengths and the
neck, which BodyM measures differently or not at all, are fitted on our synthetic bodies. Coefficients
are trained by scripts/train_body_prior.py and shipped as JSON, so the server needs only numpy.
"""

from __future__ import annotations

import json
from dataclasses import dataclass
from pathlib import Path

import numpy as np

from .types import AnalysisInput, Gender, MeasurementType

DEFAULT_PRIOR_PATH = Path(__file__).resolve().parent / "models" / "body_prior.json"


def prior_features(height_cm: float, weight_kg: float | None, female: float, kind: str = "full",
                   bmi_range: tuple[float, float] = (0.0, 1e9)) -> np.ndarray:
    """`female` is 1 for women, 0 for men. The BMI is held inside the range the model was fitted on
    (`bmi_range`), so a body outside it gets the estimate of the nearest body inside instead of an
    extrapolation: with a BMI² term fitted on BMI 16-30, a 160 cm / 80 kg woman got a 21 cm torso
    (issue #129). kind "full" (circumferences, BodyM) has curvature in BMI; "linear" (shoulder, rise,
    neck, synthetic) depends on BMI only linearly; "height" (torso, sleeve, inseam, outseam) ignores it."""
    h = height_cm / 100
    if weight_kg is None:
        return np.array([1.0, h, female, h * female])
    bmi = float(np.clip(weight_kg / h ** 2, *bmi_range))
    if kind == "linear":
        return np.array([1.0, h, female, h * female, bmi])
    if kind == "height":  # torso, sleeve, inseam, outseam: weight does not make a limb longer or shorter
        return np.array([1.0, h, female, h * female])
    return np.array([1.0, h, bmi, bmi ** 2, female, h * female, bmi * female])


@dataclass(frozen=True)
class Estimate:
    value_cm: float
    sd_cm: float  # spread of real values around the estimate for people of this size


@dataclass(frozen=True)
class _Model:
    coef: np.ndarray
    sd_cm: float
    kind: str = "full"
    bmi_range: tuple[float, float] = (0.0, 1e9)
    # The estimate as a share of height never leaves what the training people span (with a margin).
    ratio_range: tuple[float, float] = (0.0, 1e9)
    # BodyM measures some places differently from the app (its waist sits lower, its thigh and calf
    # higher), so BodyM estimates are scaled to the app's definitions (issue #129: the waist was 5 cm
    # too large and thin bodies got it worst).
    definition_factor: float = 1.0

    def predict(self, height_cm: float, weight_kg: float | None, female: float) -> float:
        value = self.definition_factor * float(
            prior_features(height_cm, weight_kg, female, self.kind, self.bmi_range) @ self.coef)
        low, high = self.ratio_range
        return float(np.clip(value, low * height_cm, high * height_cm))


class BodyPrior:
    def __init__(self, models: dict[MeasurementType, dict[bool, _Model]], version: str):
        self.models = models  # type → {with_weight: model}
        self.version = version

    @classmethod
    def load(cls, path: Path = DEFAULT_PRIOR_PATH) -> "BodyPrior | None":
        if not path.exists():
            return None
        data = json.loads(path.read_text(encoding="utf-8"))
        def model(m: dict, fit: dict) -> _Model:
            return _Model(np.array(fit["coef"], float), float(fit["sd_cm"]), m.get("kind", "full"),
                          tuple(m.get("bmi_range", (0.0, 1e9))), tuple(m.get("ratio_range", (0.0, 1e9))),
                          float(m.get("definition_factor", 1.0)))
        models = {MeasurementType(key): {True: model(m, m["with_weight"]), False: model(m, m["without_weight"])}
                  for key, m in data["measurements"].items()}
        return cls(models, data["version"])

    def estimate(self, input_: AnalysisInput) -> dict[MeasurementType, Estimate]:
        with_weight = input_.weight_kg is not None
        out = {}
        for type_, by_weight in self.models.items():
            model = by_weight[with_weight]
            if input_.gender is Gender.UNSPECIFIED:
                # Unknown gender: halfway between the two, with the gap added to the spread.
                values = [model.predict(input_.height_cm, input_.weight_kg, f) for f in (1.0, 0.0)]
                value, sd = float(np.mean(values)), float(np.hypot(model.sd_cm, (values[0] - values[1]) / 2))
            else:
                female = 1.0 if input_.gender is Gender.FEMALE else 0.0
                value, sd = model.predict(input_.height_cm, input_.weight_kg, female), model.sd_cm
            out[type_] = Estimate(value, sd)
        return out
