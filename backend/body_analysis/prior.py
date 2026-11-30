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


def prior_features(height_cm: float, weight_kg: float | None, female: float) -> np.ndarray:
    """`female` is 1 for women, 0 for men; with weight the BMI terms are included."""
    h = height_cm / 100
    if weight_kg is None:
        return np.array([1.0, h, female, h * female])
    bmi = weight_kg / h ** 2
    return np.array([1.0, h, bmi, bmi ** 2, female, h * female, bmi * female])


@dataclass(frozen=True)
class Estimate:
    value_cm: float
    sd_cm: float  # spread of real values around the estimate for people of this size


@dataclass(frozen=True)
class _Model:
    coef: np.ndarray
    sd_cm: float

    def predict(self, x: np.ndarray) -> float:
        return float(x @ self.coef)


class BodyPrior:
    def __init__(self, models: dict[MeasurementType, dict[bool, _Model]], version: str):
        self.models = models  # type → {with_weight: model}
        self.version = version

    @classmethod
    def load(cls, path: Path = DEFAULT_PRIOR_PATH) -> "BodyPrior | None":
        if not path.exists():
            return None
        data = json.loads(path.read_text(encoding="utf-8"))
        models = {
            MeasurementType(key): {
                True: _Model(np.array(m["with_weight"]["coef"], float), float(m["with_weight"]["sd_cm"])),
                False: _Model(np.array(m["without_weight"]["coef"], float), float(m["without_weight"]["sd_cm"])),
            }
            for key, m in data["measurements"].items()
        }
        return cls(models, data["version"])

    def estimate(self, input_: AnalysisInput) -> dict[MeasurementType, Estimate]:
        with_weight = input_.weight_kg is not None
        out = {}
        for type_, by_weight in self.models.items():
            model = by_weight[with_weight]
            if input_.gender is Gender.UNSPECIFIED:
                # Unknown gender: halfway between the two, with the gap added to the spread.
                values = [model.predict(prior_features(input_.height_cm, input_.weight_kg, f)) for f in (1.0, 0.0)]
                value, sd = float(np.mean(values)), float(np.hypot(model.sd_cm, (values[0] - values[1]) / 2))
            else:
                female = 1.0 if input_.gender is Gender.FEMALE else 0.0
                value, sd = model.predict(prior_features(input_.height_cm, input_.weight_kg, female)), model.sd_cm
            out[type_] = Estimate(value, sd)
        return out
