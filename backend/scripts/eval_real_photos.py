# AI-generated with Claude Code (Claude Opus 5.5), 2026-12-01, reviewed by Dongkun Moon
"""Accuracy of body analysis on real people: phone photos against tape measurements (issue #129).

    python scripts/eval_real_photos.py [--data private/real_eval] [--out private/real_eval/report.md]

Every model so far was checked on synthetic bodies or on BodyM silhouettes, never on real phone photos.
This compares, on the same people, the variants we have:
  deployed           what the server runs: geometry + learned correction + clothing detector + size estimate
  + silhouette 50 %  the real-people silhouette model blended half into fitted-clothing circumferences
  silhouette only    that model alone for those circumferences
  height/weight only the size estimate alone (no photo)
  geometry only      the photo geometry without any learned step

Input, kept out of git (photos show people; see docs/body-analysis/09-real-photo-eval.md):
  <data>/people.csv          id,gender,height_cm,weight_kg,clothing,<measurements in cm...>
                             gender female|male, clothing fitted|loose; blank = not measured
  <data>/photos/<id>_front.jpg and <id>_side.jpg   (jpg, jpeg or png)

Photos are read like the app does (EXIF rotation, ≤ 1280 px, JPEG 90) and analysed in memory. The report
lists only ids and numbers.
"""

from __future__ import annotations

import argparse
import csv
import io
import sys
import time
from pathlib import Path

import numpy as np
from PIL import Image, ImageOps

sys.path.insert(0, str(Path(__file__).resolve().parent.parent))

from body_analysis import AnalysisError, AnalysisInput, BodyAnalysisPipeline, Gender  # noqa: E402
from body_analysis.clothing import ClothingDetector  # noqa: E402
from body_analysis.pose import MediaPipePoseEstimator  # noqa: E402
from body_analysis.prior import BodyPrior  # noqa: E402
from body_analysis.regressor import MeasurementCorrector  # noqa: E402
from body_analysis.silhouette_model import SilhouetteModel  # noqa: E402
from body_analysis.types import MeasurementType as M  # noqa: E402

MEASURED = [M.CHEST, M.WAIST, M.HIP, M.THIGH, M.CALF, M.BICEP, M.WRIST, M.NECK, M.SHOULDER_WIDTH,
            M.SLEEVE_LENGTH, M.INSEAM]


def app_upload(path: Path) -> bytes:
    """As the app sends it: upright (EXIF), at most 1280 px on the long side, JPEG quality 90."""
    with Image.open(path) as image:
        image = ImageOps.exif_transpose(image).convert("RGB")
        image.thumbnail((1280, 1280))
        out = io.BytesIO()
        image.save(out, "JPEG", quality=90)
        return out.getvalue()


def photo(folder: Path, person: str, view: str) -> Path | None:
    for ext in ("jpg", "jpeg", "png", "JPG", "JPEG", "PNG"):
        path = folder / f"{person}_{view}.{ext}"
        if path.exists():
            return path
    return None


def number(value: str | None) -> float | None:
    try:
        return float(value) if value not in (None, "") else None
    except ValueError:
        return None


def main() -> int:
    sys.stdout.reconfigure(encoding="utf-8")
    parser = argparse.ArgumentParser()
    parser.add_argument("--data", type=Path, default=Path("private/real_eval"))
    parser.add_argument("--out", type=Path, default=None, help="default: <data>/report.md")
    args = parser.parse_args()
    out = args.out or args.data / "report.md"
    people = list(csv.DictReader(open(args.data / "people.csv", encoding="utf-8-sig")))
    if not people:
        print("people.csv has no rows")
        return 1

    estimator = MediaPipePoseEstimator()
    corrector, detector, prior, silhouette = (MeasurementCorrector.load(), ClothingDetector.load(), BodyPrior.load(),
                                              SilhouetteModel.load())
    variants = {
        "deployed": BodyAnalysisPipeline(estimator, corrector, detector, None, prior),
        "+ silhouette 50 %": BodyAnalysisPipeline(estimator, corrector, detector, None, prior, silhouette, 0.5),
        "silhouette only": BodyAnalysisPipeline(estimator, corrector, detector, None, prior, silhouette, 1.0),
        "geometry only": BodyAnalysisPipeline(estimator),
    }
    errors: dict[tuple[str, str, M], list[float]] = {}
    rows, notes = [], []
    for person in people:
        pid = person["id"].strip()
        front, side = photo(args.data / "photos", pid, "front"), photo(args.data / "photos", pid, "side")
        if front is None or side is None:
            notes.append(f"{pid}: photos missing")
            continue
        weight = number(person.get("weight_kg"))
        input_ = AnalysisInput(float(person["height_cm"]), weight,
                               Gender(person.get("gender", "unspecified").strip() or "unspecified"))
        clothing = (person.get("clothing") or "fitted").strip()
        truth = {t: number(person.get(t.value)) for t in MEASURED}
        uploads = app_upload(front), app_upload(side)
        results = {}
        for name, pipeline in variants.items():
            try:
                result = pipeline.analyze(*uploads, input_)
            except AnalysisError as error:
                notes.append(f"{pid} / {name}: rejected ({error.photo}: {error.code})")
                continue
            results[name] = {m.type: m.value_cm for m in result.measurements}
            if name == "deployed":
                flagged = sorted(r.value for r in result.clothing.loose_regions) or ["fitted"]
                notes.append(f"{pid}: entered {clothing}, detected {', '.join(flagged)}")
        estimate = prior.estimate(input_)
        results["height/weight only"] = {t: e.value_cm for t, e in estimate.items()}
        for name, values in results.items():
            for t, true in truth.items():
                if true is not None and t in values:
                    errors.setdefault((name, clothing, t), []).append(values[t] - true)
        rows.append(pid)

    names = list(variants) + ["height/weight only"]
    lines = ["# Body analysis on real people (phone photos vs tape)", "",
             f"> {time.strftime('%Y-%m-%d')} · {len(rows)} people · `backend/scripts/eval_real_photos.py`", "",
             "Mean absolute error in cm (mean signed error, n). Lower is better.", ""]
    for clothing in ("fitted", "loose"):
        if not any(k[1] == clothing for k in errors):
            continue
        lines += [f"## {clothing} clothing", "", "| Measurement | " + " | ".join(names) + " |",
                  "|---|" + "---|" * len(names)]
        for t in MEASURED:
            cells = []
            for name in names:
                e = errors.get((name, clothing, t))
                cells.append(f"{np.mean(np.abs(e)):.1f} ({np.mean(e):+.1f}, {len(e)})" if e else "–")
            if any(c != "–" for c in cells):
                lines.append(f"| {t.value} | " + " | ".join(cells) + " |")
        lines.append("")
    lines += ["## Notes", "", *[f"- {n}" for n in notes], ""]
    out.write_text("\n".join(lines), encoding="utf-8")
    print("\n".join(lines))
    print(f"wrote {out}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
