"""Paints the creatures of the fog, what they shoot and what they leave (first version design, section 10).

The bodies are written in Java (bestiary/client/*Model.java). This program reads their boxes from there, so that each
one is painted with what its comment says it is made of and the two never disagree.

Needs Python 3, NumPy and Pillow; run `python tools/art/bestiary.py`. After adding a box or changing its size, run it
with `--pack` first: it finds a place in the texture for every box and writes it in the Java files.
"""

import math
import re
import sys
from pathlib import Path

import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
JAVA = ROOT / "src/main/java/dev/doomforge/bestiary/client"
TEX = ROOT / "src/main/resources/assets/doomforge/textures"

BODIES = {
    "cinderling": "CinderlingModel",
    "stalker": "StalkerModel",
    "slag_sentinel": "SlagSentinelModel",
    "lantern_wraith": "LanternWraithModel",
}

COAL = ["#0e0c11", "#17141b", "#231f29", "#322d39", "#464050", "#5d566a"]
CHAR = ["#1a161d", "#332c36", "#544b55", "#7c7178", "#a59a9b", "#c9bfb8"]
ASH = ["#3a353b", "#5d565c", "#807879", "#a19994", "#bfb8b1", "#d9d4cc"]
EMBER = ["#4a1410", "#8c2814", "#d4501c", "#ff8a2e", "#ffc35c", "#fff1b8"]
IRON = ["#121117", "#1f1e26", "#2e2d38", "#42424f", "#5c5d6b", "#83869a"]
SLAG = ["#15110f", "#241d1c", "#352c2c", "#4a3f41", "#62565b", "#7d727a"]
HIDE = ["#17131f", "#221d2d", "#30293d", "#40374f", "#544a66", "#6e6383"]
CLOTH = ["#1d1828", "#2b243a", "#3b3150", "#4f4369", "#675a84", "#8577a4"]
BONE = ["#37303c", "#5a515f", "#837988", "#aaa1ab", "#cbc4c8", "#e9e4e2"]
HAFT = ["#1c1512", "#33261e", "#4b392c", "#655040", "#7f6a57", "#998470"]
LIGHT = ["#b4702a", "#e39a3c", "#ffc865", "#ffe6a3", "#fff7dc", "#ffffff"]
PALE = ["#7d86a8", "#b9c4e6", "#e6eeff", "#ffffff"]
VIOLET = ["#241238", "#48247a", "#7a49b8", "#a778e8", "#d3b4ff", "#f4e6ff"]
GREEN = ["#0c4a2c", "#1f8a50", "#5cf08a"]


def rgb(code):
    return tuple(int(code[i:i + 2], 16) for i in (1, 3, 5))


# ---------------------------------------------------------------- reading the bodies

NUMBER = r"(-?[\d.]+)F?"
PART = re.compile(r"part\((\w+), \"(\w+)\", " + ", ".join([NUMBER] * 6) + ",")
BOX = re.compile(r"box\(" + ", ".join([NUMBER] * 8) + r"\)[,)]*;?\s*// (\w+)")
SHEET = re.compile(r"LayerDefinition\.create\(mesh, (\d+), (\d+)\)")
FACES = ("top", "bottom", "west", "north", "east", "south")


class Box:
    def __init__(self, part, numbers, material, line):
        self.part = part
        self.u, self.v = int(numbers[0]), int(numbers[1])
        self.at = np.array(numbers[2:5])
        self.w, self.h, self.d = (int(n) for n in numbers[5:8])
        if [self.w, self.h, self.d] != list(numbers[5:8]):
            raise SystemExit(f"{part}: sizes must be whole, so that a pixel is a pixel")
        self.material = material
        self.line = line

    def area(self):
        return 2 * (self.w + self.d), self.h + self.d

    def face(self, name):
        """Left, top, width and height of a face in the texture."""
        u, v, w, h, d = self.u, self.v, self.w, self.h, self.d
        return {
            "top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "west": (u, v + d, d, h),
            "north": (u + d, v + d, w, h), "east": (u + d + w, v + d, d, h), "south": (u + 2 * d + w, v + d, w, h),
        }[name]

    def points(self, name):
        """Where the middle of each pixel of a face is, in the space of its part. Shape: rows, columns, 3."""
        _, _, across, down = self.face(name)
        x, y, z = self.at
        r, c = np.mgrid[0:down, 0:across] + 0.5
        w, h, d = self.w, self.h, self.d
        full = np.ones_like(r)
        spots = {
            "top": (x + c, y * full, z + d - r), "bottom": (x + c, (y + h) * full, z + d - r),
            "west": (x * full, y + r, z + d - c), "north": (x + c, y + r, z * full),
            "east": ((x + w) * full, y + r, z + c), "south": (x + w - c, y + r, (z + d) * full),
        }[name]
        return np.stack(spots, axis=-1)


