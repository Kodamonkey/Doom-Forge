"""Paints the skins of the rivals (fights design, 10.3 and 10.4) and the item of their sword. Original pixel art.

The shapes are read out of KnightShape.java and ArcanistShape.java, so a box moved there is painted right here.

Needs Python 3, NumPy and Pillow. `python tools/art/rival.py` writes the textures; with `pack` it first gives every box
its place in the texture and writes the numbers back into the shapes; with `look <folder>` it also draws the poses of
RivalPoses.java from several sides, without the game.
"""

import math
import re
import sys
from pathlib import Path

import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
JAVA = ROOT / "src/main/java/dev/doomforge/rival/client"
OUT = ROOT / "src/main/resources/assets/doomforge/textures"
SIZE = 128

IRON = ["#0e0d12", "#17161c", "#212028", "#2d2c36", "#3c3b47", "#525162", "#74738a", "#a3a2b8"]
MAIL = ["#0b0a0e", "#131217", "#1c1b22", "#28262f", "#37353f"]
CLOTH = ["#120c1b", "#1d132c", "#2a1c40", "#3a2858", "#4f3778", "#6a4c9c"]
ROBE = ["#0c0a10", "#141019", "#1d1825", "#282133", "#362c45", "#4a3d5e"]
LEATHER = ["#140e0e", "#231817", "#352422", "#4a3430", "#654943"]
BONE = ["#2a2c2c", "#434846", "#626a65", "#858f86"]
GREEN = ["#0e4a30", "#1f7f55", "#3ddc84", "#b4ffd6"]
EMBER = ["#5c1d0c", "#a83a12", "#e0561b", "#ffb45c"]
GROUND = "#5d6b52"

NUMBER = r"(-?[\d.]+)F?"
JOINT = re.compile(r'\.joint\("(\w+)", (?:"(\w+)"|Sculpt\.ROOT), ' + ", ".join([NUMBER] * 3) + "(?:, " + ", ".join([NUMBER] * 3) + r")?\)")
BOX = re.compile(r'\.box\("(\w+)", (\d+), (\d+), ' + ", ".join([NUMBER] * 7) + r"\)")


def rgb(text):
    return tuple(int(text[i:i + 2], 16) for i in (1, 3, 5))


class Box:
    def __init__(self, m):
        self.name, self.u, self.v = m[1], int(m[2]), int(m[3])
        self.x, self.y, self.z = (float(m[i]) for i in (4, 5, 6))
        self.w, self.h, self.d = (int(float(m[i])) for i in (7, 8, 9))
        self.grow = float(m[10])

    @property
    def key(self):
        return self.name, self.w, self.h, self.d

    @property
    def wide(self):
        return 2 * (self.w + self.d)

    @property
    def high(self):
        return self.h + self.d

    def faces(self):
        """name: (u, v, wide, high) of each side in the texture."""
        u, v, w, h, d = self.u, self.v, self.w, self.h, self.d
        return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h),
                "front": (u + d, v + d, w, h), "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}


def read(shape):
    joints = []
    for line in (JAVA / f"{shape}Shape.java").read_text(encoding="utf8").splitlines():
        if m := JOINT.search(line):
            joints.append((m[1], m[2], [float(m[i]) for i in (3, 4, 5)], [float(m[i] or 0) for i in (6, 7, 8)], []))
        elif m := BOX.search(line):
            joints[-1][4].append(Box(m))
    return joints


def pack(shape):
    """Highest first, in rows."""
    places, x, y, row = {}, 0, 0, 0
    kinds = {b.key: b for j in read(shape) for b in j[4]}
    for key, b in sorted(kinds.items(), key=lambda i: (-i[1].high, -i[1].wide, i[0])):
        if x + b.wide > SIZE:
            x, y, row = 0, y + row, 0
        places[key] = x, y
        x, row = x + b.wide, max(row, b.high)
    assert y + row <= SIZE, f"{shape} needs {y + row} rows"
    path = JAVA / f"{shape}Shape.java"

    def place(m):
        u, v = places[Box(m).key]
        return m[0].replace(f'"{m[1]}", {m[2]}, {m[3]}, ', f'"{m[1]}", {u}, {v}, ', 1)

    path.write_text(BOX.sub(place, path.read_text(encoding="utf8")), encoding="utf8", newline="\n")


# Painting. A face is a field of tones from 0 to 1, put through a palette, with lines and signs on top.

def noise(seed, h, w, soft=1):
    rng = np.random.default_rng(seed)
    n = rng.random((h, w))
    for _ in range(soft):
        n = (n + np.roll(n, 1, 0) + np.roll(n, 1, 1) + np.roll(n, -1, 0)) / 4
    return (n - n.mean()) / (n.std() + 1e-6)


