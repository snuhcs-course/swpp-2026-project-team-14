# AI-generated with Claude Code (Claude Opus 5.5), 2026-12-01, reviewed by Dongkun Moon
"""Train body measurements on real people: silhouettes plus height, weight and gender (issue #129).

    python scripts/train_silhouette_model.py [--export]

Data: BodyM (Amazon, CC BY-NC 4.0, https://registry.opendata.aws/bodym/), kept out of git under
backend/private/bodym/<split>/: hwg_metadata.csv, measurements.csv, subject_to_photo_map.csv and the
front (mask/) and side (mask_left/) silhouettes. Fitted on `train` (2,018 people), evaluated on
`testA` (lab) and `testB` (in the wild), which are other people.

Features: body_analysis.silhouette profiles (width, depth and an ellipse estimate at 33 levels) and the
inputs of body_analysis.regressor.input_features (height, BMI, gender). Target: measurement / height.
Ridge regression (alpha by 5-fold CV grouped by person) is exported, so the server needs only numpy.
"""

from __future__ import annotations

import argparse
import csv
import json
import zlib
import sys
from pathlib import Path

import numpy as np
from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent.parent))

from body_analysis.regressor import input_features  # noqa: E402
from body_analysis.silhouette import features as silhouette_features  # noqa: E402
from body_analysis.types import AnalysisInput, Gender  # noqa: E402

ROOT = Path("private/bodym")
OUT = Path(__file__).resolve().parent.parent / "body_analysis" / "models" / "silhouette_model.json"
CACHE = ROOT / "features.npz"
TARGETS = ["chest", "waist", "hip", "thigh", "calf", "bicep", "wrist"]  # BodyM column = our type
ALPHAS = [0.3, 1, 3, 10, 30, 100]


def people(split: str) -> list[dict]:
    meta = {r["subject_id"]: r for r in csv.DictReader(open(ROOT / split / "hwg_metadata.csv", encoding="utf-8"))}
    meas = {r["subject_id"]: r for r in csv.DictReader(open(ROOT / split / "measurements.csv", encoding="utf-8"))}
    rows = []
    for r in csv.DictReader(open(ROOT / split / "subject_to_photo_map.csv", encoding="utf-8")):
        sid = r["subject_id"]
        if sid in meta and sid in meas:
            rows.append({"split": split, "subject": sid, "photo": r["photo_id"], **meta[sid], **meas[sid]})
    return rows


def mask(split: str, folder: str, photo: str) -> np.ndarray:
    return np.array(Image.open(ROOT / split / folder / f"{photo}.png").convert("L")) > 127


def build() -> tuple[list[dict], list[str], np.ndarray]:
    if CACHE.exists():
        data = np.load(CACHE, allow_pickle=True)
        return list(data["rows"]), list(data["names"]), data["x"]
    rows, feats = [], []
    for split in ("train", "testA", "testB"):
        for r in people(split):
            try:
                f = silhouette_features(mask(split, "mask", r["photo"]), mask(split, "mask_left", r["photo"]))
            except FileNotFoundError:
                continue
            if f is None:
                continue
            rows.append(r)
            feats.append(f)
    names = list(feats[0])
    x = np.array([[f[n] for n in names] for f in feats])
    np.savez(CACHE, rows=np.array(rows, dtype=object), names=np.array(names), x=x)
    return rows, names, x


def inputs(rows: list[dict], with_weight: bool) -> tuple[list[str], np.ndarray]:
    dicts = [input_features(AnalysisInput(float(r["height_cm"]), float(r["weight_kg"]) if with_weight else None,
                                          Gender(r["gender"]))) for r in rows]
    names = list(dicts[0])
    return names, np.array([[d[n] for n in names] for d in dicts])


