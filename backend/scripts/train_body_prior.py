# AI-generated with Claude Code (Claude Opus 5.5), 2026-11-30, reviewed by Dongkun Moon
"""Fit the height/weight/gender body-size estimate (body_analysis/prior.py, issue #129).

    python scripts/train_body_prior.py [--export]

Data (both stay out of git under backend/private/):
- BodyM (Amazon, CC BY-NC 4.0, https://registry.opendata.aws/bodym/): height, weight, gender and
  14 measurements of 2,505 real people. Download the tables only:
  `curl -o private/bodym/<split>/<file> https://amazon-bodym.s3.us-west-2.amazonaws.com/<split>/<file>`
  for split in train, testA, testB and file in hwg_metadata.csv, measurements.csv.
  Fitted on `train`, evaluated on testA + testB (different people).
- Our synthetic dataset (private/dataset/samples.csv, scripts/generate_dataset.py) for the lengths and
  the neck, which BodyM measures differently or not at all. Every 5th body is held out, as in
  scripts/train_corrector.py.

Each measurement gets two linear models (with and without weight) and the spread (sd, cm) of the
held-out residuals, which the pipeline uses for its plausibility check. --export writes
body_analysis/models/body_prior.json.
"""

from __future__ import annotations

import argparse
import csv
import json
import sys
from pathlib import Path

import numpy as np

sys.path.insert(0, str(Path(__file__).resolve().parent.parent))

from body_analysis.prior import DEFAULT_PRIOR_PATH, BodyPrior, _Model, prior_features  # noqa: E402
from body_analysis.types import AnalysisInput, Gender, MeasurementType  # noqa: E402


def _model(m: dict, key: str) -> _Model:
    return _Model(np.array(m[key]["coef"], float), float(m[key]["sd_cm"]), m["kind"], tuple(m["bmi_range"]),
                  tuple(m["ratio_range"]))

VERSION = "body-prior-1.2"
# our type → BodyM column (real people)
BODYM = {"chest": "chest", "waist": "waist", "hip": "hip", "thigh": "thigh", "calf": "calf",
         "bicep": "bicep", "wrist": "wrist"}
# fitted on our synthetic bodies (BodyM defines these differently or does not have them)
SYNTHETIC = ["shoulder_width", "sleeve_length", "torso_length", "rise", "inseam", "outseam", "neck"]


def bodym(split: str, root: Path) -> list[dict]:
    with open(root / split / "hwg_metadata.csv", encoding="utf-8") as fh:
        meta = {r["subject_id"]: r for r in csv.DictReader(fh)}
    with open(root / split / "measurements.csv", encoding="utf-8") as fh:
        return [{**r, **meta[r["subject_id"]]} for r in csv.DictReader(fh) if r["subject_id"] in meta]


def synthetic(path: Path) -> tuple[list[dict], list[dict]]:
    with open(path, encoding="utf-8") as fh:
        rows = [r for r in csv.DictReader(fh) if not r["error"] and r["condition"] == "underwear"]
    bodies = sorted({r["body"] for r in rows})
    test = set(bodies[::5])
    return [r for r in rows if r["body"] not in test], [r for r in rows if r["body"] in test]


def bmi(r: dict) -> float:
    return float(r["weight_kg"]) / (float(r["height_cm"]) / 100) ** 2


def design(rows: list[dict], with_weight: bool, kind: str, bmi_range: tuple[float, float]) -> np.ndarray:
    return np.array([prior_features(float(r["height_cm"]), float(r["weight_kg"]) if with_weight else None,
                                    1.0 if r["gender"] == "female" else 0.0, kind, bmi_range) for r in rows])


def fit(train: list[dict], test: list[dict], column: str, kind: str, low_percentile: float = 1.0) -> tuple[dict, dict]:
    """kind "full" for circumferences (curved in BMI), "linear" for lengths and the neck. The BMI range is
    the 1st-99th percentile of the training people; the output is held within 0.5-99.5 % of their
    measurement / height, widened by 10 % (issue #129: no extrapolation to a 21 cm torso)."""
    bmis = [bmi(r) for r in train]
    bmi_range = (round(float(np.percentile(bmis, low_percentile)), 2), round(float(np.percentile(bmis, 99)), 2))
    ratios = [float(r[column]) / float(r["height_cm"]) for r in train]
    low, high = np.percentile(ratios, [0.5, 99.5])
    out = {"kind": kind, "bmi_range": list(bmi_range), "ratio_range": [round(float(low) * 0.9, 4), round(float(high) * 1.1, 4)]}
    report = {}
    y_train = np.array([float(r[column]) for r in train])
    y_test = np.array([float(r[column]) for r in test])
    for with_weight in (True, False):
        coef = np.linalg.lstsq(design(train, with_weight, kind, bmi_range), y_train, rcond=None)[0]
        predicted = design(test, with_weight, kind, bmi_range) @ coef
        residual = np.clip(predicted, out["ratio_range"][0] * np.array([float(r["height_cm"]) for r in test]),
                           out["ratio_range"][1] * np.array([float(r["height_cm"]) for r in test])) - y_test
        key = "with_weight" if with_weight else "without_weight"
        out[key] = {"coef": coef.round(6).tolist(), "sd_cm": round(float(residual.std()), 3)}
        report[key] = {"mae_cm": round(float(np.abs(residual).mean()), 2),
                       "p90_cm": round(float(np.percentile(np.abs(residual), 90)), 2), "n": len(test)}
    return out, report


