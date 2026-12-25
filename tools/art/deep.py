"""Draws the last smith and his hall, and writes the boxes of his body as a Java class.

Needs Python 3, numpy and Pillow; run `python tools/art/deep.py` from the project folder. The body is the table BODY:
its textures and dev.doomforge.deep.client.VhalShape both come from it, so they cannot disagree.
"""
from pathlib import Path
import json
import math
import sys

import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
TEXTURES = ROOT / "src/main/resources/assets/doomforge/textures"
SHAPE = ROOT / "src/main/java/dev/doomforge/deep/client/VhalShape.java"

IRON = ["0d0c10", "17161b", "26252d", "383842", "50515d", "6d6f7c", "9497a3", "c3c6cf"]
COAL = ["0b090b", "141013", "1f191c", "2d2528", "3e3437", "544649"]
FIRE = ["2a0a0c", "4a1410", "8c2814", "d4501c", "ff8a2e", "ffc35c", "fff1b8"]
VIOLET = ["1b1029", "33204d", "533080", "7a49b8", "a778e8", "d3b4ff"]
GREEN = ["0f3a2a", "145238", "1f7f55", "3ddc84", "c9ffe2"]
LEATHER = ["120c0b", "1e1412", "2c1d18", "3d2a20", "53392a"]


def rgb(h):
    return np.array([int(h[i:i + 2], 16) for i in (0, 2, 4)], float)


def ramp(colours, t):
    """The colour at t, from 0 to 1, without blending: pixel art keeps to its palette."""
    table = np.array([rgb(c) for c in colours])
    return table[np.clip((np.asarray(t) * len(colours)).astype(int), 0, len(colours) - 1)]


def noise(rng, w, h, cell):
    """Soft blotches of about `cell` pixels, from 0 to 1."""
    gw, gh = int(w / cell) + 3, int(h / cell) + 3
    grid = rng.random((gh, gw))
    ys, xs = np.mgrid[0:h, 0:w] / cell
    x0, y0 = xs.astype(int), ys.astype(int)
    fx, fy = xs - x0, ys - y0
    top = grid[y0, x0] * (1 - fx) + grid[y0, x0 + 1] * fx
    low = grid[y0 + 1, x0] * (1 - fx) + grid[y0 + 1, x0 + 1] * fx
    return top * (1 - fy) + low * fy


def cracks(rng, w, h, cell):
    """Distance to the nearest border of a broken surface: small on the cracks."""
    n = max(2, int(w * h / cell ** 2) + 2)
    px, py = rng.random(n) * (w + 4) - 2, rng.random(n) * (h + 4) - 2
    ys, xs = np.mgrid[0:h, 0:w]
    d = np.sort(np.hypot(xs[..., None] - px, ys[..., None] - py), axis=-1)
    return d[..., 1] - d[..., 0]


class Face:
    """One side of a box: its colours and how it glows in each of the three phases, 0 to 1 each."""

    def __init__(self, w, h):
        self.colour = np.zeros((h, w, 4))
        self.colour[..., 3] = 255
        self.glow = np.zeros((3, h, w, 3))

    def paint(self, mask, colour):
        self.colour[..., :3] = np.where(mask[..., None], colour, self.colour[..., :3])

    def shine(self, mask, colour, phases=(0, 1, 2), strength=1.0):
        self.paint(mask, colour)
        for p in phases:
            self.glow[p] = np.where(mask[..., None], np.asarray(colour) * strength, self.glow[p])


SHADE = {"top": 0.16, "front": 0.05, "left": -0.02, "right": -0.02, "back": -0.05, "bottom": -0.2}