def read(java):
    """Its boxes, and the size of its texture."""
    text = (JAVA / f"{java}.java").read_text(encoding="utf-8")
    boxes, part = [], None
    for number, line in enumerate(text.split("\n")):
        found = PART.search(line)
        if found:
            part = found.group(2)
        found = BOX.search(line)
        if found:
            boxes.append(Box(part, [float(n) for n in found.groups()[:8]], found.group(9), number))
    size = SHEET.search(text)
    return boxes, (int(size.group(1)), int(size.group(2)))


def pack(java):
    boxes, (width, height) = read(java)
    taken = np.zeros((height, width), bool)
    for box in sorted(boxes, key=lambda b: (-b.area()[1], -b.area()[0])):
        w, h = box.area()
        spot = next(((x, y) for y in range(height - h + 1) for x in range(width - w + 1)
                     if not taken[y:y + h, x:x + w].any()), None)
        if spot is None:
            raise SystemExit(f"{java}: its texture is too small")
        box.u, box.v = spot
        taken[box.v:box.v + h, box.u:box.u + w] = True
    path = JAVA / f"{java}.java"
    lines = path.read_text(encoding="utf-8").split("\n")
    for box in boxes:
        lines[box.line] = re.sub(r"box\(\d+, \d+,", f"box({box.u}, {box.v},", lines[box.line], count=1)
    path.write_text("\n".join(lines), encoding="utf-8", newline="\n")
    print(java, f"{taken.mean():.0%} of its texture")


# ---------------------------------------------------------------- noise in space, so that it goes on around corners

def dice(cells, seed):
    """A number from 0 to 1 for each cell of space."""
    n = cells[..., 0].astype(np.int64) * 374761393 + cells[..., 1].astype(np.int64) * 668265263 \
        + cells[..., 2].astype(np.int64) * 2147483647 + seed * 1274126177
    n = (n ^ (n >> 13)) * 1274126177 & 0xffffffff
    n = (n ^ (n >> 16)) * 2654435761 & 0xffffffff
    return (n ^ (n >> 15)) % 65536 / 65535


def clouds(p, size, seed):
    """Smooth, blotches about as big as {size}."""
    q = p / size
    low = np.floor(q)
    f = q - low
    f = f * f * (3 - 2 * f)
    total = 0
    for i in range(8):
        corner = np.array([i & 1, i >> 1 & 1, i >> 2 & 1])
        share = np.prod(np.where(corner, f, 1 - f), axis=-1)
        total = total + share * dice(low + corner, seed)
    return total


