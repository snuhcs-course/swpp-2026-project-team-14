# AI-generated with Claude Code (Claude Opus 5.5), 2026-12-01, reviewed by Dongkun Moon
"""Circumferences learned on real people from silhouette, height, weight and gender (issue #129).

Trained by scripts/train_silhouette_model.py on BodyM (2,018 people; CC BY-NC 4.0) and checked on
2,845 photos of other people: chest 2.2 cm (lab) / 2.9 cm (in the wild) mean error. The learned
correction (regressor.py) is far closer on our synthetic bodies (0.6 cm) but was never checked on real
people. A blend was evaluated; the deployed pipeline does not load this model (issue #129 review), it is
kept for evaluation with scripts/accuracy_report.py --silhouette.
"""

from __future__ import annotations

import json
from pathlib import Path

import numpy as np

from .regressor import input_features
from .types import AnalysisInput, MeasurementType

DEFAULT_SILHOUETTE_PATH = Path(__file__).resolve().parent / "models" / "silhouette_model.json"


class SilhouetteModel:
    def __init__(self, models: dict[MeasurementType, dict[bool, dict]], version: str):
        self.models = models
        self.version = version

    @classmethod
    def load(cls, path: Path = DEFAULT_SILHOUETTE_PATH) -> "SilhouetteModel | None":
        if not path.exists():
            return None
        data = json.loads(path.read_text(encoding="utf-8"))
        models = {MeasurementType(key): {True: m["with_weight"], False: m["without_weight"]}
                  for key, m in data["measurements"].items()}
        return cls(models, data["version"])

    def predict(self, features: dict[str, float], input_: AnalysisInput) -> dict[MeasurementType, float]:
        """Measurements in cm, as BodyM defines them (scale with BodyPrior's definition_factor)."""
        values = {**features, **input_features(input_)}
        out = {}
        for type_, by_weight in self.models.items():
            m = by_weight[input_.weight_kg is not None]
            x = np.array([values.get(name, np.nan) for name in m["features"]], float)
            mean = np.array(m["mean"], float)
            x = np.where(np.isnan(x), mean, x)
            ratio = float(((x - mean) / np.array(m["scale"], float)) @ np.array(m["coef"], float) + m["intercept"])
            out[type_] = ratio * input_.height_cm
        return out