def plate(rng, w, h, side, tone=0.42, rivets=True, colours=IRON, edge=0.2):
    """A worn sheet of iron: light on its upper border, dark on its lower one."""
    f = Face(w, h)
    t = tone + SHADE[side] + (noise(rng, w, h, 3.5) - 0.5) * 0.26 + (rng.random((h, w)) - 0.5) * 0.1
    ys, xs = np.mgrid[0:h, 0:w]
    if w > 3 and h > 3:
        t = np.where(ys == 0, t + edge, t)
        t = np.where((xs == 0) | (xs == w - 1), t + edge * 0.4, t)
        t = np.where(ys == h - 1, t - edge * 1.1, t)
    # Scratches down to the bare metal.
    for _ in range(w * h // 70):
        x, y, n = rng.integers(w), rng.integers(h), rng.integers(2, 5)
        for i in range(n):
            if 0 <= y + i // 2 < h and x + i < w:
                t[y + i // 2, x + i] += 0.14
    f.colour[..., :3] = ramp(colours, np.clip(t, 0, 0.99))
    if rivets and w >= 7 and h >= 7:
        for x in (1, w - 2):
            for y in (1, h - 2):
                f.colour[y, x, :3] = rgb(colours[-2])
                f.colour[min(h - 1, y + 1), x, :3] = rgb(colours[0])
    return f


def flesh(rng, w, h, side, heat=0.0):
    """Skin like burnt coal; it opens in cracks of fire, more of them in each phase."""
    f = Face(w, h)
    t = 0.45 + SHADE[side] + (noise(rng, w, h, 3) - 0.5) * 0.5 + (rng.random((h, w)) - 0.5) * 0.15
    f.colour[..., :3] = ramp(COAL, np.clip(t, 0, 0.99))
    c = cracks(rng, w, h, 4.5)
    for phase, limit in enumerate((0.3 + heat, 0.5 + heat, 0.75 + heat)):
        on = c < limit
        hot = ramp(FIRE[2:6], np.clip(1 - c / max(0.01, limit), 0, 0.99))
        f.glow[phase] = np.where(on[..., None], hot, 0)
    f.paint(c < 0.35 + heat, rgb(FIRE[2]))
    f.paint((c >= 0.35 + heat) & (c < 0.9), rgb(COAL[0]))
    return f


def molten(rng, w, h, side):
    """The arm he works the metal with: more fire than crust."""
    f = Face(w, h)
    c = cracks(rng, w, h, 4.2)
    fade = np.mgrid[0:h, 0:w][0] / max(1, h - 1) if side not in ("top", "bottom") else np.full((h, w), 0.6)
    crust = c > 0.7 + 1.1 * fade
    hot = ramp(FIRE[2:6], np.clip(0.95 - c / 2.6 + (noise(rng, w, h, 4) - 0.5) * 0.4, 0, 0.99))
    f.shine(~crust, hot, strength=0.7)
    f.paint(crust, ramp(COAL, np.clip(0.3 + (noise(rng, w, h, 2) - 0.5) * 0.6, 0, 0.99)))
    return f


def leather(rng, w, h, side):
    f = Face(w, h)
    ys, xs = np.mgrid[0:h, 0:w]
    t = 0.55 + SHADE[side] + (noise(rng, w, h, 3) - 0.5) * 0.5 - ys / h * 0.25
    f.colour[..., :3] = ramp(LEATHER, np.clip(t, 0, 0.99))
    f.paint((ys == h - 1) & (rng.random((h, w)) < 0.6), rgb(LEATHER[0]))
    if side == "front" and w > 6:
        # Sewn and studded with iron, and burnt by a life of sparks.
        f.paint((xs == 1) | (xs == w - 2), rgb(LEATHER[4]))
        for y in range(2, h, 4):
            for x in (1, w - 2):
                f.colour[y, x, :3] = rgb(IRON[6])
        for _ in range(5):
            f.colour[rng.integers(3, h), rng.integers(2, w - 2), :3] = rgb(FIRE[2])
    return f


def brick(rng, w, h, side):
    """The little forge he carries on his back."""
    f = Face(w, h)
    ys, xs = np.mgrid[0:h, 0:w]
    row = ys // 3
    joint = (ys % 3 == 2) | ((xs + (row % 2) * 3) % 6 == 5)
    t = 0.42 + SHADE[side] + (noise(rng, w, h, 2) - 0.5) * 0.35
    f.colour[..., :3] = ramp(IRON[:6], np.clip(t, 0, 0.99))
    f.paint(joint, rgb(IRON[0]))
    hot = joint & (noise(rng, w, h, 4) > 0.62)
    f.glow[1] = np.where(hot[..., None], rgb(FIRE[3]), 0)
    f.glow[2] = np.where((joint & (noise(rng, w, h, 4) > 0.4))[..., None], rgb(FIRE[4]), 0)
    if side == "back" and w > 12:
        for x0 in (3, w // 2 + 1):
            window = (xs >= x0) & (xs < x0 + 5) & (ys >= 4) & (ys < 10)
            bar = window & ((xs - x0) % 2 == 1)
            f.shine(window, ramp(FIRE[2:], np.clip((ys - 2) / 9 + (rng.random((h, w)) - 0.5) * 0.2, 0, 0.99)))
            f.shine(bar, rgb(IRON[1]), strength=0)
    return f


def chimney(rng, w, h, side):
    f = plate(rng, w, h, side, 0.34, False)
    if side in ("top",):
        ys, xs = np.mgrid[0:h, 0:w]
        inside = (xs > 0) & (xs < w - 1) & (ys > 0) & (ys < h - 1)
        f.shine(inside, rgb(FIRE[4]))
    elif side != "bottom":
        ys = np.mgrid[0:h, 0:w][0]
        for band in (1, h // 2):
            f.paint(ys == band, rgb(IRON[5]))
            f.paint(ys == band + 1, rgb(IRON[1]))
    return f


def chain(rng, w, h, side):
    f = Face(w, h)
    ys, xs = np.mgrid[0:h, 0:w]
    on = np.where(ys % 4 < 3, (xs == 0) | (xs == w - 1) | (ys % 4 == 0) | (ys % 4 == 2), xs == w // 2) if w > 2 else ys % 3 < 2
    f.colour[..., :3] = ramp(IRON, np.clip(0.55 + (rng.random((h, w)) - 0.5) * 0.3 - (ys % 4) * 0.06, 0, 0.99))
    f.colour[..., 3] = np.where(on, 255, 0)
    return f


LETTERS = {"k": IRON[0], "K": IRON[1], "d": IRON[2], "D": IRON[3], "S": IRON[4], "s": IRON[5], "w": IRON[6], "W": IRON[7],
           "c": COAL[1], "C": COAL[2], "a": COAL[3], "A": COAL[4], "B": COAL[5]}
HOT = {"1": FIRE[1], "2": FIRE[2], "3": FIRE[3], "4": FIRE[4], "5": FIRE[5], "6": FIRE[6]}


def drawn(text):
    rows = [r.strip() for r in text.strip().splitlines()]
    f = Face(len(rows[0]), len(rows))
    for y, row in enumerate(rows):
        for x, letter in enumerate(row):
            if letter == ".":
                f.colour[y, x, 3] = 0
            elif letter in HOT:
                f.colour[y, x, :3] = rgb(HOT[letter])
                f.glow[:, y, x] = rgb(HOT[letter])
            else:
                f.colour[y, x, :3] = rgb(LETTERS[letter])
    return f


# A door of iron for a face: one eye burns, the other one was welded shut.
MASK = """
wwsssssssssw
sSDDDwsDDDSs
swDDDwsDDDws
sssssWWsssss
kkkkkSsDsDdS
k3565SsdwDws
kk345SsDdwdS
SkkkkSswDsDs
SDDDSwsSDDDS
SDdDSwsSDdDS
Sk4kSssSk4kS
Sk5k5s5k5k5S
Sk4k4S4k4k4S
Sk3k3S3k3k3S
SDkDkDDkDkDd
.dSSSSSSSSd.
"""

# What there was behind it.
FACE = """
cCaAAAAaCc
CaA4aaAAaC
aAAa4aaBAa
kkkCa4akkk
k564CakC46
kk54kakk45
cCkkA3akkC
CaAaA3AaaC
CAkkkkkkAC
Ck454545kC
Ck3k5k3kkC
cCkkkkkkCc
"""

DOOR = """
wssss
sDDDS
s4k4S
s5k5S
s5k5S
s5k5S
s4k4S
s3k3S
sDDDS
SdddK
"""

GRATE = """
2333333332
3445555443
3456666543
3456666543
4566666654
4566666654
3456666543
3445555443
2344444432
1223333221
"""


def furnace(rng, w, h, side):
    return drawn(GRATE) if side == "front" else plate(rng, w, h, side, 0.1, False)


def door(mirrored):
    def make(rng, w, h, side):
        if side in ("front", "back"):
            f = drawn(DOOR)
            if mirrored == (side == "front"):
                f.colour, f.glow = f.colour[:, ::-1], f.glow[:, :, ::-1]
            if side == "back":
                f.glow[:] = 0
            return f
        return plate(rng, w, h, side, 0.4, False)
    return make


def mask(half):
    def make(rng, w, h, side):
        if side == "front":
            f = drawn(MASK)
            f.colour, f.glow = f.colour[:, half * 6:half * 6 + 6], f.glow[:, :, half * 6:half * 6 + 6]
            return f
        return plate(rng, w, h, side, 0.42, False)
    return make


def face(rng, w, h, side):
    if side == "front":
        f = drawn(FACE)
        return f
    return flesh(rng, w, h, side, 0.1)


def iron(tone=0.42, rivets=True):
    return lambda rng, w, h, side: plate(rng, w, h, side, tone, rivets)


def skin(heat=0.0):
    return lambda rng, w, h, side: flesh(rng, w, h, side, heat)


def hammer_head(rng, w, h, side):
    """The face of the hammer is worn bright and still hot from the last blow."""
    f = plate(rng, w, h, side, 0.4, True)
    ys, xs = np.mgrid[0:h, 0:w]
    if side in ("left", "right") and w > 12:
        for x in (w // 4, w - 1 - w // 4):
            f.paint(xs == x, rgb(IRON[1]))
            f.paint(xs == x + 1, rgb(IRON[6]))
        rune = drawn("""
            .4.4.
            44544
            .454.
            .454.
            44544
            .4.4.
            """)
        y0, x0 = h // 2 - 3, w // 2 - 2
        on = rune.colour[..., 3] > 0
        f.colour[y0:y0 + 6, x0:x0 + 5][on] = rune.colour[on]
        for p in range(3):
            f.glow[p, y0:y0 + 6, x0:x0 + 5][on] = rune.glow[p][on]
    if side in ("top", "bottom"):
        r = np.hypot(xs - (w - 1) / 2, ys - (h - 1) / 2) / (max(w, h) / 2)
        hot = r < 0.75
        f.paint(hot, ramp(IRON[4:], np.clip(0.8 - r * 0.6 + (rng.random((h, w)) - 0.5) * 0.3, 0, 0.99)))
        warm = np.clip(1 - r + (noise(rng, w, h, 3) - 0.5) * 0.5, 0, 1)
        for p, k in enumerate((0.55, 0.8, 0.8)):
            f.glow[p] = ramp(FIRE, warm * 0.75)[...] * (warm > 0.25)[..., None] * k
    return f


def blade(rng, w, h, side):
    """Unfinished: black iron in the middle and a white hot edge full of notches. Its length runs along z."""
    f = Face(w, h)
    ys, xs = np.mgrid[0:h, 0:w]
    if side in ("left", "right"):
        low = h - 1 - ys
        t = 0.35 + (noise(rng, w, h, 4) - 0.5) * 0.5
        f.colour[..., :3] = ramp(IRON, np.clip(t, 0, 0.99))
        notch = (noise(np.random.default_rng(5), w, h, 2.5) > 0.7) & (low < 2)
        edge = low < 3 + (noise(np.random.default_rng(6), w, h, 5) * 3).astype(int)
        f.shine(edge, ramp(FIRE[3:], np.clip(1 - low / 5 + (rng.random((h, w)) - 0.5) * 0.15, 0, 0.99)))
        vein = (np.abs(ys - (h * 0.3 + np.sin(xs * 0.55) * 1.3)) < 0.7)
        f.shine(vein, rgb(FIRE[4]))
        f.colour[notch, 3] = 0
        for p in range(3):
            f.glow[p][notch] = 0
    else:
        f.shine(np.ones((h, w), bool), rgb(FIRE[5] if side == "bottom" else FIRE[2]), strength=1 if side == "bottom" else 0.3)
    return f


def wood(rng, w, h, side):
    f = Face(w, h)
    ys, xs = np.mgrid[0:h, 0:w]
    along = xs if w > h else ys
    t = 0.5 + SHADE[side] + (rng.random((h, w)) - 0.5) * 0.3
    f.colour[..., :3] = ramp(LEATHER, np.clip(t, 0, 0.99))
    f.paint(along % 6 == 0, rgb(IRON[4]))
    return f


# name, parent, pivot in pixels from the parent's, boxes: (corner, size, material). y goes down and -z is ahead.
BODY = [
    ("hips", None, (0, 4, 0), [
        ((-8, -5, -5.5), (16, 7, 11), iron(0.34)),
        ((-2.5, -4.5, -7), (5, 5, 2), iron(0.6, False)),
    ]),
    ("apron", "hips", (0, 1, -5.5), [((-6.5, 0, -1), (13, 14, 1), leather)]),
    ("tail", "hips", (0, 1, 5.5), [((-7, 0, 0), (14, 11, 1), leather)]),
    ("belly", "hips", (0, -3, 0), [((-7.5, -7, -5), (15, 9, 10), skin(0.05))]),
    ("chest", "belly", (0, -6, 0), [
        ((-12, -14, -8), (24, 15, 15), iron(0.4)),
        ((-13, -15, -5), (26, 4, 11), iron(0.5, False)),
        ((-5, -10, -8.6), (10, 10, 1), furnace),
    ]),
    ("door_right", "chest", (-5, -10, -8.7), [((0, 0, -1), (5, 10, 1), door(False))]),
    ("door_left", "chest", (5, -10, -8.7), [((-5, 0, -1), (5, 10, 1), door(True))]),
    ("forge", "chest", (0, -8, 7), [
        ((-10, -10, -1), (20, 17, 9), brick),
        ((-11, -12, -2), (22, 3, 11), iron(0.38, False)),
    ]),
    ("chimney_right", "forge", (-5.5, -11, 4), [((-3, -13, -3), (6, 14, 6), chimney), ((-3.5, -15, -3.5), (7, 3, 7), chimney)]),
    ("chimney_left", "forge", (5.5, -11, 3), [((-2.5, -8, -2.5), (5, 9, 5), chimney), ((-3, -10, -3), (6, 3, 6), chimney)]),
    ("head", "chest", (0, -13, -7), [
        ((-5, -9, -8), (10, 12, 9), face),
        ((-6, -11, -7), (12, 4, 9), iron(0.36, False)),
    ]),
    ("mask_right", "head", (0, 0, 0), [((-6, -12, -10), (6, 16, 3), mask(0))]),
    ("mask_left", "head", (0, 0, 0), [((0, -12, -10), (6, 16, 3), mask(1))]),
    ("beard", "head", (0, 3, -9), [
        ((-5.5, 0, 0), (3, 8, 0), chain), ((-2.5, 0, -0.4), (3, 13, 0), chain), ((0.5, 0, 0), (3, 10, 0), chain),
        ((3.2, 0, -0.3), (3, 7, 0), chain),
    ]),
    ("arm_right", "chest", (-14, -9, 0), [
        ((-6, -3, -4.5), (8, 15, 9), skin(0.0)),
        ((-9, -7, -7), (12, 9, 14), iron(0.46)),
        ((-10, -4, -5), (2, 5, 10), iron(0.58, False)),
    ]),
    ("fore_right", "arm_right", (-2, 11, 0), [
        ((-5.5, 0, -5.5), (11, 12, 11), iron(0.38)),
        ((-6, 1, -6), (12, 3, 12), iron(0.55, False)),
        ((-4.5, 12, -5), (9, 6, 10), skin(0.1)),
    ]),
    ("hammer", "fore_right", (0, 15, 0), [
        ((-1.5, -1.5, -26), (3, 3, 38), iron(0.6, False)),
        ((-5.5, -11, -37), (11, 22, 13), hammer_head),
        ((-6, -5, -38), (12, 3, 15), iron(0.6, False)),
        ((-6, 2, -38), (12, 3, 15), iron(0.6, False)),
        ((-2.5, -2.5, 11), (5, 5, 4), iron(0.6, False)),
    ]),
    ("blade", "fore_right", (0, 15, 0), [
        ((-1.5, -1.5, -3), (3, 3, 13), wood),
        ((-2.5, -6, -6), (5, 12, 3), iron(0.55, False)),
        ((-1, -4, -46), (2, 11, 40), blade),
        ((-0.9, 0, -54), (2, 6, 8), blade),
    ]),
    ("arm_left", "chest", (14, -9, 0), [
        ((-2, -3, -4.5), (8, 15, 9), skin(0.1)),
        ((-2, -6, -6), (10, 7, 12), iron(0.42)),
    ]),
    ("fore_left", "arm_left", (2, 11, 0), [
        ((-5, 0, -5), (10, 12, 10), molten),
        ((-5, 11, -5.5), (10, 7, 11), molten),
        ((-5.5, 3, -5.5), (11, 2, 11), iron(0.4, False)),
    ]),
    ("leg_right", "hips", (-5.5, 0, 0), [((-4.5, -1, -5), (9, 12, 10), skin(0.0)), ((-5.5, -1, -4), (3, 9, 8), iron(0.42))]),
    ("shin_right", "leg_right", (0, 10, 0), [
        ((-5, 0, -5), (10, 10, 10), iron(0.38)),
        ((-4, -2, -6.5), (8, 5, 3), iron(0.55, False)),
        ((-5.5, 6, -8), (11, 4, 14), iron(0.46, False)),
    ]),
    ("leg_left", "hips", (5.5, 0, 0), [((-4.5, -1, -5), (9, 12, 10), skin(0.0)), ((2.5, -1, -4), (3, 9, 8), iron(0.42))]),
    ("shin_left", "leg_left", (0, 10, 0), [
        ((-5, 0, -5), (10, 10, 10), iron(0.38)),
        ((-4, -2, -6.5), (8, 5, 3), iron(0.55, False)),
        ((-5.5, 6, -8), (11, 4, 14), iron(0.46, False)),
    ]),
]
SHEET = 256


def pack(boxes):
    """Shelves, the tallest first. Gives each box the corner of its unfolded sides."""
    order = sorted(range(len(boxes)), key=lambda i: -(boxes[i][1] + boxes[i][2]))
    at, x, y, shelf = {}, 0, 0, 0
    for i in order:
        w, h, d = boxes[i]
        bw, bh = 2 * (w + d), h + d
        if x + bw > SHEET:
            x, y, shelf = 0, y + shelf, 0
        at[i] = (x, y)
        x += bw
        shelf = max(shelf, bh)
    if y + shelf > SHEET:
        sys.exit(f"the body does not fit: {y + shelf}")
    return at


def body():
    boxes = [(part, *box) for part in BODY for box in part[3]]
    at = pack([b[2] for b in boxes])
    sheet = np.zeros((SHEET, SHEET, 4))
    glow = np.zeros((3, SHEET, SHEET, 3))
    for i, (part, corner, (w, h, d), material) in enumerate(boxes):
        u, v = at[i]
        sides = {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h),
                 "front": (u + d, v + d, w, h), "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}
        for n, (side, (x, y, fw, fh)) in enumerate(sides.items()):
            if fw == 0 or fh == 0:
                continue
            f = material(np.random.default_rng(1000 * i + n), fw, fh, side)
            assert f.colour.shape[:2] == (fh, fw), (part[0], side, f.colour.shape, (fh, fw))
            sheet[y:y + fh, x:x + fw] = f.colour
            glow[:, y:y + fh, x:x + fw] = f.glow
    out = TEXTURES / "entity/vhal"
    out.mkdir(parents=True, exist_ok=True)
    Image.fromarray(sheet.astype(np.uint8), "RGBA").save(out / "vhal.png")
    for p in range(3):
        g = np.concatenate([glow[p], np.full((SHEET, SHEET, 1), 255.0)], -1)
        g[glow[p].sum(-1) == 0] = 0
        Image.fromarray(g.clip(0, 255).astype(np.uint8), "RGBA").save(out / f"glow_{p + 1}.png")
    write_shape(at)
    return at


def write_shape(at):
    def n(v):
        return f"{v:g}F"

    lines, i = [], 0
    for name, parent, pivot, boxes in BODY:
        lines.append(f'        PartDefinition {name} = {parent or "root"}.addOrReplaceChild("{name}", CubeListBuilder.create()')
        for corner, size, _ in boxes:
            u, v = at[i]
            i += 1
            lines.append(f"                .texOffs({u}, {v}).addBox({', '.join(n(c) for c in corner)}, {', '.join(n(s) for s in size)})")
        lines[-1] += f", PartPose.offset({', '.join(n(p) for p in pivot)}));"
    children = {p[1] for p in BODY}
    for name, *_ in BODY:
        if name not in children:
            for k, line in enumerate(lines):
                lines[k] = line.replace(f"        PartDefinition {name} = ", "        ")
    SHAPE.parent.mkdir(parents=True, exist_ok=True)
    SHAPE.write_text("""package dev.doomforge.deep.client;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** The boxes of the last smith. Written by {@code tools/art/deep.py}: change them there. */
final class VhalShape {
    private VhalShape() {
    }

    static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
""" + "\n".join(lines) + f"""
        return LayerDefinition.create(mesh, {SHEET}, {SHEET});
    }}
}}
""", encoding="utf-8", newline="\n")


def tileable(rng, size, cell):
    """Soft blotches that go on past the border."""
    n = size // cell
    grid = rng.random((n, n))
    ys, xs = np.mgrid[0:size, 0:size] / cell
    x0, y0 = xs.astype(int), ys.astype(int)
    fx, fy = xs - x0, ys - y0

    def at(y, x):
        return grid[y % n, x % n]
    return (at(y0, x0) * (1 - fx) + at(y0, x0 + 1) * fx) * (1 - fy) + (at(y0 + 1, x0) * (1 - fx) + at(y0 + 1, x0 + 1) * fx) * fy


def grain(rng, tone, blotch=0.12, speck=0.07):
    return tone + (tileable(rng, 16, 4) - 0.5) * blotch * 2 + (rng.random((16, 16)) - 0.5) * speck * 2


def bevel(t, light=0.14, dark=0.16):
    t[0, :] += light
    t[:, 0] += light * 0.5
    t[-1, :] -= dark
    t[:, -1] -= dark * 0.6
    return t


def metal(t, colours=IRON):
    return ramp(colours, np.clip(t, 0, 0.99)).astype(np.uint8)


def heat(frames, seed, tone, spread, speed=1):
    """Molten metal that creeps: blotches that slide one over the other and close the loop."""
    rng = np.random.default_rng(seed)
    a, b = tileable(rng, 16, 4), tileable(rng, 16, 8)
    out = []
    for i in range(frames):
        s = 16 * i // frames * speed
        out.append(tone + (np.roll(a, s, 0) + np.roll(b, -s, 1) - 1) * spread)
    return out


# The fire behind the teeth is one picture, four blocks wide and four high.
BLAZE = 64


def wavy(rng, size, cw, ch):
    """Blotches cw wide and ch high that go on past the border."""
    grid = rng.random((size // ch, size // cw))
    ys, xs = np.mgrid[0:size, 0:size].astype(float)
    ys, xs = ys / ch, xs / cw
    y0, x0 = ys.astype(int), xs.astype(int)
    fy, fx = ys - y0, xs - x0
    fy, fx = fy * fy * (3 - 2 * fy), fx * fx * (3 - 2 * fx)

    def at(y, x):
        return grid[y % grid.shape[0], x % grid.shape[1]]
    return (at(y0, x0) * (1 - fx) + at(y0, x0 + 1) * fx) * (1 - fy) + (at(y0 + 1, x0) * (1 - fx) + at(y0 + 1, x0 + 1) * fx) * fy


def blaze(tone, spread, frames=16):
    """Tongues that climb at two speeds and sway."""
    rng = np.random.default_rng(170)
    big, small, fine = wavy(rng, BLAZE, 16, 32), wavy(rng, BLAZE, 8, 16), wavy(rng, BLAZE, 4, 8)
    out = []
    for i in range(frames):
        turn = i / frames
        sway = np.round(2 * np.sin(2 * np.pi * (np.arange(BLAZE) / 32 + turn))).astype(int)
        t = 0.45 * np.roll(big, -int(BLAZE * turn), 0) + np.roll(small, -int(2 * BLAZE * turn), 0) \
            + 0.5 * np.roll(fine, -int(2 * BLAZE * turn), 0)
        t = np.array([np.roll(t[y], sway[y]) for y in range(BLAZE)])
        out.append(tone + (t - 0.97) * spread)
    return out


MOUTH = 192


def flames(seed, h, top, wild, hot, coolest=0, cells=(24, 12, 6), frames=24):
    """
    One picture as wide as the great mouth, so that nothing of it repeats, and with its frames in six columns.
    top(x) is how high the tongues reach at x, from -1 to 1, as a share of the picture; hot(x), how hot they burn there.
    """
    rng = np.random.default_rng(seed)

    def blotches(cw, ch):
        grid = rng.random((h // ch, MOUTH // cw))
        ys, xs = np.mgrid[0:h, 0:MOUTH].astype(float)
        ys, xs = ys / ch, xs / cw
        y0, x0 = ys.astype(int), xs.astype(int)
        fy, fx = ys - y0, xs - x0
        fy, fx = fy * fy * (3 - 2 * fy), fx * fx * (3 - 2 * fx)

        def at(y, x):
            return grid[y % grid.shape[0], x % grid.shape[1]]
        return (at(y0, x0) * (1 - fx) + at(y0, x0 + 1) * fx) * (1 - fy) \
            + (at(y0 + 1, x0) * (1 - fx) + at(y0 + 1, x0 + 1) * fx) * fy
    big, middle, fine = blotches(cells[0], h // 2), blotches(cells[1], h // 4), blotches(cells[2], h // 8)
    ys, xs = np.mgrid[0:h, 0:MOUTH]
    up, x = (h - 1 - ys) / h, (xs - (MOUTH - 1) / 2) / (MOUTH / 2)
    share = up / np.maximum(top(x), 1e-3)
    colours = np.array([rgb(c) for c in FIRE])
    out = []
    for i in range(frames):
        turn = i / frames
        sway = np.round((1.5 + 4 * up[:, 0]) * np.sin(2 * np.pi * (up[:, 0] * 1.5 - turn))).astype(int)
        n = 0.5 * np.roll(big, -int(h * turn), 0) + 0.33 * np.roll(middle, -int(2 * h * turn), 0) \
            + 0.17 * np.roll(fine, -int(2 * h * turn), 0) - 0.5
        n = np.array([np.roll(n[y], sway[y]) for y in range(h)])
        # From 1 at the foot to 0 where the tongues end; none of them is cut by the edge of the picture.
        body = 1 - share + n * wild * (0.35 + share) - 3 * np.clip(up - 0.78, 0, 1)
        warm = np.clip(body, 0, 1) ** 0.9 * hot(x) * 0.62 + n * 0.95 + 0.12
        frame = np.zeros((h, MOUTH, 4), np.uint8)
        frame[..., :3] = colours[np.clip((warm * 7).astype(int), coolest, 6)]
        frame[..., 3] = np.select([body <= 0, body < 0.05, body < 0.12], [0, 120, 190], 255)
        out.append(frame)
    return np.concatenate([np.concatenate(out[i:i + 6], 1) for i in range(0, frames, 6)], 0)


def great_fire():
    """What burns behind the teeth: three sheets one before the other, the nearest the lowest and the hottest."""
    (TEXTURES / "environment").mkdir(exist_ok=True)
    for name, sheet in (
            ("back", flames(400, 208, lambda x: 1.05 * np.sqrt(np.clip(1 - 0.72 * x ** 2, 0, 1)), 1.7,
                            lambda x: 0.95 - 0.6 * np.abs(x) ** 1.3)),
            ("middle", flames(401, 160, lambda x: 0.86 * np.exp(-(x / 0.62) ** 2) + 0.14, 2.3,
                              lambda x: 1.15 - 0.5 * np.abs(x), 2, (16, 8, 8))),
            ("front", flames(402, 96, lambda x: 0.7 * np.exp(-(x / 0.75) ** 4) + 0.1, 2.6,
                             lambda x: 1.25 - 0.35 * np.abs(x), 3, (16, 8, 4)))):
        Image.fromarray(sheet, "RGBA").save(TEXTURES / f"environment/great_fire_{name}.png")


def strip(path, frames, time, interpolate=True):
    Image.fromarray(np.concatenate(frames).astype(np.uint8), "RGB").save(path)
    Path(str(path) + ".mcmeta").write_text(json.dumps({"animation": {"frametime": time, "interpolate": interpolate}}, indent=2) + "\n",
                                           encoding="utf-8", newline="\n")


def blocks():
    out = TEXTURES / "block"

    def save(name, pixels):
        Image.fromarray(pixels.astype(np.uint8), "RGB").save(out / f"{name}.png")

    # The floor is the darkest thing in the hall: whatever is drawn on it has to be seen.
    for i in range(3):
        rng = np.random.default_rng(100 + i)
        t = bevel(grain(rng, 0.2, 0.1, 0.05), 0.1, 0.12)
        p = metal(t)
        if i < 2:
            for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
                p[y, x] = rgb(IRON[4])
                p[y + 1, x] = rgb(IRON[0])
        if i == 1:
            for k in range(6):
                p[5 + k // 2, 4 + k] = rgb(IRON[3])
        if i == 2:
            c = cracks(np.random.default_rng(7), 16, 16, 7)
            p[c < 0.5] = rgb(IRON[0])
        save(f"hall_plate_{i}", p)
    rng = np.random.default_rng(110)
    t = grain(rng, 0.33, 0.08, 0.05)
    t[7:9, :] -= 0.08
    t = bevel(t, 0.16, 0.18)
    save("hall_tile", metal(t))
    rng = np.random.default_rng(111)
    save("hall_iron", metal(bevel(grain(rng, 0.45, 0.16, 0.08), 0.18, 0.2)))
    # Cast border: a groove with old gold in it.
    rng = np.random.default_rng(112)
    t = bevel(grain(rng, 0.4, 0.1, 0.06), 0.2, 0.22)
    t[5, :] -= 0.2
    t[10, :] += 0.12
    p = metal(t)
    for x in range(16):
        for y in range(6, 10):
            on = (x + y) % 8 in (0, 1) if y < 8 else (x - y) % 8 in (0, 1)
            p[y, x] = rgb("8a5a26" if on and y != 9 else "5a3718" if on else IRON[1])
    save("hall_trim", p)
    for i in range(2):
        rng = np.random.default_rng(120 + i)
        t = grain(rng, 0.56, 0.22, 0.1)
        ys, xs = np.mgrid[0:16, 0:16]
        row = ys // 4
        joint = (ys % 4 == 3) | ((xs + (row % 2) * 4) % 8 == 7)
        t = np.where(ys % 4 == 0, t + 0.14, t)
        tone = rng.random((4, 3))
        t += (tone[row, ((xs + (row % 2) * 4) // 8) % 3] - 0.5) * 0.18
        t = np.where(joint, 0.02, t)
        save(f"hall_brick_{i}", metal(t, COAL))
    rng = np.random.default_rng(130)
    t = grain(rng, 0.36, 0.12, 0.07)
    t[:, 0:2] += 0.2
    t[:, 14:] -= 0.16
    t[:, 7:9] -= 0.14
    t[0, :] += 0.12
    t[15, :] -= 0.12
    p = metal(t)
    for y in (3, 11):
        for x in (4, 11):
            p[y, x], p[y + 1, x] = rgb(IRON[6]), rgb(IRON[0])
    save("hall_rib", p)
    # The face of the anvil has been hammered on without rest.
    rng = np.random.default_rng(140)
    t = grain(rng, 0.62, 0.14, 0.08)
    for _ in range(9):
        x, y = rng.integers(1, 14, 2)
        t[y, x:x + 2] -= 0.2
        t[y + 1, x:x + 2] += 0.12
    save("hall_anvil_side", metal(bevel(t - 0.12)))
    strip(out / "hall_anvil_top.png", [np.where((f > 0.5)[..., None], ramp(FIRE, np.clip(f * 0.9, 0, 0.99)), metal(t))
                                       for f in heat(8, 141, 0.42, 0.75)], 5)
    # Slits with fire behind.
    bars = np.array([[x % 5 in (0, 4) or y in (0, 15) for x in range(16)] for y in range(16)])
    frame = metal(grain(np.random.default_rng(150), 0.3))
    strip(out / "hall_embers.png", [np.where(bars[..., None], frame, ramp(FIRE, np.clip(f, 0.2, 0.99))) for f in heat(8, 151, 0.62, 0.5)], 4)
    # A channel: iron lips and, between them, crust or metal.
    lip = metal(bevel(grain(np.random.default_rng(160), 0.26, 0.08, 0.05), 0.1, 0.1))
    ys, xs = np.mgrid[0:16, 0:16]
    side = np.minimum(np.minimum(xs, 15 - xs), np.minimum(ys, 15 - ys)) < 1
    crust = cracks(np.random.default_rng(161), 16, 16, 5.5)
    cold = ramp(COAL, np.clip(grain(np.random.default_rng(162), 0.35, 0.2, 0.1), 0, 0.99))
    # Metal that only runs harms nobody: a dull red, so that orange on the floor always means that it burns.
    for name, tone, limit, spread, time in (("cold", 0.2, 0.55, 0.22, 10), ("running", 0.24, 1.7, 0.2, 6),
                                             ("warning", 0.74, 3.2, 0.5, 3), ("burning", 0.86, 9, 0.5, 2)):
        frames = []
        for f in heat(8, 163, tone, spread):
            hot = ramp(FIRE, np.clip(f + 0.12 * (1 - crust / limit), 0.12, 0.42 if name == "running" else 0.99))
            frames.append(np.where(side[..., None], lip, np.where((crust < limit)[..., None], hot, cold)))
        strip(out / f"hall_channel_{name}.png", frames, time)
    # The embers of the far wall of the great mouth and what burns in the vents over it, from a sleeping furnace to a roaring one.
    for name, tone, spread, time in (("low", 0.4, 0.75, 5), ("high", 0.6, 0.7, 3), ("roaring", 0.78, 0.6, 2)):
        strip(out / f"hall_fire_{name}.png", [ramp(FIRE, np.clip(f, 0, 0.99)) for f in blaze(tone, spread)], time)


def ghosts():
    """What is left of him at the end, and the Echo of his cuts: the same sheet in other colours."""
    out = TEXTURES / "entity/vhal"
    body_sheet = np.asarray(Image.open(out / "vhal.png")).astype(float)
    glow = np.asarray(Image.open(out / "glow_3.png")).astype(float)
    rng = np.random.default_rng(200)
    on = body_sheet[..., 3] > 0
    order = np.clip(noise(rng, SHEET, SHEET, 5) * 0.75 + rng.random((SHEET, SHEET)) * 0.3, 0.02, 1)
    ash = np.zeros((SHEET, SHEET, 4))
    ash[..., :3] = ramp(FIRE, order)
    ash[..., 3] = np.where(on, order * 255, 0)
    Image.fromarray(ash.astype(np.uint8), "RGBA").save(out / "ash.png")
    grey = body_sheet[..., :3].mean(-1) / 255
    lit = glow[..., :3].mean(-1) / 255
    shade = np.zeros((SHEET, SHEET, 4))
    shade[..., :3] = ramp(VIOLET, np.clip(0.15 + grey * 1.7 + lit * 0.9, 0, 0.99))
    shade[..., 3] = np.where(on, np.clip(150 + lit * 200, 0, 235), 0)
    Image.fromarray(shade.astype(np.uint8), "RGBA").save(out / "shadow.png")
    # Its blade is what cuts, so it is the one solid thing of it.
    shade[..., :3] = ramp(VIOLET, np.clip(0.62 + grey * 1.1 + lit * 0.4, 0, 0.99))
    shade[..., 3] = np.where(on, 255, 0)
    Image.fromarray(shade.astype(np.uint8), "RGBA").save(out / "shadow_blade.png")


def bar():
    """The mould of his health, 214 x 15, and the metal that fills it in each phase, 200 x 7, below it."""
    art = np.zeros((64, 256, 4), np.uint8)

    def put(x0, y0, pixels):
        h, w = pixels.shape[:2]
        art[y0:y0 + h, x0:x0 + w, :3] = pixels
        art[y0:y0 + h, x0:x0 + w, 3] = 255
    rng = np.random.default_rng(300)
    t = 0.4 + (noise(rng, 214, 15, 4) - 0.5) * 0.2 + (rng.random((15, 214)) - 0.5) * 0.08
    t[2] += 0.25
    t[12] -= 0.25
    mould = ramp(IRON, np.clip(t, 0, 0.99)).astype(np.uint8)
    mould[3:12, 6:208] = rgb(IRON[0])
    mould[4:11, 7:207] = rgb("1a0d0c")
    put(0, 0, mould)
    art[0:2, 8:206, 3] = 0
    art[13:15, 8:206, 3] = 0
    for x0, flip in ((0, 1), (206, -1)):
        # A rivet on each clasp, and its corners cut.
        for x, y, c in ((3, 6, 6), (4, 6, 5), (3, 7, 5), (4, 7, 3), (3, 8, 0), (4, 8, 0)):
            art[y, x0 + x, :3] = rgb(IRON[c])
    for x, y in ((0, 0), (1, 0), (0, 1), (213, 0), (212, 0), (213, 1), (0, 14), (1, 14), (0, 13), (213, 14), (212, 14), (213, 13)):
        art[y, x, 3] = 0
    for phase, lift in enumerate((0.0, 0.1, 0.2)):
        rng = np.random.default_rng(310 + phase)
        rows = np.array([0.72, 0.86, 0.74, 0.64, 0.56, 0.48, 0.38])[:, None] - 0.06 + lift * 0.8
        put(0, 16 + 8 * phase, ramp(FIRE, np.clip(rows + (noise(rng, 200, 7, 5) - 0.5) * 0.22, 0, 0.99)).astype(np.uint8))
    Image.fromarray(art, "RGBA").save(TEXTURES / "gui/vhal_bar.png")


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8", newline="\n")


def models():
    """The blocks of the hall have no item, so all they need is a state and a cube."""
    assets = TEXTURES.parent

    def cube(name, texture=None, **faces):
        if faces:
            write(assets / f"models/block/{name}.json", {"parent": "minecraft:block/cube_column", "textures": {
                k: f"doomforge:block/{v}" for k, v in faces.items()}})
        else:
            write(assets / f"models/block/{name}.json", {"parent": "minecraft:block/cube_all",
                                                         "textures": {"all": f"doomforge:block/{texture or name}"}})
        return {"model": f"doomforge:block/{name}"}

    def state(name, variants):
        write(assets / f"blockstates/{name}.json", {"variants": variants})
    plates = [cube(f"hall_plate_{i}") for i in range(3)]
    state("hall_plate", {"": [{**p, "y": y, "weight": w} for p, w in zip(plates, (5, 3, 2)) for y in (0, 90, 180, 270)]})
    state("hall_brick", {"": [cube(f"hall_brick_{i}") for i in range(2)]})
    for name in ("hall_tile", "hall_iron", "hall_trim", "hall_rib", "hall_embers"):
        state(name, {"": cube(name)})
    state("hall_anvil", {"": cube("hall_anvil", end="hall_anvil_top", side="hall_anvil_side")})
    state("hall_channel", {f"heat={i}": cube(f"hall_channel_{n}") for i, n in enumerate(("cold", "running", "warning", "burning"))})
    fires = {}
    for i, name in enumerate(("low", "high", "high", "roaring")):
        for x in range(4):
            for y in range(4):
                face = {"uv": [x * 4, 12 - y * 4, x * 4 + 4, 16 - y * 4], "texture": "#fire", "tintindex": 0}
                model = f"hall_fire_{name}_{x}{y}"
                write(assets / f"models/block/{model}.json", {
                    "parent": "minecraft:block/block",
                    "textures": {"fire": f"doomforge:block/hall_fire_{name}", "particle": f"doomforge:block/hall_fire_{name}"},
                    "elements": [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": {
                        side: {**face, "cullface": side} for side in ("north", "south", "east", "west", "up", "down")}}]})
                fires[f"heat={i},x={x},y={y}"] = {"model": f"doomforge:block/{model}"}
    state("hall_fire", fires)
    write(assets / "models/item/vhal_spawn_egg.json", {"parent": "minecraft:item/template_spawn_egg"})


if __name__ == "__main__":
    placed = body()
    ghosts()
    blocks()
    great_fire()
    bar()
    models()
    if len(sys.argv) > 1:
        # For looking at him without the game: the same table as plain text.
        i, rows = 0, []
        for name, parent, pivot, boxes in BODY:
            rows.append(f"part {name} {parent or '-'} {' '.join(map(str, pivot))}")
            for corner, size, _ in boxes:
                rows.append("box " + " ".join(map(str, (*corner, *size, *placed[i]))))
                i += 1
        Path(sys.argv[1]).write_text("\n".join(rows))
