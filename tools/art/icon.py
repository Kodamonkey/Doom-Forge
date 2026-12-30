"""Draws the icon of the store page and the logo inside the jar from the mod's own pictures.

Needs Python 3, numpy and Pillow; run `python tools/art/icon.py` from the project folder.
"""
from pathlib import Path

import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
FORGE = ROOT / "src/main/resources/assets/doomforge/textures/gui/forge"
# The mod list draws the logo 50 points high: with 50 pixels, each is whole at any size of the interface.
SIZE = 50
SCALE = 8
FRAME = 7  # of the eight flames of the hearth, the one with the clearest shape
HEARTH = 48
EDGE = (14, 11, 13)
LIT, SHADED = (214, 104, 34), (120, 46, 22)
SPARKS = [(8, 14), (40, 11), (12, 25), (37, 22), (42, 30), (16, 7), (34, 5)]


def wall():
    """The bricks behind the tree, violet in the dark and orange near the fire, in steps like the rest of the art."""
    bricks = np.asarray(Image.open(FORGE / "wall.png").convert("RGB").crop((0, 0, SIZE, SIZE))).astype(float)
    y, x = np.mgrid[0:SIZE, 0:SIZE]
    near = np.clip(1 - np.hypot(x - SIZE / 2, (y - 22) * 0.85) / 27, 0, 1)
    near = np.floor(near * 5) / 5
    grain = bricks.mean(axis=2, keepdims=True) / bricks.mean()
    out = grain * (np.array([30, 22, 38]) + near[..., None] * np.array([120, 34, -14]))
    return Image.fromarray(out.clip(0, 255).round().astype(np.uint8), "RGB").convert("RGBA")


def outlined(picture):
    """A dark line around the shape: it holds together when the icon is small."""
    solid = np.asarray(picture)[..., 3] > 0
    wide = np.pad(solid, 1)
    around = wide[:-2, 1:-1] | wide[2:, 1:-1] | wide[1:-1, :-2] | wide[1:-1, 2:]
    line = np.zeros((*solid.shape, 4), np.uint8)
    line[around | solid] = (*EDGE, 255)
    out = Image.fromarray(line, "RGBA")
    out.alpha_composite(picture)
    return out


def icon():
    out = wall()
    for k, (x, y) in enumerate(SPARKS):
        out.putpixel((x, y), (255, 157, 46, 255) if k % 2 else (226, 90, 28, 255))
    hearth = Image.open(FORGE / "hearth.png").convert("RGBA")
    layer = Image.new("RGBA", (SIZE, SIZE))
    layer.paste(hearth.crop((FRAME * HEARTH, 0, (FRAME + 1) * HEARTH, HEARTH)), (1, 1))
    out.alpha_composite(outlined(layer))
    last = SIZE - 1
    for k in range(SIZE):
        for spot in ((k, 1), (1, k)):
            out.putpixel(spot, LIT)
        for spot in ((k, last - 1), (last - 1, k)):
            out.putpixel(spot, SHADED)
    for k in range(SIZE):
        for spot in ((k, 0), (k, last), (0, k), (last, k)):
            out.putpixel(spot, EDGE)
    return out.convert("RGB").resize((SIZE * SCALE, SIZE * SCALE), Image.NEAREST)


if __name__ == "__main__":
    drawn = icon()
    for place in (ROOT / "docs/store/icon.png", ROOT / "src/main/resources/doomforge.png"):
        place.parent.mkdir(parents=True, exist_ok=True)
        drawn.save(place, optimize=True)