def seams(p, size, seed):
    """0 on the cracks between lumps about as big as {size}, growing inwards."""
    q = p / size
    low = np.floor(q)
    distances = []
    for i in range(27):
        cell = low + np.array([i % 3 - 1, i // 3 % 3 - 1, i // 9 - 1])
        point = cell + np.stack([dice(cell, seed + k) for k in range(3)], axis=-1)
        distances.append(np.linalg.norm(q - point, axis=-1))
    distances = np.sort(np.stack(distances), axis=0)
    return distances[1] - distances[0]


def rim(shape):
    """How many pixels away from the edge of the face."""
    down, across = shape
    r, c = np.mgrid[0:down, 0:across]
    return np.minimum(np.minimum(r, down - 1 - r), np.minimum(c, across - 1 - c))


# ---------------------------------------------------------------- materials

class Sheet:
    def __init__(self, width, height):
        self.base = np.zeros((height, width, 4), np.uint8)
        self.glow = np.zeros((height, width, 4), np.uint8)

    def put(self, box, face, tone, palette, mask=None):
        u, v, w, h = box.face(face)
        steps = np.clip((tone * len(palette)).astype(int), 0, len(palette) - 1)
        colours = np.array([(*rgb(c), 255) for c in palette], np.uint8)[steps]
        where = np.ones((h, w), bool) if mask is None else mask
        self.base[v:v + h, u:u + w][where] = colours[where]

    def light(self, box, face, tone, palette, mask):
        """The same, and it shines."""
        self.put(box, face, tone, palette, mask)
        u, v, w, h = box.face(face)
        self.glow[v:v + h, u:u + w][mask] = self.base[v:v + h, u:u + w][mask]

    def rows(self, box, face, rows, colours, shines=""):
        """Drawn by hand: one letter per pixel, a space leaves what there is."""
        u, v, w, h = box.face(face)
        for r, row in enumerate(rows):
            for c, letter in enumerate(row):
                if letter != " " and r < h and c < w:
                    self.base[v + r, u + c] = (*rgb(colours[letter]), 255)
                    self.glow[v + r, u + c] = (*rgb(colours[letter]), 255) if letter in shines else 0

    def cut(self, box, face, holes):
        u, v, w, h = box.face(face)
        self.base[v:v + h, u:u + w][holes] = 0
        self.glow[v:v + h, u:u + w][holes] = 0


SIDE = {"top": 0.16, "bottom": -0.2, "north": 0.02, "south": 0.0, "west": -0.04, "east": -0.04}


def tone(box, face, p, size, seed, contrast=0.5):
    """Rough matter lit from above."""
    down = (p[..., 1] - box.at[1]) / max(1, box.h)
    rough = clouds(p, size, seed) * 0.65 + clouds(p, 1.1, seed + 9) * 0.35
    return 0.5 + SIDE[face] - 0.16 * down + (rough - 0.5) * contrast


def faces(box):
    for face in FACES:
        _, _, w, h = box.face(face)
        if w > 0 and h > 0:
            yield face, box.points(face)


def shift(box):
    """So that two boxes of the same shape are not the same."""
    return sum(ord(c) * (i + 3) for i, c in enumerate(box.part)) % 97


def lumps(sheet, box, palette, size, seed, crack, heat):
    """Something burnt that keeps fire inside: {heat} says how much of its cracks is alight."""
    seed += shift(box)
    for face, p in faces(box):
        t = tone(box, face, p, size, seed)
        seam = seams(p, size, seed)
        inner = seam - crack
        t = t + 0.10 * (inner < 0.16)  # the lip of each lump catches the light
        sheet.put(box, face, np.clip(t, 0, 0.99), palette)
        alive = clouds(p, size * 2.2, seed + 31) + 0.12 * (p[..., 1] - box.at[1]) / max(1, box.h)
        sheet.put(box, face, np.zeros_like(t), palette, seam < crack)
        fire = (seam < crack) & (alive > 1 - heat)
        sheet.light(box, face, np.clip(0.25 + (alive - 1 + heat) * 1.3 + (crack - seam) * 1.2, 0.2, 0.8), EMBER, fire)


def ash(sheet, box):
    """Burnt out on the outside: pale, flaking, black in its cracks and towards the ground. Nothing here is alight, so
    that it is not taken for a piece of the sentinel it hunts with."""
    seed = 3 + shift(box)
    for face, p in faces(box):
        seam = seams(p, 3.6, seed)
        down = (p[..., 1] - box.at[1]) / max(1, box.h)
        t = tone(box, face, p, 3.6, seed, 0.6) + 0.2 - 0.3 * down * (box.h > 2) + 0.08 * (seam - 0.10 < 0.16)
        sheet.put(box, face, np.clip(t, 0, 0.99), ASH)
        sheet.put(box, face, np.clip(t - 0.42, 0, 0.99), ASH, seam < 0.09)


def ribs(sheet, box):
    """Bars with something behind them."""
    hot = box.w > 5
    for face, p in faces(box):
        along = p[..., 2] if hot else p[..., 1]
        gap = np.floor(along - (box.at[2] if hot else box.at[1])).astype(int) % 2 == 1
        t = tone(box, face, p, 3, 5)
        if hot:
            sheet.put(box, face, np.clip(t, 0, 0.99), COAL)
            sheet.light(box, face, np.clip(0.3 + 0.5 * clouds(p, 2.5, 8), 0, 0.75), EMBER, gap)
        else:
            sheet.put(box, face, np.clip(t + 0.12, 0, 0.99), BONE[:5])
            sheet.put(box, face, np.zeros_like(t), HIDE, gap)


def skull(sheet, box):
    for face, p in faces(box):
        sheet.put(box, face, np.clip(tone(box, face, p, 2.6, 12, 0.55) + 0.1, 0, 0.99), ASH)
        sheet.put(box, face, np.zeros(p.shape[:2]), ASH, seams(p, 3.4, 15) < 0.06)
    if box.part == "head" and box.w == 6:
        c = {"k": COAL[0], "o": EMBER[3], "y": EMBER[5], "d": CHAR[1]}
        sheet.rows(box, "north", ["dd  dd", "yo  oy", "kyooyk", " k  k "], c, "oy")
        sheet.rows(box, "west", ["", "     o", "     k"], c, "o")
        sheet.rows(box, "east", ["", "o     ", "k     "], c, "o")


def snout(sheet, box):
    if box.w == 4:
        skull(sheet, box)
        sheet.rows(box, "north", ["    ", "k  k"], {"k": COAL[0]})
    else:
        for face, p in faces(box):
            sheet.put(box, face, np.clip(tone(box, face, p, 2, 41) + 0.05, 0, 0.99), HIDE)
        sheet.rows(box, "north", ["   ", "k k"], {"k": HIDE[0]})


def maw(sheet, box):
    for face, p in faces(box):
        sheet.light(box, face, 0.45 + 0.4 * clouds(p, 2, 4), EMBER, np.ones(p.shape[:2], bool))


def jaw(sheet, box):
    skull(sheet, box)
    c = {"t": CHAR[5], "k": COAL[0], "o": EMBER[2], "y": EMBER[3]}
    sheet.rows(box, "north", ["tktkt"], c)
    sheet.rows(box, "west", ["ktktktt"], c)
    sheet.rows(box, "east", ["ttktktk"], c)
    sheet.rows(box, "top", ["ooooo", "ooyoo", "oyyyo", "oyyyo", "ooyoo", "ooooo", "t t t"], c, "oy")


def shard(sheet, box):
    """Black glass, dark against the ash it comes out of."""
    for face, p in faces(box):
        long = box.d if box.d > box.h else box.h
        root = (box.at[1] + box.h - p[..., 1]) / long if box.h >= box.d else (p[..., 2] - box.at[2]) / long
        t = tone(box, face, p, 2.2, 7 + shift(box), 0.5) + 0.22 * root
        sheet.put(box, face, np.clip(t, 0, 0.99), COAL)


def soot(sheet, box):
    """The hands and feet it runs on: coal still."""
    for face, p in faces(box):
        sheet.put(box, face, np.clip(tone(box, face, p, 2, 22), 0, 0.99), COAL)


def ember(sheet, box):
    for face, p in faces(box):
        lit = clouds(p, 1.8, 21 + shift(box))
        sheet.put(box, face, np.clip(tone(box, face, p, 2, 22), 0, 0.99), COAL)
        sheet.light(box, face, np.clip(lit * 0.95, 0.1, 0.85), EMBER, lit > 0.36)


def claw(sheet, box):
    for face, p in faces(box):
        sheet.put(box, face, np.clip(tone(box, face, p, 2.4, 18, 0.5) - 0.06, 0, 0.99), COAL)
    if box.w == 4:
        c = {"t": CHAR[5], "g": CHAR[3], "k": COAL[0]}
        sheet.rows(box, "north", ["gkgg", "tktt"], c)
        # The sole, from the heel to the toes: it shows when it jumps with its paws open.
        c = {"c": COAL[2], "p": CHAR[1], "P": CHAR[2], "o": EMBER[2], "T": CHAR[3], "k": COAL[0]}
        sheet.rows(box, "bottom", ["cPPc", "pPpP", "cooc", "TkTT"], c, "o")


def hide(sheet, box):
    """Dry skin over sinew: streaks that run along the limb."""
    seed = 30 + shift(box)
    for face, p in faces(box):
        q = p * np.array([1.0, 0.32, 1.0])
        t = tone(box, face, p, 3, seed, 0.25) + (clouds(q, 1.2, seed) - 0.5) * 0.6
        sheet.put(box, face, np.clip(t, 0, 0.99), HIDE)


def face(sheet, box):
    for f, p in faces(box):
        sheet.put(box, f, np.clip(tone(box, f, p, 2.4, 44, 0.45) + 0.02, 0, 0.99), HIDE)
    c = {"k": "#08060c", "e": PALE[2], "w": PALE[3], "d": PALE[0]}
    sheet.rows(box, "north", ["kkkkk", "ekkke", "wekew", "kkkkk", " k k "], c, "edw")
    sheet.rows(box, "west", ["", "     k", "     d"], c, "d")
    sheet.rows(box, "east", ["", "k     ", "d     "], c, "d")


def cloth(sheet, box):
    seed = 50 + shift(box)
    for f, p in faces(box):
        q = p * np.array([1.0, 0.18, 1.0])
        fold = clouds(q, 1.4, seed)
        t = 0.44 + SIDE[f] + (fold - 0.5) * 0.85 + (clouds(p, 4, seed + 2) - 0.5) * 0.25
        sheet.put(box, f, np.clip(t, 0, 0.99), CLOTH)
        if f not in ("top", "bottom") and box.h >= 5:
            hem = p[..., 1] > box.at[1] + box.h - 1
            sheet.put(box, f, np.clip(t - 0.22, 0, 0.99), CLOTH, hem)
    if box.part == "cowl":  # The mouth of the hood is dark.
        sheet.put(box, "north", np.zeros((box.h, box.w)), CLOTH, rim((box.h, box.w)) > 0)


def rags(sheet, box):
    """A torn piece of cloth, as thin as paper: each strip ends where it wants."""
    seed = 60 + shift(box)
    rng = np.random.default_rng(seed)
    ends = np.empty(box.w)
    c = 0
    while c < box.w:
        wide = int(rng.integers(1, 4))
        ends[c:c + wide] = box.h * (0.52 + 0.5 * rng.random())
        c += wide
    ends += rng.random(box.w) * 1.6 - 0.8
    for f in ("north", "south"):
        p = box.points(f)
        q = p * np.array([1.0, 0.15, 1.0])
        down = (p[..., 1] - box.at[1]) / box.h
        t = 0.52 + (clouds(q, 1.3, seed) - 0.5) * 0.9 - 0.42 * down
        sheet.put(box, f, np.clip(t, 0, 0.99), CLOTH)
        length = ends if f == "north" else ends[::-1]
        row = np.arange(box.h)[:, None]
        slit = (dice(np.floor(p * np.array([1, 0, 0])), seed + 5) > 0.72) & (down > 0.45)
        sheet.cut(box, f, (row >= length[None, :]) | slit)


def bone(sheet, box):
    seed = 70 + shift(box)
    for f, p in faces(box):
        q = p * np.array([1.0, 0.4, 1.0])
        end = (p[..., 1] - box.at[1]) / max(1, box.h)
        t = tone(box, f, p, 3, seed, 0.2) + (clouds(q, 1.2, seed) - 0.5) * 0.4
        if "thorn" in box.part:
            t = t + 0.25 - 0.55 * end
        elif "foot" in box.part:
            t = t - 0.12
        else:
            t = t - 0.3 + 0.35 * end
        sheet.put(box, f, np.clip(t, 0, 0.99), BONE)


def blade(sheet, box):
    for f, p in faces(box):
        end = (p[..., 1] - box.at[1]) / max(1, box.h)
        sheet.put(box, f, np.clip(0.4 + 0.55 * end + SIDE[f], 0, 0.99), BONE)


def iron(sheet, box, palette=None, rivets=True):
    """Beaten plate: worn bright on its edges, dark in its middle, with dents and rust."""
    seed = 80 + shift(box)
    for f, p in faces(box):
        _, _, w, h = box.face(f)
        edge = rim((h, w))
        t = tone(box, f, p, 3.4, seed, 0.42) - 0.05
        if min(w, h) > 3:
            t = t + 0.2 * (edge == 0) - 0.13 * (edge == 1)
        sheet.put(box, f, np.clip(t, 0, 0.99), palette or IRON)
        rust = (clouds(p, 2.6, seed + 3) > 0.7) & (edge > 0)
        sheet.put(box, f, np.clip(t - 0.05, 0, 0.8), HAFT, rust)
        if rivets and min(w, h) >= 6 and f != "bottom":
            for r, c in ((2, 2), (2, w - 3), (h - 3, 2), (h - 3, w - 3)):
                one = np.zeros((h, w), bool)
                one[r, c] = True
                sheet.put(box, f, np.full((h, w), 0.95), IRON, one)
                one = np.roll(one, 1, axis=0)
                sheet.put(box, f, np.full((h, w), 0.05), IRON, one)


def helm(sheet, box):
    iron(sheet, box, rivets=False)
    c = {"k": IRON[0], "o": EMBER[3], "y": EMBER[4], "l": IRON[5]}
    sheet.rows(box, "north", ["", "lllllll", "kkkkkkk", "oyykyyo", "kkkkkkk", " k k k ", " k k k "], c, "oy")
    sheet.rows(box, "west", ["", "     ll", "     kk", "     ko", "     kk"], c, "o")
    sheet.rows(box, "east", ["", "ll     ", "kk     ", "ok     ", "kk     "], c, "o")


def slag(sheet, box):
    lumps(sheet, box, SLAG, 4.2, 90, 0.08, 0.46)


def pipe(sheet, box):
    iron(sheet, box, rivets=False)
    for f, p in faces(box):
        if f in ("top", "bottom"):
            continue
        ring = np.floor(p[..., 1] - box.at[1]).astype(int) % 5 == 1
        sheet.put(box, f, np.clip(tone(box, f, p, 3, 6) + 0.3, 0, 0.99), IRON, ring)
    _, _, w, h = box.face("top")
    if box.h > 3:
        sheet.light(box, "top", np.full((h, w), 0.4), EMBER, rim((h, w)) > 0)


def grate(sheet, box):
    """The mouth of the furnace it carries on its back: bars over live coals."""
    iron(sheet, box, rivets=False)
    p = box.points("south")
    _, _, w, h = box.face("south")
    inside = rim((h, w)) > 0
    bars = np.arange(w)[None, :] % 2 == 1
    fire = inside & ~bars
    heat = 0.38 + 0.42 * clouds(p, 2.4, 17) + 0.25 * np.arange(h)[:, None] / h
    sheet.put(box, "south", np.zeros((h, w)), IRON, inside & bars)
    sheet.light(box, "south", np.clip(heat, 0, 0.95), EMBER, fire)
    for f in ("west", "east"):
        _, _, w, h = box.face(f)
        vent = (rim((h, w)) > 0) & (np.arange(h)[:, None] % 3 == 1)
        sheet.light(box, f, np.full((h, w), 0.5), EMBER, vent)


def shield(sheet, box):
    """A slab poured in one go and bound with two bands of iron."""
    lumps(sheet, box, SLAG, 5.5, 95, 0.075, 0.6)
    for f, p in faces(box):
        _, _, w, h = box.face(f)
        if f in ("top", "bottom"):
            continue
        row = np.floor(p[..., 1] - box.at[1]).astype(int)
        for top in (4, 18):
            for r, t in ((0, 0.8), (1, 0.45), (2, 0.15)):
                band = row == top + r
                sheet.put(box, f, t + (clouds(p, 2, 5) - 0.5) * 0.3, IRON, band)
                sheet.glow[box.face(f)[1]:box.face(f)[1] + h, box.face(f)[0]:box.face(f)[0] + w][band] = 0
            stud = (row == top + 1) & (np.arange(w)[None, :] % 4 == 1)
            sheet.put(box, f, np.full((h, w), 0.95), IRON, stud)


def haft(sheet, box):
    for f, p in faces(box):
        q = p * np.array([1.0, 0.3, 1.0])
        t = 0.42 + SIDE[f] + (clouds(q, 1.2, 33) - 0.5) * 0.7
        sheet.put(box, f, np.clip(t, 0, 0.99), HAFT)
        if box.h > 10:
            grip = np.floor(p[..., 1]).astype(int) % 6 == 0
            sheet.put(box, f, np.full(t.shape, 0.55), IRON, grip)


def anvil(sheet, box):
    iron(sheet, box)
    for f, p in faces(box):
        band = np.abs(p[..., 2] - box.at[2] - box.d / 2) < 1.5
        if f not in ("north", "south"):
            sheet.put(box, f, np.clip(tone(box, f, p, 3, 8) - 0.2, 0, 0.99), IRON, band)
        sheet.light(box, f, np.full(band.shape, 0.4), EMBER, (seams(p, 5, 77) < 0.05) & (p[..., 2] < box.at[2] + 5))


def hot(sheet, box):
    for f, p in faces(box):
        t = 0.38 + 0.45 * clouds(p, 2.2, 14) - 0.1 * (rim(p.shape[:2]) == 0)
        sheet.light(box, f, np.clip(t, 0.15, 0.8), EMBER, np.ones(p.shape[:2], bool))


def mask(sheet, box):
    """A face of old bone, cracked, with a point of light at the bottom of each eye."""
    for f, p in faces(box):
        back = f == "south" or f in ("top", "bottom")
        sheet.put(box, f, np.clip(tone(box, f, p, 3, 48, 0.3) + (-0.35 if back else 0.12), 0, 0.99), CLOTH if back else BONE)
    c = {"k": "#0c0912", "g": LIGHT[2], "d": BONE[1], "m": BONE[2]}
    sheet.rows(box, "north", ["     ", "m   m", "kk kk", "kg gk", " d d ", " dkd "], c, "g")
    sheet.rows(box, "west", ["", "", "    k", "    k"], c)
    sheet.rows(box, "east", ["", "", "k    ", "k    "], c)


def hat(sheet, box):
    iron(sheet, box, rivets=False)
    for f, p in faces(box):
        _, _, w, h = box.face(f)
        if f == "top" and w >= 9:  # Hammered in rings, with a violet tarnish.
            far = np.hypot(p[..., 0], p[..., 2])
            ring = np.floor(far).astype(int) % 3 == 0
            sheet.put(box, f, np.clip(tone(box, f, p, 3, 58) - 0.18, 0, 0.99), IRON, ring)
        tarnish = clouds(p, 3.2, 59) > 0.66
        sheet.put(box, f, np.clip(tone(box, f, p, 3, 58) - 0.1, 0, 0.99), CLOTH, tarnish)


def light(sheet, box):
    """Panes with a flame behind, between four bars."""
    for f, p in faces(box):
        _, _, w, h = box.face(f)
        up = (p[..., 1] - box.at[1]) / box.h
        t = 0.35 + 0.5 * up + 0.15 * clouds(p, 1.5, 2)
        sheet.light(box, f, np.clip(t, 0, 0.99), LIGHT, np.ones((h, w), bool))
        if f in ("top", "bottom"):
            continue
        bar = np.zeros((h, w), bool)
        bar[:, 0] = bar[:, -1] = True
        sheet.put(box, f, np.full((h, w), 0.4), IRON, bar)
        u, v, _, _ = box.face(f)
        sheet.glow[v:v + h, u:u + w][bar] = 0


def fingers(sheet, box):
    for f in ("north", "south"):
        p = box.points(f)
        sheet.put(box, f, np.clip(0.75 - 0.1 * (p[..., 1] - box.at[1]), 0, 0.99), BONE)
        sheet.cut(box, f, np.broadcast_to(np.arange(box.w)[None, :] % 2 == 1, p.shape[:2]))


def paint(name, java):
    boxes, (width, height) = read(java)
    owner = np.full((height, width), -1)
    sheet = Sheet(width, height)
    for i, box in enumerate(boxes):
        w, h = box.area()
        place = owner[box.v:box.v + h, box.u:box.u + w]
        if place.shape != (h, w) or (place != -1).any():
            raise SystemExit(f"{java}: {box.part} has no place of its own in the texture; run with --pack")
        place[:] = i
        globals()[box.material](sheet, box)
    save(sheet.base, f"entity/{name}.png")
    save(sheet.glow, f"entity/{name}_glow.png")


# ---------------------------------------------------------------- what they shoot, tie and leave

def save(image, path):
    path = TEX / path
    path.parent.mkdir(parents=True, exist_ok=True)
    Image.fromarray(image.astype(np.uint8), "RGBA").save(path)


def alight():
    """The cinderling all alight, as it is just before it bursts."""
    base = np.array(Image.open(TEX / "entity/cinderling.png")).astype(float)
    glow = np.array(Image.open(TEX / "entity/cinderling_glow.png"))
    grey = base[..., :3].mean(axis=-1) / 255
    steps = np.clip((0.42 + grey * 0.62) * len(EMBER), 0, len(EMBER) - 1).astype(int)
    steps[glow[..., 3] > 0] = len(EMBER) - 1
    image = np.zeros_like(glow)
    image[..., :3] = np.array([rgb(c) for c in EMBER])[steps]
    image[..., 3] = base[..., 3]
    save(image, "entity/cinderling_hot.png")


def grid(size):
    y, x = np.mgrid[0:size, 0:size]
    return x + 0.5 - size / 2, y + 0.5 - size / 2


def orb(path, inner, outer):
    """A ball of light in a broken ring of its opposite colour."""
    size = 32
    x, y = grid(size)
    r, a = np.hypot(x, y), np.arctan2(y, x)
    image = np.zeros((size, size, 4), np.uint8)
    ring = (np.abs(r - 12.5) < 1.6) & (np.cos(a * 3) > -0.55)
    image[ring] = (*rgb(outer[2]), 235)
    image[(np.abs(r - 12.5) < 0.8) & ring] = (*rgb(outer[4]), 255)
    for edge, colour in ((9, outer[1]), (8, inner[0]), (6.6, inner[1]), (5, inner[2]), (3.2, inner[3])):
        image[r < edge] = (*rgb(colour), 255)
    image[np.hypot(x + 2, y + 2) < 1.5] = (*rgb(inner[4]), 255)
    save(image, path)


def thread():
    """One stretch of the thread of light; it repeats along itself. A brighter knot runs through it."""
    w, h = 32, 8
    image = np.zeros((h, w, 4), np.uint8)
    for c in range(w):
        knot = max(0, 1 - abs(c - 16) / 5)
        half = 1 + 2.4 * knot
        for r in range(h):
            off = abs(r + 0.5 - h / 2)
            if off < half:
                deep = 1 - off / half
                shade = LIGHT[min(4, int(1 + deep * 2.2 + knot * 1.6))]
                image[r, c] = (*rgb(shade), 255)
            elif off < half + 1:
                image[r, c] = (*rgb(LIGHT[0]), 170)
    save(image, "entity/wraith_thread.png")


def seal():
    """What floats over whoever the thread protects: a small lantern in a ring."""
    size = 32
    x, y = grid(size)
    r, a = np.hypot(x, y), np.arctan2(y, x)
    image = np.zeros((size, size, 4), np.uint8)
    image[np.abs(r - 13.5) < 1.5] = (*rgb(LIGHT[1]), 255)
    image[np.abs(r - 13.5) < 0.6] = (*rgb(LIGHT[3]), 255)
    notch = (np.abs(r - 13.5) < 2.2) & (np.cos(a * 4) > 0.965)
    image[notch] = (*rgb(LIGHT[4]), 255)
    lamp = [
        "....kk....",
        "...k..k...",
        "...k..k...",
        "..kkkkkk..",
        ".kggggggk.",
        ".kgwwwwgk.",
        ".kgwwwwgk.",
        ".kgwwwwgk.",
        ".kggwwggk.",
        ".kggggggk.",
        "..kkkkkk..",
    ]
    colours = {"k": LIGHT[0], "g": LIGHT[2], "w": LIGHT[4]}
    for j, row in enumerate(lamp):
        for i, c in enumerate(row):
            if c != ".":
                image[10 + j, 11 + i] = (*rgb(colours[c]), 255)
    save(image, "entity/wraith_seal.png")


def drawn(rows, colours, path):
    image = np.zeros((16, 16, 4), np.uint8)
    for r, row in enumerate(rows):
        for c, letter in enumerate(row):
            if letter != ".":
                image[r, c] = (*rgb(colours[letter]), 255)
    save(image, path)


def items():
    drawn([
        "................",
        "................",
        "................",
        "................",
        "..........a.....",
        "......a.........",
        ".......bb..a....",
        "......bdcb......",
        ".....bdedcb.....",
        "....bcddcdcb....",
        "...bdcdoccdcb...",
        "..bcddccdcccab..",
        ".bcdccdccodccab.",
        ".bccocccdcccaab.",
        "..bbaaaabaaabb..",
        "....bbbbbbbb....",
    ], {"a": "#4f475e", "b": "#1d1a24", "c": "#6a617c", "d": "#8b819c", "e": "#b3a9c0", "o": "#d4501c"}, "item/ash.png")
    drawn([
        "................",
        "................",
        "..........kk....",
        ".........kvk....",
        "........kvlk....",
        ".......kvlgk....",
        "......kvplk.....",
        ".....kdpglk.....",
        ".....kdgpk......",
        "....kddpvk......",
        "....kdpvk..kk...",
        "...kdgvk..kvk...",
        "...kdvk..kdgk...",
        "...kkk...kdk....",
        ".........kk.....",
        "................",
    ], {"k": "#1e0f33", "d": "#43217a", "p": "#6a3fb0", "v": "#9a68dc", "l": "#cba6ff", "g": "#3fe07a"},
        "item/vesperite_shard.png")


if __name__ == "__main__":
    if "--pack" in sys.argv:
        for name in BODIES.values():
            pack(name)
    for name, java in BODIES.items():
        paint(name, java)
    alight()
    orb("entity/wraith_orb.png", LIGHT, VIOLET)
    orb("entity/wraith_orb_returned.png", ["#1f8a50", "#38c874", "#7dfba6", "#d8ffe4", "#ffffff"],
        ["#04301a", "#0c4a2c", "#1f8a50", "#38c874", "#b6ffd0"])
    thread()
    seal()
    items()