class Ridge:
    def fit(self, x, y, alpha):
        self.mean = x.mean(0)
        sd = x.std(0)
        self.scale = np.where(sd == 0, 1.0, sd)
        z = (x - self.mean) / self.scale
        self.intercept = float(y.mean())
        self.coef = np.linalg.solve(z.T @ z + alpha * np.eye(z.shape[1]), z.T @ (y - self.intercept))
        return self

    def predict(self, x):
        return ((x - self.mean) / self.scale) @ self.coef + self.intercept


def main() -> int:
    sys.stdout.reconfigure(encoding="utf-8")
    parser = argparse.ArgumentParser()
    parser.add_argument("--export", action="store_true")
    parser.add_argument("--gbm", action="store_true", help="also report gradient boosting (comparison only)")
    args = parser.parse_args()
    rows, sil_names, sil = build()
    split = np.array([r["split"] for r in rows])
    height = np.array([float(r["height_cm"]) for r in rows])
    subjects = np.array([r["subject"] for r in rows])
    print(f"photos: train {np.sum(split == 'train')}, testA {np.sum(split == 'testA')}, testB {np.sum(split == 'testB')}")
    exported, report = {}, {}
    for target in TARGETS:
        y = np.array([float(r[target]) for r in rows]) / height
        result = {}
        for with_weight in (True, False):
            in_names, x_in = inputs(rows, with_weight)
            x = np.hstack([sil, x_in])
            names = sil_names + in_names
            tr = split == "train"
            folds = np.array([zlib.crc32(s.encode()) % 5 for s in subjects])
            cv = {}
            for alpha in ALPHAS:
                errs = []
                for k in range(5):
                    a, b = tr & (folds != k), tr & (folds == k)
                    m = Ridge().fit(x[a], y[a], alpha)
                    errs.append(np.abs(m.predict(x[b]) - y[b]) * height[b])
                cv[alpha] = float(np.mean(np.concatenate(errs)))
            alpha = min(cv, key=cv.get)
            model = Ridge().fit(x[tr], y[tr], alpha)
            line = {}
            for name in ("testA", "testB"):
                s = split == name
                err = (model.predict(x[s]) - y[s]) * height[s]
                line[name] = {"mae_cm": round(float(np.abs(err).mean()), 2), "sd_cm": round(float(err.std()), 3),
                              "n": int(s.sum())}
            if args.gbm and with_weight:
                from sklearn.ensemble import HistGradientBoostingRegressor
                g = HistGradientBoostingRegressor(max_iter=500, learning_rate=0.05, max_leaf_nodes=31).fit(x[tr], y[tr])
                for name in ("testA", "testB"):
                    s = split == name
                    line[name]["gbm_mae_cm"] = round(float(np.abs((g.predict(x[s]) - y[s]) * height[s]).mean()), 2)
            key = "with_weight" if with_weight else "without_weight"
            result[key] = {"features": names, "mean": model.mean.round(6).tolist(), "scale": model.scale.round(6).tolist(),
                           "coef": model.coef.round(6).tolist(), "intercept": round(model.intercept, 6), "alpha": alpha,
                           "sd_cm": line["testA"]["sd_cm"]}
            report.setdefault(target, {})[key] = line
        exported[target] = result
        w = report[target]["with_weight"]
        print(f"{target:6} testA MAE {w['testA']['mae_cm']:5.2f} cm  testB {w['testB']['mae_cm']:5.2f} cm"
              + (f"  (GBM {w['testA'].get('gbm_mae_cm')} / {w['testB'].get('gbm_mae_cm')})" if args.gbm else "")
              + f"  | without weight A {report[target]['without_weight']['testA']['mae_cm']:.2f}")
    if args.export:
        OUT.write_text(json.dumps({"version": "silhouette-ridge-1.0",
                                   "source": "BodyM, Amazon, CC BY-NC 4.0, https://registry.opendata.aws/bodym/",
                                   "held_out": report, "measurements": exported}, indent=1) + "\n", encoding="utf-8")
        print(f"wrote {OUT}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
