"""Paints the skins of Oren and Ysra (first version design, section 12). Original pixel art.

The shapes are read out of OrenShape.java and YsraShape.java with the tools of rival.py, and so is the way they are used:
`python tools/art/sworn.py` writes the textures; with `pack` it first gives every box its place in the texture; with
`look <folder>` it also draws the poses of SwornPoses.java from several sides, without the game.
"""

import sys
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

import rival
from rival import CLOTH, EMBER, GREEN, IRON, LEATHER, MAIL, Painter, hash_of, noise, rgb

OUT = rival.OUT / "rival"

DARK = ["#0d0b0d", "#171417", "#232023", "#322d2f", "#453e3f", "#5e5554", "#847876", "#b5a9a2"]
ASHEN = ["#3a3230", "#574c47", "#7a6d64", "#9c8e82", "#bdb0a1", "#d8cdbc"]
VEIL = ["#2e2640", "#4b405f", "#6d6086", "#9385ab", "#b9add0", "#ded6ec"]
GOWN = ["#120d1b", "#1d152b", "#2c203f", "#3f2f58", "#584478", "#776099"]
PALE = ["#4c5452", "#77827e", "#a4b0aa", "#cdd8d0"]
STEEL = ["#1b1a22", "#2f2e3a", "#4a4959", "#6c6b80", "#9796ad", "#c8c8dc"]


class Sworn(Painter):
    def clear(self, face, x, y):
        u, v, w, h = self.box.faces()[face]
        if 0 <= x < w and 0 <= y < h:
            self.skin[v + y, u + x] = 0
            self.glow[v + y, u + x] = 0

    def empty(self, *faces):
        for face in faces:
            u, v, w, h = self.box.faces()[face]
            self.skin[v:v + h, u:u + w] = 0
            self.glow[v:v + h, u:u + w] = 0

    def along(self, face, x):
        """Pixels of the side of something that points ahead, counted from its point."""
        _, _, w, _ = self.box.faces()[face]
        return x if face == "left" else w - 1 - x