LIGHT = {"top": 0.17, "front": 0.03, "left": 0, "right": 0, "back": -0.04, "bottom": -0.16}


class Painter:
    def __init__(self, shape):
        self.shape = shape
        self.skin = np.zeros((SIZE, SIZE, 4), np.uint8)
        self.glow = np.zeros((SIZE, SIZE, 4), np.uint8)
        done = set()
        for joint in read(shape):
            for b in joint[4]:
                if b.key not in done:
                    done.add(b.key)
                    self.box = b
                    getattr(self, "paint_" + re.sub(r"_(right|left)(?=_|$)", "", b.name), self.paint_plate)()

    def fill(self, face, tones, palette, alpha=None):
        u, v, w, h = self.box.faces()[face]
        ramp = np.array([rgb(c) for c in palette], np.uint8)
        self.skin[v:v + h, u:u + w, :3] = ramp[np.clip((tones * len(ramp)).astype(int), 0, len(ramp) - 1)]
        self.skin[v:v + h, u:u + w, 3] = 255 if alpha is None else np.where(alpha, 255, 0)

    def dot(self, face, x, y, colour, lit=False):
        u, v, w, h = self.box.faces()[face]
        if 0 <= x < w and 0 <= y < h:
            self.skin[v + y, u + x] = (*rgb(colour), 255)
            if lit:
                self.glow[v + y, u + x] = (*rgb(colour), 255)

    def rows(self, face, x, y, rows, palette=GREEN, lit=True):
        """Signs of characters: 1 to 4 are colours of the palette."""
        for j, row in enumerate(rows):
            for i, c in enumerate(row):
                if c in "1234":
                    self.dot(face, x + i, y + j, palette[int(c) - 1], lit)

    def seed(self, face):
        return abs(hash_of(self.shape + self.box.name + face))

    def sides(self):
        for face, (_, _, w, h) in self.box.faces().items():
            if w and h:
                yield face, w, h

    def plate(self, palette=IRON, base=0.42, rim=True, only=None):
        """Forged iron: lit from above, a bright upper edge, a dark lower one, and the marks of the hammer."""
        for face, w, h in self.sides():
            if only and face not in only:
                continue
            y, x = np.mgrid[0:h, 0:w]
            t = base + 0.05 + LIGHT[face] + 0.05 * noise(self.seed(face), h, w) - 0.16 * (y / max(1, h - 1) - 0.4)
            t = t + 0.07 * (1 - np.abs((x + 0.5) / w - 0.42) * 2)
            if rim and h > 2 and w > 2:
                t[0] += 0.17
                t[-1] -= 0.16
                t[1:-1, 0] += 0.06
                t[1:-1, -1] -= 0.08
            self.fill(face, np.clip(t, 0, 0.99), palette)

    def mail(self, palette=MAIL, base=0.42):
        for face, w, h in self.sides():
            y, x = np.mgrid[0:h, 0:w]
            t = base + LIGHT[face] + np.where((x + y) % 2 == 0, 0.15, -0.1) + 0.05 * noise(self.seed(face), h, w)
            self.fill(face, np.clip(t - 0.1 * y / h, 0, 0.99), palette)

    def cloth(self, palette, base=0.45, torn=0, folds=2.6, only=None):
        """Long folds that darken downwards; the lower edge in rags of up to {torn} pixels."""
        for face, w, h in self.sides():
            if only and face not in only:
                continue
            y, x = np.mgrid[0:h, 0:w]
            wave = np.sin((x + 0.7) * folds + 0.35 * np.sin(y * 0.6) + self.seed(face) % 7)
            t = base + 0.07 + LIGHT[face] + 0.13 * wave + 0.04 * noise(self.seed(face), h, w) - 0.14 * y / max(1, h - 1)
            alpha = None
            if torn and face not in ("top", "bottom"):
                cut = np.array([(hash_of(f"{self.box.name}{face}{i // 2}") % (torn + 1)) + (i % 2) * (hash_of(f"{i}") % 2) for i in range(w)])
                alpha = y < h - cut
                t = np.where(y >= h - cut - 1, t - 0.12, t)
            elif torn and face == "bottom":
                alpha = np.zeros((h, w), bool)
            self.fill(face, np.clip(t, 0, 0.99), palette, alpha)

    def paint_plate(self):
        self.plate()


def hash_of(text):
    value = 2166136261
    for c in text.encode():
        value = (value ^ c) * 16777619 & 0xFFFFFFFF
    return value


