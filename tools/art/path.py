"""Draws the wall behind the advancements of the road.

Needs Python 3, numpy and Pillow; run `python tools/art/path.py` from the project folder.
"""
from pathlib import Path

import numpy as np
from PIL import Image

OUT = Path(__file__).resolve().parents[2] / "src/main/resources/assets/doomforge/textures/gui/advancements/backgrounds"
SIZE = 16


def wall():
    """Courses of dark stone, each shifted half a stone. Quiet: it repeats every sixteen pixels."""
    rng = np.random.default_rng(41)
    grey = 27 + rng.normal(0, 1.6, (SIZE, SIZE))
    # A slow stain over the noise; whole waves, so that it repeats without a seam.
    y, x = np.mgrid[0:SIZE, 0:SIZE] * 2 * np.pi / SIZE
    grey += 2.2 * np.sin(x + 1) * np.cos(y)
    for row in range(SIZE):
        course, inside = divmod(row, 8)
        joints = {(course * 4 + 3) % SIZE, (course * 4 + 11) % SIZE}
        for column in range(SIZE):
            if inside == 7 or column in joints:
                grey[row, column] = 13
            elif inside == 0 or (column - 1) % SIZE in joints:
                grey[row, column] += 8
            elif inside == 6 or (column + 1) % SIZE in joints:
                grey[row, column] -= 6
    out = grey[..., None] * np.array([1.0, 0.92, 1.04])
    return Image.fromarray(out.clip(0, 255).round().astype(np.uint8), "RGB")


if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    wall().save(OUT / "path.png")