class Oren(Sworn):
    def __init__(self):
        super().__init__("Oren")

    def plate(self, palette=DARK, base=0.42, rim=True, only=None):
        super().plate(palette, base, rim, only)

    def rows(self, face, x, y, rows, palette=EMBER, lit=True):
        super().rows(face, x, y, rows, palette, lit)

    def rivets(self, face, y, step=2, x=1):
        _, _, w, _ = self.box.faces()[face]
        for i in range(x, w - 1, step):
            self.dot(face, i, y, DARK[6])

    def paint_mail(self):
        self.mail()

    def paint_sleeve(self):
        self.mail()

    def paint_thigh(self):
        self.mail()

    def paint_forearm(self):
        self.mail(base=0.3)

    def paint_belt(self):
        super().plate(LEATHER, 0.42, rim=False)
        self.rows("front", 3, 0, ["2332", "3113", "3113", "2332"], DARK[4:], lit=False)
        for face in ("left", "right", "back"):
            self.rivets(face, 1)

    def ash(self, base=0.5, torn=0, folds=2.2):
        """Cloth that was white: burnt below."""
        self.cloth(ASHEN, base, torn, folds)
        for face, w, h in self.sides():
            if face in ("top", "bottom") or not torn:
                continue
            u, v, _, _ = self.box.faces()[face]
            for x in range(w):
                bottom = [y for y in range(h) if self.skin[v + y, u + x, 3]]
                for i, y in enumerate(bottom[::-1][:3]):
                    self.dot(face, x, y, ("#1c1616", "#33211c", "#5a3826")[i])
                if bottom and hash_of(f"{self.box.name}{face}{x}") % 4 == 0:
                    self.dot(face, x, bottom[-1], EMBER[1], True)

    def paint_tabard(self):
        self.ash(0.56, torn=3)
        self.rows("front", 1, 1, [".22.", "2..2", ".22.", ".22.", ".2.."], ["#5c1d0c", "#7d2b14", "#a83a12"], lit=False)

    def paint_tabard_back(self):
        self.ash(0.5, torn=4)

    def paint_mantle(self):
        self.ash(0.54)
        for x in range(12):
            self.dot("back", x, 0, "#7d2b14")

    def paint_mantle_low(self):
        self.ash(0.44, torn=6)

    def paint_banner(self):
        """The oath: a sword standing in the ground, and a ring round it."""
        self.ash(0.62, folds=1.1)
        for face in ("front", "back"):
            self.rows(face, 1, 1, ["....22....",
                                   "..222222..",
                                   ".2..22..2.",
                                   ".2..22..2.",
                                   "2.222222.2",
                                   "2...22...2",
                                   ".2..22..2.",
                                   ".22.22.22.",
                                   "...2222..."], ["#5c1d0c", "#8a2f15", "#a83a12"], lit=False)

    def paint_banner_low(self):
        self.ash(0.5, torn=5, folds=1.1)

    def paint_pole(self):
        super().plate(LEATHER, 0.5, rim=False)
        for face in ("front", "back", "left", "right"):
            for y in range(3, 33, 6):
                self.dot(face, 0, y, DARK[6])

    paint_yard = paint_pole

    def paint_finial(self):
        self.plate(base=0.66, rim=False)

    def paint_fauld(self):
        self.plate(base=0.44)
        for face in ("left", "right"):
            for y in (2, 4):
                for x in range(6):
                    self.dot(face, x, y, DARK[1])

    def paint_cuirass(self):
        self.plate(base=0.42)
        # A great cross of ember in the iron, split down the middle by an old blow.
        self.rows("front", 1, 1, ["....2....",
                                  "....3....",
                                  ".2.343.2.",
                                  "..34443..",
                                  "....3....",
                                  "....3....",
                                  "....2...."])
        for x, y in ((8, 1), (8, 2), (7, 3), (8, 4), (9, 5), (9, 6)):
            self.dot("front", x, y, DARK[0])
        self.rows("back", 3, 2, ["2...2", ".2.2.", "..3..", ".2.2.", "2...2"])
        for face in ("left", "right"):
            self.rivets(face, 1)
            self.rivets(face, 7)

    def paint_plackart(self):
        self.plate(base=0.34)
        for face in ("front", "back"):
            for x in range(9):
                self.dot(face, x, 2, DARK[1])

    def paint_collar(self):
        self.plate(base=0.5)
        self.rivets("front", 1)

    def links(self, face, w, h, down=False):
        for y in range(h):
            for x in range(w):
                at, off = (y, x) if down else (x, y)
                if at % 4 == 3 and off == 0 or at % 4 == 1 and off == 1:
                    self.clear(face, x, y)
                else:
                    self.dot(face, x, y, DARK[(6, 5, 4, 5)[at % 4]])

    def paint_chain(self):
        self.plate(base=0.5, rim=False)
        self.links("front", 14, 2)
        self.links("back", 14, 2)
        self.empty("top", "bottom")

    def paint_links(self):
        self.plate(base=0.5, rim=False)
        self.links("front", 2, 9, True)
        self.links("back", 2, 9, True)
        self.empty("top", "bottom")

    def paint_shackle(self):
        self.plate(base=0.6)
        for face in ("front", "back", "left", "right"):
            self.rivets(face, 0, 3)

    def paint_helm(self):
        self.plate(base=0.38)
        # A long cross to see and to breathe through, with the embers behind it.
        for x in range(1, 8):
            self.dot("front", x, 4, "#050406")
        for x, c in ((1, 1), (2, 3), (3, 2), (5, 2), (6, 3), (7, 1)):
            self.dot("front", x, 4, EMBER[c], True)
        for face in ("left", "right"):
            self.rivets(face, 8)
            self.dot(face, self.box.d - 1 if face == "right" else 0, 4, EMBER[1], True)

    def paint_helm_top(self):
        self.plate(base=0.5)

    def paint_ridge(self):
        self.plate(base=0.62, rim=False)
        for y in range(5, 10):
            self.dot("front", y % 2, y, DARK[1])

    def paint_cheek(self):
        self.plate(base=0.46)
        for x in (1, 2, 7, 8):
            for y in (1, 3):
                self.dot("front", x, y, "#050406")

    def paint_band(self):
        self.plate(["#1d1410", "#33231a", "#523a28", "#775639", "#a37b50", "#c9a273"], 0.5)
        self.rows("front", 4, 0, ["33", "22"])

    def paint_point(self):
        self.plate(["#33231a", "#523a28", "#775639", "#a37b50", "#c9a273"], 0.55, rim=False)

    paint_point_high = paint_point
    paint_point_low = paint_point

    def paint_pauldron(self):
        self.plate(base=0.46)
        for face in ("right", "front", "back"):
            self.rows(face, 1, 1, ["1.232.1", ".2...2.", "..121.."])
            self.rivets(face, 4)

    def paint_pauldron_low(self):
        self.plate(base=0.36)

    def paint_pauldron_rim(self):
        self.plate(base=0.56)
        self.rows("left", 2, 1, ["2.2", ".3.", "2.2"])
        self.rows("right", 2, 1, ["2.2", ".3.", "2.2"])

    def paint_spaulder(self):
        self.plate(base=0.44)

    def paint_gauntlet(self):
        self.plate(base=0.44)
        for face in ("right", "left"):
            self.rows(face, 2, 2, ["2", "3"])

    def paint_greave(self):
        self.plate(base=0.4)
        for y in range(6):
            self.dot("front", 2, y, DARK[6 - y // 2])

    def paint_knee(self):
        self.plate(base=0.56, rim=False)

    def paint_sabaton(self):
        self.plate(base=0.34)
        for x in range(5):
            self.dot("top", x, 2, DARK[1])
            self.dot("top", x, 4, DARK[1])

    def paint_grip(self):
        for face, w, h in self.sides():
            y, x = np.mgrid[0:h, 0:w]
            self.fill(face, np.where((x + y) % 3 == 0, 0.65, 0.25), LEATHER)

    def paint_pommel(self):
        self.plate(base=0.62, rim=False)
        for face in ("front", "back"):
            self.dot(face, 0, 0, EMBER[2], True)

    def paint_cross(self):
        self.plate(base=0.56, rim=False)
        for face in ("left", "right", "front", "back"):
            self.dot(face, 0, 5, EMBER[2], True)
            self.dot(face, 1, 5, EMBER[2], True)

    def steel(self, runes):
        for face, w, h in self.sides():
            t = np.full((h, w), 0.4) + 0.05 * noise(self.seed(face), h, w)
            if face in ("left", "right"):
                t[0], t[1], t[2], t[3], t[4] = 0.86, 0.52, 0.2, 0.46, 0.95
            self.fill(face, np.clip(t, 0, 0.99), STEEL)
        for face in ("left", "right"):
            _, _, w, _ = self.box.faces()[face]
            for x in range(w):
                c = runes[self.along(face, x) % len(runes)]
                if c != ".":
                    self.dot(face, x, 2, EMBER[int(c) - 1], True)
                    if c == "3":
                        self.dot(face, x, 1 + 2 * (x % 2), EMBER[1], True)

    def paint_blade(self):
        self.steel("2.232..23.32..232.")
        # Notched, but never let go of.
        for face, at, y in (("left", 6, 0), ("left", 7, 0), ("left", 16, 4)):
            for f in ("left", "right"):
                _, _, w, _ = self.box.faces()[f]
                self.clear(f, at if f == "left" else w - 1 - at, y)

    def paint_tip(self):
        self.steel(".")
        for face in ("left", "right"):
            for x in range(5):
                keep = ((2,), (1, 2, 3), (1, 2, 3), (0, 1, 2, 3, 4), (0, 1, 2, 3, 4))[self.along(face, x)]
                for y in range(5):
                    if y not in keep:
                        self.clear(face, x, y)
        self.empty("front", "top", "bottom")


class Ysra(Sworn):
    def __init__(self):
        super().__init__("Ysra")

    def veil(self, base=0.6, torn=0, lace=0, folds=1.9, palette=VEIL):
        """Thin cloth: {lace} rows at its lower end are full of holes, before the rags."""
        self.cloth(palette, base, torn, folds)
        for face, w, h in self.sides():
            if face in ("top", "bottom"):
                if h <= 1 or w <= 1:
                    self.empty(face)
                continue
            for y in range(max(0, h - lace), h):
                for x in range(w):
                    if (x + y) % 2 == 0 and (x // 2 + y) % 3:
                        self.clear(face, x, y)
            if lace:
                for x in range(w):
                    y = h - lace - 1
                    if y >= 0:
                        self.dot(face, x, y, palette[-1 if x % 2 else -2])

    def paint_waist(self):
        self.cloth(GOWN, 0.5, folds=1.3)

    def paint_girdle(self):
        self.plate(IRON, 0.56)
        self.rows("front", 1, 0, ["2.33.2", ".2222."])

    def paint_gown(self):
        self.cloth(GOWN, 0.52, folds=1.5)

    def hem(self, lace):
        self.cloth(GOWN, 0.5, torn=3, folds=1.5)
        for face, w, h in self.sides():
            if face in ("top", "bottom"):
                continue
            for x in range(w):
                # A line of stitches in green thread, and under it the veil that shows.
                if x % 3 != 2:
                    self.dot(face, x, h - 6, GREEN[1 + x % 2], x % 3 == 1)
                for y in range(h - 5, h):
                    if self.skin[self.box.faces()[face][1] + y, self.box.faces()[face][0] + x, 3]:
                        self.dot(face, x, y, VEIL[max(0, (3, 2, 1)[x % 3] - (y - h + 5) // 3)])

    def paint_skirt(self):
        self.hem(5)

    paint_skirt_side = paint_skirt
    paint_train = paint_skirt

    def paint_bodice(self):
        self.cloth(GOWN, 0.46, folds=1.1)
        for y in range(1, 10):
            self.dot("front", 3, y, VEIL[4 if y % 2 else 2])
            for x in (2, 4):
                if y % 2:
                    self.dot("front", x, y, VEIL[2])

    def paint_yoke(self):
        self.veil(0.62, torn=1)
        for face, w, h in self.sides():
            if face not in ("top", "bottom"):
                for x in range(w):
                    self.dot(face, x, 0, VEIL[5 if x % 2 else 4])

    def paint_wing(self):
        self.veil(0.7, folds=1.2)
        for face, w, h in self.sides():
            if face in ("top", "bottom"):
                self.cloth(VEIL, 0.62, folds=1.2, only=(face,))

    def paint_brooch(self):
        self.plate(IRON, 0.62, rim=False)
        self.rows("front", 0, 0, [".3.", "343", "343", ".3."])

    def paint_veil_back(self):
        self.veil(0.62, folds=1.5)
        self.rows("back", 3, 2, ["..2..", ".2.2.", "2.3.2", "2.3.2", "2.3.2", ".2.2.", "..2.."], VEIL[:3], lit=False)

    def paint_veil_low(self):
        self.veil(0.52, torn=5, lace=6, folds=1.5)

    def paint_hub(self):
        self.plate(IRON, 0.6, rim=False)
        self.rows("back", 0, 0, [".3.", "3.3", ".3."])

    def paint_needle(self):
        for face, w, h in self.sides():
            y, _ = np.mgrid[0:h, 0:w]
            self.fill(face, np.clip(0.95 - 0.4 * y / max(1, h - 1), 0, 0.99) + 0 * y, STEEL)
        for face in ("front", "back", "left", "right"):
            for y in (0, 1, 8):
                self.dot(face, 0, y, GREEN[(3, 2)[y] if y < 2 else 1], True)

    def paint_eye(self):
        self.plate(STEEL, 0.6, rim=False)
        for face in ("front", "back"):
            self.dot(face, 0, 1, GREEN[2], True)
            self.dot(face, 1, 1, GREEN[2], True)
            self.dot(face, 0, 2, GREEN[1], True)
            self.dot(face, 1, 2, GREEN[1], True)

    def paint_neck(self):
        self.plate(PALE, 0.3, rim=False)

    def paint_face(self):
        for face, w, h in self.sides():
            self.fill(face, np.zeros((h, w)), ["#07050a"])

    def paint_shroud(self):
        self.veil(0.68, folds=1.4)
        for x in range(1, 6):
            for y in range(2, 9):
                self.clear("front", x, y)
        self.empty("bottom")

    def paint_lace(self):
        """Over the face: her eyes go through it."""
        self.veil(0.6, torn=2, folds=0.9)
        for x in range(7):
            self.dot("front", x, 0, VEIL[5])
            for y in range(1, 9):
                if self.skin[self.box.faces()["front"][1] + y, self.box.faces()["front"][0] + x, 3]:
                    self.dot("front", x, y, VEIL[(4, 3, 4, 2, 4, 3, 4)[x] - (y > 5)])
        # Two eyes, and the thread that runs down from each one like a tear.
        self.rows("front", 0, 2, ["3.....3", "343.343", ".2...2."], GREEN)
        self.rows("front", 0, 5, [".2...2.", ".1...1.", ".1...1."], GREEN, lit=False)

    def paint_diadem(self):
        self.plate(IRON, 0.62)
        self.rows("front", 1, 0, ["2.34.2", "..33.."])
        for face in ("left", "right", "back"):
            for x in range(1, 7, 3):
                self.dot(face, x, 0, GREEN[1], True)

    def paint_peak(self):
        self.veil(0.6, folds=1.3)
        for face, w, h in self.sides():
            if face not in ("top", "bottom"):
                for x in range(w):
                    self.dot(face, x, 4 - (x + h) % 3, GOWN[4])

    paint_peak_high = paint_peak

    def paint_veil_high(self):
        self.veil(0.72, torn=4, lace=6, folds=1.3)

    def paint_veil_side(self):
        self.veil(0.66, torn=4, lace=5, folds=1.4)

    def paint_sleeve(self):
        self.cloth(GOWN, 0.52, folds=1.7)

    def paint_cuff(self):
        self.cloth(GOWN, 0.56, folds=1.7)
        for face, w, h in self.sides():
            if face not in ("top", "bottom"):
                for x in range(w):
                    self.dot(face, x, h - 1, VEIL[4 if x % 2 else 5])
                    self.dot(face, x, 0, VEIL[3])

    def paint_hand(self):
        self.plate(PALE, 0.6, rim=False)
        for face in ("front", "back"):
            self.dot(face, 0, 3, PALE[0])
            self.dot(face, 0, 1, GREEN[2], True)
            self.dot(face, 1, 1, GREEN[2], True)

    def paint_sleeve_fall(self):
        self.veil(0.64, torn=4, lace=5, folds=1.4)


def blazing(oren):
    """What his oath adds: every rune white hot, and the whole blade and the eyes on fire."""
    img = np.zeros_like(oren.glow)
    lit = oren.glow[..., 3] > 0
    img[lit] = (*rgb("#ffc46b"), 255)
    for joint in rival.read("Oren"):
        for b in joint[4]:
            if b.name in ("blade", "tip"):
                for face in ("left", "right"):
                    u, v, w, h = b.faces()[face]
                    for y in range(h):
                        for x in range(w):
                            if oren.skin[v + y, u + x, 3]:
                                heat = ("#8a2f10", "#e0561b", "#ffe0a0", "#e0561b", "#8a2f10")[y]
                                img[v + y, u + x] = (*rgb(heat), 255)
    return img


def white(oren):
    img = np.zeros_like(oren.skin)
    for joint in rival.read("Oren"):
        for b in joint[4]:
            if b.name in ("blade", "tip", "cross"):
                part = np.s_[b.v:b.v + b.high, b.u:b.u + b.wide]
                img[part][oren.skin[part][..., 3] > 0] = (225, 236, 255, 255)
    return img


# Looking at them without the game: what OrenModel and YsraModel do with a pose.

def bend_oren(p):
    out, drop = rival.turns(p, True)
    r, l = out["right_leg"][0], out["left_leg"][0]
    out["tabard_front"] = (min(-2, min(r, l) * 0.8), 0, 0)
    out["skirt_back"] = (max(4, max(r, l) * 0.8), 0, 0)
    lean = out["torso"][0]
    out["links"] = (-(lean + out["right_arm"][0] + out["right_forearm"][0]), 0, 0)
    out["pole"] = (-lean * 0.7, 0, 0)
    out["banner"] = (-lean * 0.3 + 4, 0, 0)
    out["banner_low"] = (3, 0, 0)
    return out, drop


OPEN = 1


def bend_ysra(p):
    out, drop = rival.turns(p, False)
    lean = out["torso"][0]
    out["skirt_front"] = (-11, 0, 0)
    out["skirt_back"] = (22, 0, 0)
    for i in range(5):
        out[f"needle_{i + 1}"] = (8 * OPEN - 6 * (1 - OPEN), 0, OPEN * (i - 2) * 38 + (1 - OPEN) * (180 + (i - 2) * 9))
    for side in ("right", "left"):
        out[f"fall_{side}"] = (-(lean + out[f"{side}_arm"][0] + out[f"{side}_forearm"][0]), 0, -out[f"{side}_arm"][2])
    out["veil_right"] = out["veil_left"] = (-out["head"][0] * 0.8 - lean * 0.6, 0, 0)
    out["lace"] = (-max(0, out["head"][0] + lean) * 0.8, 0, 0)
    return out, drop - 4


def sheet(shape, painted, names, bend, path, glow=None):
    global OPEN
    from_file = rival.poses("SwornPoses") | rival.poses()
    views = [(180, 10), (140, 10), (90, 6), (0, 10)]
    size = (270, 330)
    out = Image.new("RGB", (size[0] * len(views), size[1] * len(names)))
    for row, name in enumerate(names):
        OPEN = 0 if name in ("ysra_idle", "ysra_fading") else 1
        for column, view in enumerate(views):
            out.paste(rival.look(shape, painted.skin, painted.glow if glow is None else glow, from_file[name], *view, scale=5.6,
                                 size=size, bend=bend, low=0.68), (column * size[0], row * size[1]))
        ImageDraw.Draw(out).text((4, row * size[1] + 4), name, fill="white")
    out.save(path)


def main():
    if "pack" in sys.argv:
        rival.pack("Oren")
        rival.pack("Ysra")
    oren, ysra = Oren(), Ysra()
    for name, painted in (("oren", oren), ("ysra", ysra)):
        Image.fromarray(painted.skin).save(OUT / f"{name}.png")
        Image.fromarray(painted.glow).save(OUT / f"{name}_glow.png")
    Image.fromarray(blazing(oren)).save(OUT / "oren_oath.png")
    Image.fromarray(white(oren)).save(OUT / "oren_shine.png")
    if "look" in sys.argv:
        folder = Path(sys.argv[sys.argv.index("look") + 1])
        folder.mkdir(parents=True, exist_ok=True)
        names = list(rival.poses("SwornPoses"))
        for shape, painted, bend in (("Oren", oren, bend_oren), ("Ysra", ysra, bend_ysra)):
            own = [n for n in names if n.startswith(shape.lower())]
            for i in range(0, len(own), 4):
                sheet(shape, painted, own[i:i + 4], bend, folder / f"{shape.lower()}-{i // 4}.png")
        sheet("Oren", oren, ["oren_sworn", "knight_slash_1_raised", "knight_strong_raised"], bend_oren, folder / "oren-oath.png", blazing(oren))


if __name__ == "__main__":
    main()
