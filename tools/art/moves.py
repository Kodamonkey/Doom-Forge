"""Draws the ash wings. Needs Python 3 and Pillow; run `python tools/art/moves.py` from the project folder.

One sheet with every feather (its front, and next to it its back) and the two bones, laid out as AshWings.java
reads them, and a second one with nothing but the embers, which glow.
"""
import random
from pathlib import Path

from PIL import Image

OUT = Path(__file__).resolve().parents[2] / "src/main/resources/assets/doomforge/textures/entity"
SIZE = 64

ASH = [(0x17, 0x15, 0x1A), (0x25, 0x22, 0x28), (0x36, 0x32, 0x38), (0x4B, 0x46, 0x4B), (0x6A, 0x64, 0x66), (0x93, 0x8B, 0x88)]
EMBER = [(0x8E, 0x24, 0x0C), (0xD8, 0x4A, 0x12), (0xFF, 0x86, 0x2B), (0xFF, 0xC9, 0x6E)]

ash = Image.new("RGBA", (SIZE, SIZE))
embers = Image.new("RGBA", (SIZE, SIZE))


def put(x, y, rgb, glows=False):
    ash.putpixel((x, y), (ASH[1] if glows else rgb) + (255,))  # The glow is added to this.
    if glows:
        embers.putpixel((x, y), rgb + (255,))


def feather(u, v, w, h, seed, heat):
    """Narrow at the root, widest past the middle, and burnt away at the tip. The quill still burns inside."""
    rng = random.Random(seed)
    middle = w // 2
    edge = []
    for y in range(h):
        t = y / (h - 1)
        half = w / 2 * min(1, 0.45 + 1.4 * t) * (1 if t < 0.7 else 1 - 0.75 * (t - 0.7) / 0.3)
        edge.append(half + rng.uniform(-0.45, 0.35))
    for y in range(h):
        t = y / (h - 1)
        for x in range(w):
            off = x + 0.5 - w / 2
            if abs(off) > max(0.5, edge[y]) or t > 0.72 and rng.random() < (t - 0.72) * 1.5:
                continue
            # Barbs: stripes that slope down from the quill, lighter towards the tip and on one side.
            stripe = (y + abs(x - middle)) % 3
            tone = 1 + (stripe == 0) + (t > 0.45) + (t > 0.8) + (off > 0 and stripe == 1)
            rgb = ASH[min(tone, len(ASH) - 1)]
            if abs(off) > edge[y] - 1:
                rgb = ASH[0] if off < 0 else ASH[min(tone + 1, len(ASH) - 1)]
            glow = None
            if x == middle and t < 0.78:
                glow = EMBER[3 if t < 0.08 * heat else 2 if t < 0.24 * heat else 1 if t < 0.45 * heat else 0]
                if t > 0.3 * heat and rng.random() < 0.3:
                    glow = None
            elif t > 0.6 and rng.random() < 0.10:
                glow = EMBER[rng.choice((0, 1, 1, 2))]
            for face in (x, 2 * w - 1 - x):  # The back is the same feather seen from behind.
                put(u + face, v + y, glow or rgb, glow is not None)


def bone(u, v, length, thick, seed):
    """All the faces of a box: charcoal with cracks that burn."""
    rng = random.Random(seed)
    for y in range(2 * thick):
        for x in range(2 * (length + thick)):
            crack = rng.random() < 0.16
            put(u + x, v + y, EMBER[rng.choice((1, 2, 2, 3))] if crack else ASH[rng.choice((0, 1, 1, 2))], crack)


for i in range(3):
    feather(10 * i, 0, 5, 20, 11 + i, 1.0 + 0.15 * i)
for i in range(2):
    feather(12 * i, 20, 6, 15, 31 + i, 1.1)
    feather(24 + 10 * i, 20, 5, 9, 51 + i, 1.6)
bone(0, 36, 9, 2, 71)
bone(0, 41, 9, 1, 72)

OUT.mkdir(parents=True, exist_ok=True)
ash.save(OUT / "ash_wings.png")
embers.save(OUT / "ash_wings_embers.png")
