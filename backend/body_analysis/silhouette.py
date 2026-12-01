# AI-generated with Claude Code (Claude Opus 5.5), 2026-12-01, reviewed by Dongkun Moon
"""Width and depth profiles of the body silhouette, the same way for BodyM's masks and the app's photos.

The real-people model (scripts/train_silhouette_model.py) learns measurements from these profiles plus
height, weight and gender, so height and weight take part in every analysis instead of only standing in
when the photo cannot be trusted (issue #129).

A profile is the body's horizontal extent at fixed shares of the silhouette height, divided by that
height, so it does not depend on image size or camera distance. In the front view the arms are left
out: each row takes only the run of pixels around the body's centre line (both legs below the crotch);
in the side view the arms overlap the body, so the widest run is the depth.
"""

from __future__ import annotations

import numpy as np

# Shares of the silhouette height, from the top of the head (0) to the soles (1).
LEVELS = np.round(np.linspace(0.12, 0.92, 33), 3)


def _rows(mask: np.ndarray) -> tuple[int, int] | None:
    rows = np.flatnonzero(mask.any(axis=1))
    if rows.size < 20:
        return None
    return int(rows[0]), int(rows[-1])


def _runs(row: np.ndarray) -> list[tuple[int, int]]:
    """Start and end (exclusive) of each run of body pixels in one row."""
    padded = np.concatenate([[0], row.astype(np.int8), [0]])
    edges = np.flatnonzero(np.diff(padded))
    return list(zip(edges[::2], edges[1::2]))


def front_profile(mask: np.ndarray) -> np.ndarray | None:
    """Body width without the arms at each level, as a share of the silhouette height."""
    mask = mask.astype(bool)
    extent = _rows(mask)
    if extent is None:
        return None
    top, bottom = extent
    height = bottom - top
    torso = mask[top + int(.3 * height): top + int(.55 * height)]
    columns = np.flatnonzero(torso.any(axis=0))
    if columns.size == 0:
        return None
    centre = float(np.median(np.nonzero(torso)[1]))
    out = []
    for level in LEVELS:
        runs = _runs(mask[top + int(level * height)])
        if not runs:
            out.append(0.0)
            continue
        # The run through the centre line; below the crotch there is a gap there, so the two runs
        # either side of it (the legs) together.
        through = [r for r in runs if r[0] <= centre < r[1]]
        if through:
            chosen = through
        else:
            left = [r for r in runs if r[1] <= centre]
            right = [r for r in runs if r[0] > centre]
            chosen = ([left[-1]] if left else []) + ([right[0]] if right else [])
        out.append(sum(end - start for start, end in chosen) / height)
    return np.array(out)


def side_profile(mask: np.ndarray) -> np.ndarray | None:
    """Body depth at each level: the widest run of the row, as a share of the silhouette height."""
    mask = mask.astype(bool)
    extent = _rows(mask)
    if extent is None:
        return None
    top, bottom = extent
    height = bottom - top
    out = []
    for level in LEVELS:
        runs = _runs(mask[top + int(level * height)])
        out.append(max((end - start for start, end in runs), default=0) / height)
    return np.array(out)


def features(front_mask: np.ndarray, side_mask: np.ndarray) -> dict[str, float] | None:
    front, side = front_profile(front_mask), side_profile(side_mask)
    if front is None or side is None:
        return None
    named = {f"sf_{i:02d}": float(v) for i, v in enumerate(front)}
    named.update({f"ss_{i:02d}": float(v) for i, v in enumerate(side)})
    # An ellipse through width and depth approximates each circumference (Ramanujan), scale-free.
    for i, (w, d) in enumerate(zip(front, side)):
        a, b = w / 2, d / 2
        named[f"se_{i:02d}"] = float(np.pi * (3 * (a + b) - np.sqrt((3 * a + b) * (a + 3 * b)))) if a and b else 0.0
    return named