def main() -> int:
    sys.stdout.reconfigure(encoding="utf-8")
    parser = argparse.ArgumentParser()
    parser.add_argument("--bodym", type=Path, default=Path("private/bodym"))
    parser.add_argument("--synthetic", type=Path, default=Path("private/dataset/samples.csv"))
    parser.add_argument("--export", action="store_true")
    args = parser.parse_args()

    real_train = bodym("train", args.bodym)
    real_test = bodym("testA", args.bodym) + bodym("testB", args.bodym)
    syn_train, syn_test = synthetic(args.synthetic)
    print(f"BodyM: {len(real_train)} train / {len(real_test)} test people; "
          f"synthetic: {len(syn_train)} train / {len(syn_test)} test samples")

    measurements, held_out = {}, {}
    for ours, column in BODYM.items():
        # Down to the 0.25th percentile (BMI ~16.6): very thin people get their own estimate, not that
        # of a BMI 18 person.
        measurements[ours], held_out[ours] = fit(real_train, real_test, column, "full", low_percentile=0.25)
        measurements[ours]["source"] = "bodym"
        # Scale to the app's definitions: median of (synthetic truth / BodyM estimate) on the synthetic
        # training bodies in underwear. Checked on the held-out synthetic bodies below.
        model = BodyPrior({MeasurementType(ours): {True: _model(measurements[ours], "with_weight"),
                                                    False: _model(measurements[ours], "without_weight")}}, VERSION)
        def predicted(r: dict) -> float:
            return model.estimate(AnalysisInput(float(r["height_cm"]), float(r["weight_kg"]),
                                                Gender(r["gender"])))[MeasurementType(ours)].value_cm
        factor = float(np.median([float(r[f"truth_{ours}"]) / predicted(r) for r in syn_train]))
        measurements[ours]["definition_factor"] = round(factor, 4)
        before = np.mean([abs(predicted(r) - float(r[f"truth_{ours}"])) for r in syn_test])
        after = np.mean([abs(factor * predicted(r) - float(r[f"truth_{ours}"])) for r in syn_test])
        held_out[ours]["app_definition"] = {"factor": round(factor, 4), "synthetic_mae_before": round(float(before), 2),
                                            "synthetic_mae_after": round(float(after), 2)}
    for ours in SYNTHETIC:
        kind = "height" if ours in ("torso_length", "sleeve_length", "inseam", "outseam") else "linear"
        measurements[ours], held_out[ours] = fit(syn_train, syn_test, f"truth_{ours}", kind)
        measurements[ours]["source"] = "synthetic"
    for ours, r in held_out.items():
        print(f"{ours:15} {measurements[ours]['source']:9} MAE {r['with_weight']['mae_cm']:5.2f} cm "
              f"(p90 {r['with_weight']['p90_cm']:5.2f}); without weight {r['without_weight']['mae_cm']:5.2f} cm"
              + (f"; app definitions x{r['app_definition']['factor']}: synthetic MAE "
                 f"{r['app_definition']['synthetic_mae_before']} -> {r['app_definition']['synthetic_mae_after']} cm"
                 if 'app_definition' in r else ""))
    if args.export:
        DEFAULT_PRIOR_PATH.write_text(json.dumps({
            "version": VERSION,
            "sources": {"bodym": "BodyM, Amazon, CC BY-NC 4.0, https://registry.opendata.aws/bodym/",
                        "synthetic": "StyleMate synthetic Anny bodies (scripts/generate_dataset.py)"},
            "held_out": held_out,
            "measurements": measurements,
        }, indent=1) + "\n", encoding="utf-8")
        print(f"wrote {DEFAULT_PRIOR_PATH}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