class Knight(Painter):
    def __init__(self):
        super().__init__("Knight")

    def paint_mail(self):
        self.mail()

    def paint_thigh(self):
        self.mail()

    def paint_sleeve(self):
        self.mail()

    def paint_shin(self):
        self.mail(base=0.3)

    def paint_forearm(self):
        self.mail(base=0.3)

    def paint_belt(self):
        self.plate(LEATHER, 0.4, rim=False)
        self.rows("front", 3, 0, ["33", "23", "12"], IRON[4:], lit=False)
        for x in (1, 6):
            self.dot("front", x, 1, IRON[6])

    def paint_breast(self):
        self.plate(base=0.4)
        # A keel down the middle, and the great rune over it.
        for y in range(1, 8):
            self.dot("front", 4, y, IRON[5 if y < 5 else 4])
            self.dot("front", 5, y, IRON[1])
        self.rows("front", 1, 1, ["2.....2",
                                  ".2...2.",
                                  "..232..",
                                  "..343..",
                                  "..232..",
                                  "...2...",
                                  "...1..."])
        self.rows("back", 3, 1, ["2.2", ".3.", ".3.", "232", ".3.", ".1."])
        for face in ("left", "right"):
            self.rows(face, 2, 3, ["1.", "21", ".2"])

    def paint_ribs(self):
        self.plate(base=0.34)
        for x in range(8):
            self.dot("front", x, 1, IRON[1])
            self.dot("back", x, 1, IRON[1])

    def paint_gorget(self):
        self.plate(base=0.46)

    def paint_helm(self):
        self.plate(base=0.36)
        # The eyes: a slit that goes round to the sides.
        for x in range(8):
            self.dot("front", x, 3, "#050507")
            self.dot("front", x, 4, "#050507")
        for x, c in ((1, 2), (2, 3), (5, 3), (6, 2)):
            self.dot("front", x, 4 if x in (2, 5) else 3, GREEN[c], True)
        for x in (1, 6):
            self.dot("front", x, 4, GREEN[1], True)

    def paint_brow(self):
        self.plate(base=0.46)
        for x in range(9):
            self.dot("front", x, 1, IRON[2])
            self.dot("front", x, 0, IRON[5 if x in (3, 4, 5) else 4])

    def paint_skull(self):
        self.plate(base=0.42)

    def paint_beak(self):
        self.plate(base=0.5)
        for y in range(1, 5, 2):
            self.dot("front", 0, y, IRON[0])
            self.dot("front", 2, y, IRON[0])

    def paint_jaw(self):
        self.plate(base=0.4)
        for face, w, h in self.sides():
            if face in ("left", "right"):
                for x in range(1, w - 1, 2):
                    self.dot(face, x, 2, IRON[0])

    def paint_crest_front(self):
        """One of three blades swept back over the helm, with an ember of the runes at its root."""
        self.plate(base=0.5, rim=False)
        _, _, _, h = self.box.faces()["left"]
        for y in range(h):
            for face, edge in (("left", 0), ("right", 1)):
                self.dot(face, edge, y, IRON[7 if y < 2 else 6])
                self.dot(face, 1 - edge, y, IRON[3])
            self.dot("front", 0, y, IRON[6])
            self.dot("back", 0, y, IRON[2])
        for face in ("left", "right"):
            self.dot(face, 0, h - 3, GREEN[2], True)
            self.dot(face, 1, h - 2, GREEN[1], True)

    paint_crest_middle = paint_crest_front
    paint_crest_back = paint_crest_front

    def paint_pauldron(self):
        self.plate(base=0.46)
        for face in ("right", "front", "back"):
            self.rows(face, 2, 1, ["232", ".2."])

    def paint_pauldron_low(self):
        self.plate(base=0.36)

    def paint_pauldron_rim(self):
        self.plate(base=0.54)

    def paint_gauntlet(self):
        self.plate(base=0.42)
        for face, w, h in self.sides():
            if face in ("right", "left"):
                self.rows(face, 2, 1, ["2", "3", "1"])

    def paint_elbow(self):
        self.plate(base=0.5, rim=False)

    def paint_knee(self):
        self.plate(base=0.54, rim=False)
        self.dot("front", 1, 1, GREEN[2], True)

    def paint_greave(self):
        self.plate(base=0.42)
        for y in range(4):
            self.dot("front", 2, y, IRON[5 - y // 2])

    def paint_sabaton(self):
        self.plate(base=0.34)

    def paint_tasset(self):
        self.plate(base=0.42)
        for y in (2, 4):
            for x in range(4):
                self.dot("front", x, y, IRON[1])

    def paint_hip_plate(self):
        self.plate(base=0.4)
        for face in ("left", "right"):
            for x in range(5):
                self.dot(face, x, 2, IRON[1])

    def paint_skirt(self):
        self.cloth(CLOTH, 0.5, torn=3)

    def paint_cape(self):
        self.cloth(CLOTH, 0.56, only=None)
        self.rows("back", 3, 3, ["2..2", ".22.", ".32.", "2..2", ".22."], CLOTH[2:], lit=False)

    def paint_cape_low(self):
        self.cloth(CLOTH, 0.46, torn=5)

    def paint_scabbard(self):
        self.plate(["#0d0b11", "#17131d", "#221c2a", "#2f2739", "#40364c"], 0.42, rim=False)
        for face, w, h in self.sides():
            if face in ("left", "right"):
                for x in range(w):
                    at = x if face == "left" else w - 1 - x
                    if at in (0, 1, 7, 14, 15, 16):
                        for y in range(3):
                            self.dot(face, x, y, IRON[(6, 5, 3)[y]])
                self.rows(face, w // 2 - (0 if face == "left" else 1), 1, ["2"])

    def paint_cross(self):
        self.plate(base=0.56, rim=False)
        for face in ("front", "back", "left", "right"):
            self.dot(face, 0, 3, GREEN[2], True)
            self.dot(face, 1, 4, GREEN[2], True)

    def paint_grip(self):
        for face, w, h in self.sides():
            y, x = np.mgrid[0:h, 0:w]
            self.fill(face, np.where((x + y) % 2 == 0, 0.6, 0.25), LEATHER)

    paint_grip_short = paint_grip

    def paint_pommel(self):
        self.plate(base=0.6, rim=False)

    def blade(self, runes):
        for face, w, h in self.sides():
            y, x = np.mgrid[0:h, 0:w]
            t = np.full((h, w), 0.5) + 0.04 * noise(self.seed(face), h, w)
            if face in ("left", "right"):
                t[0] = 0.82
                t[1] = 0.34
                t[2] = 0.95
            self.fill(face, np.clip(t, 0, 0.99), IRON)
        for face in ("left", "right"):
            _, _, w, _ = self.box.faces()[face]
            for x in range(w):
                at = x if face == "left" else w - 1 - x
                if runes[at % len(runes)] != ".":
                    self.dot(face, x, 1, GREEN[int(runes[at % len(runes)]) - 1], True)

    def paint_blade(self):
        self.blade("...22.2332.22...2332.2")

    def paint_tip(self):
        self.blade("....")
        for face in ("left", "right"):
            u, v, w, h = self.box.faces()[face]
            for x in range(w):
                at = x if face == "left" else w - 1 - x  # 0 is the point
                keep = [(1,), (1, 2), (0, 1, 2), (0, 1, 2)][at] if at < 4 else (0, 1, 2)
                for y in range(h):
                    if y not in keep:
                        self.skin[v + y, u + x] = 0
                        self.glow[v + y, u + x] = 0
        for face in ("front", "top", "bottom"):
            u, v, w, h = self.box.faces()[face]
            self.skin[v:v + h, u:u + w] = 0


class Arcanist(Painter):
    def __init__(self):
        super().__init__("Arcanist")

    def paint_robe(self):
        self.cloth(ROBE, 0.46)
        for y in range(5, 12):
            self.dot("front", 3, y, ROBE[0])
            self.dot("front", 4, y, ROBE[4])

    def paint_sash(self):
        self.cloth(CLOTH, 0.62, folds=0.9)
        self.rows("front", 2, 0, ["2..2", ".33.", "2..2"])

    def paint_sash_end(self):
        self.cloth(CLOTH, 0.62, torn=2)
        self.rows("front", 0, 1, [".2.", "232", ".2.", "...", "1.1", ".2."])

    def skirt(self, runes):
        self.cloth(ROBE, 0.46, torn=3)
        for face, w, h in self.sides():
            if face in ("top", "bottom"):
                continue
            for x in range(w):
                c = runes[(x + 1) % len(runes)]
                if c != ".":
                    self.dot(face, x, h - 5, GREEN[int(c) - 1], int(c) > 1)

    def paint_skirt_front(self):
        self.skirt("1.2.1")

    paint_skirt_back = paint_skirt_front
    paint_skirt_side = paint_skirt_front

    def paint_mantle(self):
        self.cloth(CLOTH, 0.5, torn=2, folds=1.7)
        for face, w, h in self.sides():
            if face not in ("top", "bottom"):
                for x in range(w):
                    self.dot(face, x, 1, CLOTH[4 if x % 3 else 5])

    def paint_clasp(self):
        self.plate(base=0.6, rim=False)
        self.rows("front", 0, 0, [".3.", "343", ".3."])

    def paint_cape(self):
        self.cloth(ROBE, 0.5)
        self.rows("back", 2, 2, ["..22..", ".2..2.", "2.33.2", "2.33.2", ".2..2.", "..22..", "..1..."])

    def paint_cape_low(self):
        self.cloth(ROBE, 0.4, torn=5)

    def paint_face(self):
        for face, w, h in self.sides():
            self.fill(face, np.zeros((h, w)), ["#050407"])
        self.rows("front", 1, 3, ["3...3", "43.34"])

    def paint_hood(self):
        self.cloth(ROBE, 0.56, folds=1.3)
        u, v, w, h = self.box.faces()["front"]
        hole = ["#########",
                "##.....##",
                "#.......#",
                "#.......#",
                "#.......#",
                "#.......#",
                "#.......#",
                "##.....##",
                "##.....##"]
        for y, row in enumerate(hole):
            for x, c in enumerate(row):
                if c == ".":
                    self.skin[v + y, u + x] = 0
                elif any(0 <= x + i < 9 and 0 <= y + j < 9 and hole[y + j][x + i] == "." for i, j in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                    self.dot("front", x, y, CLOTH[4])
        u, v, w, h = self.box.faces()["bottom"]
        self.skin[v:v + h, u:u + w] = 0

    def paint_hood_rim(self):
        self.cloth(ROBE, 0.62, folds=0.8)
        for x in range(5):
            self.dot("front", x, 0, CLOTH[4])

    def paint_hood_back(self):
        self.cloth(ROBE, 0.5, folds=1.3)

    def paint_hood_tip(self):
        self.cloth(ROBE, 0.44, folds=1.3)

    def paint_sleeve(self):
        self.cloth(ROBE, 0.5, folds=1.9)

    def paint_cuff(self):
        self.cloth(ROBE, 0.56, folds=1.9)
        for face, w, h in self.sides():
            if face not in ("top", "bottom"):
                for x in range(w):
                    self.dot(face, x, h - 1, CLOTH[4 if x % 2 else 5])
        self.fill("bottom", np.full((5, 5), 0.0), ROBE)

    def paint_cuff_low(self):
        self.cloth(ROBE, 0.46, torn=2, folds=1.9)
        for face in ("right", "left"):
            self.rows(face, 1, 0, ["2", "1"])

    def paint_hand(self):
        self.plate(BONE, 0.55, rim=False)
        self.dot("front", 1, 1, GREEN[2], True)
        self.dot("back", 1, 1, GREEN[2], True)

    def paint_thigh(self):
        self.cloth(ROBE, 0.3)

    def paint_boot(self):
        self.plate(LEATHER, 0.34, rim=False)
        for face, w, h in self.sides():
            if face in ("front", "back", "right", "left"):
                for x in range(w):
                    self.dot(face, x, 1, LEATHER[4 if x % 2 else 3])

    def paint_toe(self):
        self.plate(LEATHER, 0.4, rim=False)

    def paint_book(self):
        self.plate(LEATHER, 0.5)
        for y in range(6):
            for x in range(1, 5):
                self.dot("front", 0, y, BONE[2])
        self.rows("left", 1, 1, ["1.1", ".3.", "232", ".3."])
        for x in range(5):
            self.dot("left", x, 0, IRON[5])
            self.dot("left", x, 5, IRON[5])


def blade_light(knight):
    """The blade of the knight all in white, for its shining guard."""
    img = np.zeros_like(knight.skin)
    for joint in read("Knight"):
        for b in joint[4]:
            if joint[0] == "sword" and b.name in ("blade", "tip", "cross"):
                x, y = b.u, b.v
                part = np.s_[y:y + b.high, x:x + b.wide]
                img[part][knight.skin[part][..., 3] > 0] = (225, 236, 255, 255)
    return img


def posture_bar():
    """Three rows of 48 pixels: the frame, what is left and the broken one."""
    img = np.zeros((16, 48, 4), np.uint8)
    img[0:5, 1:47] = (*rgb(IRON[0]), 235)
    img[1:4, 0:48] = (*rgb(IRON[0]), 235)
    img[1:4, 1:47] = (*rgb(IRON[2]), 235)
    for x in (0, 47):
        img[2, x] = (*rgb(IRON[6]), 255)
    for y, c in ((6, "#ffd27a"), (7, "#f59a2e"), (8, "#b85a17")):
        img[y, 1:47] = (*rgb(c), 255)
    for y, c in ((11, "#ff9a7a"), (12, "#ef3b2d"), (13, "#8e1414")):
        img[y, 1:47] = (*rgb(c), 255)
    return img


RUNES = ("#0d3b27", "#1c7a4c", "#35c47c", "#6df0ab", "#c4ffe0")
# In the order of Minecraft's colours for these bars: pink, blue, red, green, yellow, purple and white.
FILLS = [("#471230", "#8f2a63", "#d9559c", "#f58fc4", "#ffd6ea"), ("#10264f", "#20509a", "#3f8be0", "#7dbdff", "#d3ebff"),
         ("#480f0e", "#8f1d18", "#d53a2c", "#f97c62", "#ffd3c4"), RUNES, ("#4a3008", "#94650f", "#dba226", "#ffd166", "#fff2c4"),
         ("#2b1250", "#58289c", "#8f52dc", "#bd8cff", "#ebdcff"), ("#3a3f4a", "#6f7785", "#a7b0bd", "#d5dce5", "#ffffff")]
MARKS = ["1.1", ".11", "1.."], ["11.", ".1.", ".11"], [".1.", "111", ".1."], ["1.1", "111", "1.."], ["111", ".1.", "1.1"]


def health_bar():
    """The mould of the health of any rival, 190 x 13, and under it what fills it, 176 x 5, once for each colour."""
    art = np.zeros((64, 256, 4), np.uint8)
    t = 0.4 + 0.06 * noise(300, 13, 190)
    t[2] += 0.25
    t[10] -= 0.22
    steps = np.clip((t * len(IRON)).astype(int), 0, len(IRON) - 1)
    art[:13, :190] = np.array([(*rgb(c), 255) for c in IRON], np.uint8)[steps]
    art[3:10, 6:184] = (*rgb(IRON[0]), 255)
    art[4:9, 7:183] = (*rgb("#0b0d10"), 255)
    art[0:2, 8:182, 3] = 0
    art[11:13, 8:182, 3] = 0
    for x in (2, 186):  # A rivet in each clasp.
        for i, j, c in ((0, 5, 7), (1, 5, 6), (0, 6, 6), (1, 6, 4), (0, 7, 0), (1, 7, 0)):
            art[j, x + i] = (*rgb(IRON[c]), 255)
    for x, y in ((0, 0), (1, 0), (0, 1), (0, 12), (1, 12), (0, 11)):
        art[y, x, 3] = 0
        art[y, 189 - x, 3] = 0
    rows = np.array([0.5, 0.54, 0.5, 0.44, 0.26])[:, None]
    for i, fill in enumerate(FILLS):
        t = rows + 0.035 * noise(310, 5, 176, 3)
        for n, x in enumerate(range(6, 172, 12)):  # Runes, hardly lighter than the rest.
            for y, row in enumerate(MARKS[n % len(MARKS)]):
                for j, c in enumerate(row):
                    t[y + 1, x + j] += 0.3 * (c == "1")
        steps = np.clip((t * len(fill)).astype(int), 0, len(fill) - 1)
        art[16 + 5 * i:21 + 5 * i, :176] = np.array([(*rgb(c), 255) for c in fill], np.uint8)[steps]
    return art


SWORD = ["..............31",
         ".............352",
         "............3521",
         "...........3G21.",
         "..........3521..",
         ".........3G21...",
         "........3521....",
         ".55....3G21.....",
         ".G45..3521......",
         "..445352 1......".replace(" ", ""),
         "...44521........",
         "...L454.........",
         "..LM.4445.......",
         ".LM...44G.......",
         "45.....5........",
         "54.............."]


def sword_item():
    img = np.zeros((16, 16, 4), np.uint8)
    colours = {"1": IRON[1], "2": IRON[3], "3": IRON[7], "4": IRON[4], "5": IRON[6], "G": GREEN[2], "L": LEATHER[1], "M": LEATHER[3]}
    for y, row in enumerate(SWORD):
        for x, c in enumerate(row[:16]):
            if c in colours:
                img[y, x] = (*rgb(colours[c]), 255)
    return img


# Looking at them without the game.

def turn(x, y, z):
    x, y, z = (math.radians(a) for a in (x, y, z))
    rx = np.array([[1, 0, 0], [0, math.cos(x), -math.sin(x)], [0, math.sin(x), math.cos(x)]])
    ry = np.array([[math.cos(y), 0, math.sin(y)], [0, 1, 0], [-math.sin(y), 0, math.cos(y)]])
    rz = np.array([[math.cos(z), -math.sin(z), 0], [math.sin(z), math.cos(z), 0], [0, 0, 1]])
    return rz @ ry @ rx


def leg(forward, left, down, reach=11.85):
    """Leg.standing of the mod."""
    sunk = 0
    for _ in range(5):
        drop = math.hypot(down - sunk, left)
        length = min(math.hypot(forward, drop), reach)
        knee = 2 * math.acos(length / 12)
        thigh = -math.degrees(math.atan2(forward, drop) + knee / 2)
        side = -math.degrees(math.atan2(left, down - sunk))
        shin = math.degrees(knee)
        tilt, open_ = math.radians(thigh + shin), math.radians(side)
        sunk = max(0, 2 * (abs(math.sin(open_)) + abs(math.cos(open_) * math.sin(tilt))) - 0.5)
    return thigh, side, shin


def turns(p, knight, drawn=True):
    """What RivalModel does with a pose: how each joint is turned and moved."""
    lean, twist, side, nod, rx, ry, rz, re_, lx, ly, lz, le, bx, by, bz, fr, fl, apart, drop = p
    out = {"torso": (lean, twist, side), "head": (nod - lean, -twist, -side), "right_arm": (rx, ry, rz), "right_forearm": (-re_, 0, 0),
           "left_arm": (lx, ly, lz), "left_forearm": (-le, 0, 0), "sword": (bx, by, bz)}
    thighs = []
    for name, foot, sign in (("right", fr, -1), ("left", fl, 1)):
        t, s, k = leg(foot, sign * (apart - 2), 12 - drop)
        thighs.append(t)
        out[f"{name}_leg"] = (t, 0, s)
        out[f"{name}_shin"] = (k, 0, 0)
    r, l = thighs
    out["cape"] = (max(5, 6 - lean * 0.8), 0, 0)
    out["cape_low"] = (4, 0, 0)
    if knight:
        out["tasset_right"] = (min(0, r * 0.75), 0, 0)
        out["tasset_left"] = (min(0, l * 0.75), 0, 0)
        out["skirt_back"] = (max(4, max(r, l) * 0.8), 0, 0)
    else:
        out["skirt_front"] = (min(-3, min(r, l) * 0.8), 0, 0)
        out["skirt_back"] = (max(4, max(r, l) * 0.9 + 4), 0, 0)
        out["sash_end"] = (min(-4, min(r, l) * 0.8 - 1), 0, 0)
    return out, drop


CORNERS = {  # corner at u=0 v=0, towards +u, towards +v, as (x, y, z) shares of the box; and the way it looks
    "top": ((0, 0, 1), (1, 0, 0), (0, 0, -1), (0, -1, 0)), "bottom": ((0, 1, 1), (1, 0, 0), (0, 0, -1), (0, 1, 0)),
    "right": ((0, 0, 1), (0, 0, -1), (0, 1, 0), (-1, 0, 0)), "front": ((0, 0, 0), (1, 0, 0), (0, 1, 0), (0, 0, -1)),
    "left": ((1, 0, 0), (0, 0, 1), (0, 1, 0), (1, 0, 0)), "back": ((1, 0, 1), (-1, 0, 0), (0, 1, 0), (0, 0, 1))}


def look(shape, skin, glow, p, yaw, pitch, scale=7, size=(250, 270), drawn=True, bend=None, low=0.62):
    """{bend}: what the model does with a pose, if it is not one of these two."""
    knight = shape == "Knight"
    bent, drop = bend(p) if bend else turns(p, knight)
    image = np.zeros((size[1], size[0], 3), float)
    image[:] = rgb(GROUND)
    depth = np.full((size[1], size[0]), 1e9)
    camera = turn(pitch, 0, 0) @ turn(0, yaw, 0)
    middle = np.array([size[0] / 2, size[1] * low])
    done = {}
    for name, parent, at, own, boxes in read(shape):
        m, o = done.get(parent, (np.eye(3), np.zeros(3)))
        at = np.array(at) + (np.array([0, drop, 0]) if name == "hips" else 0)
        o = o + m @ at
        angles = np.array(own) + np.array(bent.get(name, (0, 0, 0)))
        m = m @ turn(*angles)
        done[name] = m, o
        if knight and name == ("sheathed" if drawn else "sword"):
            continue
        for b in boxes:
            low = np.array([b.x, b.y, b.z]) - b.grow
            span = np.array([b.w, b.h, b.d]) + 2 * b.grow
            for face, (u, v, w, h) in b.faces().items():
                if not w or not h:
                    continue
                corner, right, down, out = (np.array(c, float) for c in CORNERS[face])
                a = camera @ (o + m @ (low + corner * span) - np.array([0, 12, 0]))
                du, dv = camera @ m @ (right * span), camera @ m @ (down * span)
                n = m @ out
                shade = 0.62 + 0.38 * max(0, n @ np.array([0.2, -0.85, -0.45])) + 0.12 * abs(n[0])
                e, f = du[:2] * scale, dv[:2] * scale
                det = e[0] * f[1] - e[1] * f[0]
                if abs(det) < 1e-6:
                    continue
                start = a[:2] * scale + middle
                points = np.array([start, start + e, start + f, start + e + f])
                x0, y0 = np.maximum(np.floor(points.min(0)).astype(int), 0)
                x1, y1 = np.minimum(np.ceil(points.max(0)).astype(int), [size[0], size[1]])
                if x0 >= x1 or y0 >= y1:
                    continue
                yy, xx = np.mgrid[y0:y1, x0:x1]
                px, py = xx + 0.5 - start[0], yy + 0.5 - start[1]
                s, t = (px * f[1] - py * f[0]) / det, (py * e[0] - px * e[1]) / det
                inside = (s >= 0) & (s < 1) & (t >= 0) & (t < 1)
                tu, tv = np.clip((s * w).astype(int), 0, w - 1) + u, np.clip((t * h).astype(int), 0, h - 1) + v
                z = a[2] + s * du[2] + t * dv[2]
                texel = skin[tv, tu]
                shown = inside & (texel[..., 3] > 0) & (z < depth[y0:y1, x0:x1])
                colour = np.where(glow[tv, tu][..., 3:] > 0, glow[tv, tu][..., :3], texel[..., :3] * min(1, shade))
                image[y0:y1, x0:x1][shown] = colour[shown]
                depth[y0:y1, x0:x1][shown] = z[shown]
    return Image.fromarray(np.clip(image, 0, 255).astype(np.uint8))


POSE = re.compile(r"pose\(((?:\s*-?[\d.]+F?,?){19})\)")


def poses(file="RivalPoses"):
    text = (JAVA / f"{file}.java").read_text(encoding="utf8")
    out = {}
    for m in re.finditer(r"register\((\w+)\.(\w+),(.*?)\);", text, re.S):
        for kind, p in zip(("raised", "struck"), POSE.findall(m[3])):
            out[f"{m[1][:-5].lower()}_{m[2].lower()}_{kind}"] = p
    for m in re.finditer(r"BodyPose (\w+) =\s*(pose\(.*?\));", text, re.S):
        out[m[1].lower()] = POSE.findall(m[2])[0]
    return {k: [float(n.strip().rstrip("F")) for n in v.split(",")] for k, v in out.items()}


def sheet(shape, skin, glow, names, views, path):
    from PIL import ImageDraw
    all_poses = poses()
    first = look(shape, skin, glow, all_poses[names[0]], *views[0])
    w, h = first.size
    out = Image.new("RGB", (w * len(views), h * len(names)))
    for row, name in enumerate(names):
        for column, view in enumerate(views):
            drawn = name not in ("knight_idle", "knight_drawing")
            out.paste(look(shape, skin, glow, all_poses[name], *view, drawn=drawn), (column * w, row * h))
        ImageDraw.Draw(out).text((4, row * h + 4), name, fill="white")
    out.save(path)


def main():
    if "pack" in sys.argv:
        pack("Knight")
        pack("Arcanist")
    knight, arcanist = Knight(), Arcanist()
    (OUT / "rival").mkdir(parents=True, exist_ok=True)
    for name, painted in (("rune_knight", knight), ("renegade_arcanist", arcanist)):
        Image.fromarray(painted.skin).save(OUT / f"rival/{name}.png")
        Image.fromarray(painted.glow).save(OUT / f"rival/{name}_glow.png")
    import foe
    Image.fromarray(foe.star(32, 4, [15.5], 3.4, foe.WHITE)).save(OUT / "rival/shine_star.png")
    Image.fromarray(blade_light(knight)).save(OUT / "rival/shine_blade.png")
    Image.fromarray(posture_bar()).save(OUT / "rival/posture_bar.png")
    Image.fromarray(health_bar()).save(OUT / "gui/rival_bar.png")
    Image.fromarray(sword_item()).save(OUT / "item/rune_sword.png")
    if "look" in sys.argv:
        folder = Path(sys.argv[sys.argv.index("look") + 1])
        folder.mkdir(parents=True, exist_ok=True)
        sides = [(180, 12), (140, 12), (90, 8), (0, 12)]
        names = list(poses())
        for shape, painted in (("Knight", knight), ("Arcanist", arcanist)):
            low = shape.lower()
            own = [n for n in names if n.startswith(low)]
            stances = [n for n in own if not n.endswith(("raised", "struck"))] + ["step", "staggered"]
            blows = [n for n in own if n.endswith(("raised", "struck"))]
            sheet(shape, painted.skin, painted.glow, stances, sides, folder / f"{low}-stances.png")
            for i in range(0, len(blows), 6):
                sheet(shape, painted.skin, painted.glow, blows[i:i + 6], sides, folder / f"{low}-blows-{i // 6}.png")


if __name__ == "__main__":
    main()
