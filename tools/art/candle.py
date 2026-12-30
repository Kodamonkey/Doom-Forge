"""Paints the skins of the three soldiers of the candle. Original pixel art.

The shapes are read out of CandleShape.java, CandleArcherShape.java and CandleSergeantShape.java with the tools of rival.py, and
so is the way they are used: `python tools/art/candle.py` writes the textures; with `pack` it first gives every box its place in
the texture; with `look <folder>` it also draws the poses of CandlePoses.java from several sides, and the three together as
small as they are seen from 12 blocks away.
"""

import re
import sys
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

import folk
import rival
from folk import FLAME, Folk
from rival import IRON, LEATHER

rival.JAVA = rival.ROOT / "src/main/java/dev/doomforge/candle/client"
OUT = rival.OUT / "entity/candle"

PALE = ["#7d5a48", "#a07a62", "#c39c80", "#d9b799", "#ead0b4"]
WAX = ["#a98f5e", "#c9b27e", "#e3d2a2", "#f3e8c6", "#fffbe8"]
BRICK = ["#3f1512", "#5c1f1a", "#7c2c23", "#9b3d2f", "#b75541"]
CREAM = ["#77694f", "#978867", "#b6a681", "#d0c29d", "#e6dbbb"]
MOSS = ["#131a12", "#1d281b", "#2a3a26", "#3a4e33", "#4d6442"]
NAVY = ["#10121c", "#191c2a", "#24283b", "#32374f", "#454b68"]
BRASS = ["#5a3c10", "#84591a", "#b17d28", "#dba83e", "#f7d877"]
WOOD = ["#2c1c12", "#432c1c", "#5e4029", "#7b5638", "#97704c"]
STEEL = ["#2c2f36", "#454a54", "#666d79", "#8f97a3", "#c3cad3"]


class Soldier(Folk):
    def lit(self):
        """All of it shines in the dark."""
        for face, w, h in self.sides():
            u, v, _, _ = self.box.faces()[face]
            self.glow[v:v + h, u:u + w] = self.skin[v:v + h, u:u + w]

    def paint_flame(self):
        for face, w, h in self.sides():
            y, x = np.mgrid[0:h, 0:w]
            t = np.full((h, w), 0.8) if face in ("top", "bottom") else 0.35 + 0.6 * (y + 0.5) / h
            self.fill(face, np.clip(t, 0, 0.99), FLAME)
        self.lit()

    def paint_wax(self):
        for face, w, h in self.sides():
            y, x = np.mgrid[0:h, 0:w]
            t = 0.74 + rival.LIGHT[face] * 0.5 - 0.3 * y / max(1, h - 1) + 0.05 * rival.noise(self.seed(face), h, w)
            self.fill(face, np.clip(t, 0, 0.99), WAX)
            if face not in ("top", "bottom"):
                for i in range(w):  # It has run down, and glows near the flame.
                    self.dot(face, i, 1 + rival.hash_of(f"{face}{i}") % 3, WAX[4])
                    self.dot(face, i, 0, "#ffe9a8", True)

    paint_wax_short = paint_wax
    paint_wax_stub = paint_wax

    def paint_grip(self):
        self.plate(LEATHER, 0.55, rim=False)

    def drips(self, *columns):
        """Wax on the face, so many pixels from the brow down."""
        for x, long_ in enumerate(columns):
            for y in range(long_):
                self.dot("front", x, 1 + y, WAX[3 if y < long_ - 1 else 4])

    def edge(self, rows, dark, bright):
        """A blade seen from its sides, with a bright edge below."""
        self.plate(STEEL, 0.5, rim=False)
        for face in ("left", "right"):
            _, _, w, h = self.box.faces()[face]
            for x in range(w):
                self.dot(face, x, h - 1, bright)
                self.dot(face, x, 0, dark)


class Candle(Soldier):
    def __init__(self):
        super().__init__("Candle")

    def paint_face(self):
        self.flesh(PALE, 0.62)
        for face in ("top", "back", "left", "right"):  # Cropped hair.
            _, _, w, h = self.box.faces()[face]
            for y in range(h if face == "top" else 5):
                for x in range(w):
                    near = face == "right" and x > 5 or face == "left" and x < 2
                    if not (near and y > 2):
                        self.dot(face, x, y, ["#3a2519", "#46301f"][(x * 3 + y) % 2])
        self.picture("front", {"b": "#3a2519", "k": "#14100e", "o": "#ffcf6a", "n": PALE[1], "m": "#7c4138", "s": PALE[1]},
                     "........", "........", ".bb..bb.", ".ko..ok.", "...nn...", "s..nn..s", "..mmmm..", "ss....ss")
        self.drips(0, 0, 0, 2, 3, 0, 0, 0)

    def paint_band(self):
        self.plate(LEATHER, 0.62, rim=False)
        self.empty("top", "bottom")

    def paint_socket(self):
        self.plate(BRASS, 0.5)

    def paint_tunic(self):
        self.cloth(BRICK, 0.52, folds=1.7)
        # A candle on the chest, big enough to be seen from afar.
        self.picture("front", {"f": FLAME[1], "y": FLAME[2], "w": WAX[3], "d": WAX[1]},
                     "...y....", "...yf...", "...f....", "...wd...", "...wd...", "...wd...", "..wwdd..", x=0, y=3)

    def paint_tunic_low(self):
        self.cloth(BRICK, 0.44, torn=1, folds=1.7)

    def paint_collar(self):
        self.cloth(CREAM, 0.6, folds=1.3)

    def paint_belt(self):
        self.plate(LEATHER, 0.5, rim=False)
        self.dot("front", 3, 0, BRASS[3])
        self.dot("front", 4, 0, BRASS[3])
        self.dot("front", 3, 1, BRASS[2])
        self.dot("front", 4, 1, BRASS[2])

    def paint_sleeve(self):
        self.cloth(BRICK, 0.5, folds=1.7)
        self.around(4, CREAM[3])

    def paint_forearm(self):
        self.cloth(CREAM, 0.55, folds=1.9)
        for face, w, h in self.sides():
            for x in range(w):
                for y in range(5, 7):
                    if face not in ("top",):
                        self.dot(face, x, y if face != "bottom" else y - 4, PALE[3 if (x + y) % 3 else 2])

    def paint_thigh(self):
        self.cloth(["#2a231d", "#3a3129", "#4d4236", "#625445", "#7a6a57"], 0.45, folds=1.3)

    def paint_shin(self):
        self.cloth(CREAM, 0.5, folds=0.2)
        for y in (1, 3):
            self.around(y, CREAM[1])
        self.around(4, LEATHER[3])
        self.around(5, LEATHER[1])

    def paint_cross(self):
        self.plate(BRASS, 0.6, rim=False)

    def paint_blade(self):
        self.edge(2, STEEL[2], STEEL[4])

    paint_point = paint_blade


class CandleArcher(Soldier):
    def __init__(self):
        super().__init__("CandleArcher")

    def paint_face(self):
        # Nothing but two eyes in the shade.
        for face, w, h in self.sides():
            self.fill(face, np.full((h, w), 0.2), ["#0b0d0a", "#141812", "#1f261c"])
        for x in (1, 4):
            self.dot("front", x, 3, "#ffdf8a", True)
        self.dot("front", 1, 4, "#a9782c", True)
        self.dot("front", 4, 4, "#a9782c", True)

    def paint_hood(self):
        self.cloth(MOSS, 0.6, folds=1.1)
        self.holes("front", ".......", ".......", "..ooo..", ".ooooo.", ".ooooo.", ".ooooo.", ".ooooo.", "..ooo..", ".......")
        for x, y in ((1, 2), (5, 2), (0, 3), (6, 3), (0, 4), (6, 4), (0, 5), (6, 5), (0, 6), (6, 6), (1, 7), (5, 7), (2, 1), (3, 1), (4, 1)):
            self.dot("front", x, y, MOSS[4])
        self.empty("bottom")

    def paint_peak(self):
        self.cloth(MOSS, 0.55, folds=1.1)

    def paint_cowl(self):
        self.cloth(MOSS, 0.66, folds=1.5)
        self.around(3, MOSS[4])

    def paint_cloak(self):
        self.cloth(MOSS, 0.5, folds=1.5)

    def paint_cloak_low(self):
        self.cloth(MOSS, 0.42, torn=4, folds=1.5)

    def paint_jerkin(self):
        self.plate(LEATHER, 0.45, rim=False)
        for i in range(12):  # The strap of the quiver.
            self.dot("front", i // 2, i, LEATHER[4])
        self.picture("front", {"w": WAX[3], "f": FLAME[2]}, "f", "w", "w", x=4, y=5)

    def paint_belt(self):
        self.plate(LEATHER, 0.6, rim=False)
        self.dot("front", 2, 0, BRASS[3])
        self.dot("front", 3, 0, BRASS[3])

    def paint_skirt(self):
        self.cloth(LEATHER, 0.45, torn=1, folds=1.3)

    def paint_quiver(self):
        self.plate(LEATHER, 0.62)

    def paint_feathers(self):
        self.plate(CREAM, 0.7, rim=False)
        for face, w, h in self.sides():
            for x in range(0, w, 2):
                for y in range(h):
                    self.dot(face, x, y, BRICK[3])

    def paint_sleeve(self):
        self.cloth(MOSS, 0.5, folds=1.6)

    def paint_forearm(self):
        self.plate(LEATHER, 0.62, rim=False)
        for y in (1, 3):
            self.around(y, LEATHER[1])
        self.around(5, PALE[2])
        self.around(6, PALE[1])

    def paint_thigh(self):
        self.cloth(["#1b1d18", "#272a22", "#35392f", "#454a3d"], 0.45, folds=1.3)

    def paint_shin(self):
        self.plate(LEATHER, 0.4, rim=False)

    def paint_bow_grip(self):
        self.plate(LEATHER, 0.6, rim=False)

    def paint_limb(self):
        self.plate(["#5e4029", "#7b5638", "#97704c", "#b88d62", "#d3ab7c"], 0.6, rim=False)

    paint_limb_end = paint_limb

    def paint_string(self):
        self.plate(CREAM, 0.8, rim=False)

    def paint_shaft(self):
        self.plate(CREAM, 0.6, rim=False)
        self.around(0, BRICK[3])
        self.around(1, BRICK[3])

    def paint_arrow_head(self):
        self.plate(STEEL, 0.7, rim=False)

    def paint_knife(self):
        self.edge(2, STEEL[2], STEEL[4])


class CandleSergeant(Soldier):
    def __init__(self):
        super().__init__("CandleSergeant")

    def paint_face(self):
        self.flesh(PALE, 0.5)
        for face in ("top", "back", "left", "right"):
            _, _, w, h = self.box.faces()[face]
            for y in range(h if face == "top" else 7):
                for x in range(w):
                    near = face == "right" and x > 5 or face == "left" and x < 2
                    if not (near and 2 < y < 5):
                        self.dot(face, x, y, ["#5b5450", "#6d6560"][(x * 3 + y) % 2])
        self.picture("front", {"b": "#8b827b", "k": "#14100e", "o": "#ffcf6a", "n": PALE[1], "r": "#8d5140"},
                     "........", "........", "bbb..bbb", ".ko..ok.", "r..nn...", ".r.nn...", "........", "........")
        self.drips(3, 0, 2, 0, 0, 0, 3, 0)

    def paint_beard(self):
        self.locks(["#4d4641", "#665d57", "#837971", "#a0968d", "#bdb3a9"], 0.62)
        for x in (2, 3, 4):
            self.dot("front", x, 1, "#3a2521")

    def paint_crown(self):
        self.plate(IRON, 0.58)
        self.empty("top", "bottom")
        for face in ("front", "back", "left", "right"):
            for x in range(0, 9, 2):
                self.clear(face, x, 0)
            for x in range(9):
                self.dot(face, x, 2, BRASS[2 + x % 2])

    def paint_coat(self):
        self.cloth(NAVY, 0.52, folds=1.2)
        for y in range(12):
            self.dot("back", 4, y, NAVY[1])
            self.dot("back", 5, y, BRASS[2])

    def paint_coat_low(self):
        self.cloth(NAVY, 0.45, torn=1, folds=1.2)
        for face in ("front", "back"):
            for x in range(10):
                self.dot(face, x, 7, BRASS[2 + x % 2])

    def paint_plate(self):
        self.plate(IRON, 0.62)
        self.picture("front", {"f": FLAME[2], "w": WAX[3], "b": BRASS[3]},
                     "........", "...f....", ".f.w..f.", ".w.w..w.", ".w.w..w.", ".bbbbbb.", x=0, y=0)

    def paint_collar(self):
        self.cloth(NAVY, 0.68, folds=1)
        self.around(2, BRASS[3])

    def paint_belt(self):
        self.plate(LEATHER, 0.55, rim=False)
        for x in (4, 5):
            for y in (0, 1):
                self.dot("front", x, y, BRASS[4 - y])

    def paint_sleeve(self):
        self.cloth(NAVY, 0.5, folds=1.5)

    def paint_pauldron(self):
        self.plate(IRON, 0.6)
        self.around(3, BRASS[2])

    def paint_forearm(self):
        self.plate(LEATHER, 0.55, rim=False)
        self.around(1, BRASS[2])
        self.around(4, BRASS[2])

    def paint_thigh(self):
        self.cloth(NAVY, 0.36, folds=1.3)

    def paint_boot(self):
        self.plate(LEATHER, 0.42, rim=False)
        self.around(0, LEATHER[4])
        self.boots()

    def paint_staff(self):
        self.plate(WOOD, 0.62, rim=False)

    def paint_ferrule(self):
        self.plate(BRASS, 0.6)

    paint_bell = paint_ferrule
    paint_bell_mouth = paint_ferrule

    def paint_bell_handle(self):
        self.plate(WOOD, 0.5, rim=False)


# Looking at them without the game: what CandleModel does with a pose.

def bend(p):
    out, drop = rival.turns(p, True)
    r, l = out["right_leg"][0], out["left_leg"][0]
    out["skirt_front"] = (min(-2, min(r, l) * 0.85), 0, 0)
    out["skirt_back"] = (max(3, max(r, l) * 0.8), 0, 0)
    out["weapon"] = p[12:15]
    return out, drop


STRIKE = re.compile(r'register\("(\w+)",(.*?)\);', re.S)


def poses():
    text = (rival.JAVA / "CandlePoses.java").read_text(encoding="utf8")
    out = {}
    for m in STRIKE.finditer(text):
        for kind, p in zip(("raised", "struck"), rival.POSE.findall(m[2])):
            out[f"{m[1]}_{kind}"] = p
    for m in re.finditer(r"BodyPose (\w+) =\s*(pose\(.*?\));", text, re.S):
        out[m[1].lower()] = rival.POSE.findall(m[2])[0]
    return {k: [float(n.strip().rstrip("F")) for n in v.split(",")] for k, v in out.items()}


def hidden(shape, name):
    out = set()
    if not name.startswith("candle_stub_raised"):
        out.add("stub")
    if shape == "CandleArcher":
        out |= {"arrow"} if not name.startswith("bow_raised") else set()
        out |= {"weapon"} if not name.startswith("archer_knife") else set()
    out |= {"belt_bell"} if name.startswith("sergeant_bell") else {"hand_bell"}
    return out


def draw(shape, painted, name, view, scale=6, size=(260, 330), every=None):
    whole = rival.read
    gone = hidden(shape, name)
    rival.read = lambda s: [j if j[0] not in gone else (*j[:4], []) for j in whole(s)]
    bows = name.startswith("bow_raised")

    def pulls(p):
        out, drop = bend(p)
        if bows:
            out["string_up"] = (28, 0, 0)
            out["string_low"] = (28, 0, 0)
        return out, drop

    try:
        return rival.look(shape, painted.skin, painted.glow, (every or poses())[name], *view, scale=scale, size=size, bend=pulls, low=0.66)
    finally:
        rival.read = whole


def sheet(shape, painted, names, path):
    every = poses()
    views = [(180, 8), (140, 12), (90, 4), (0, 12)]
    size = (260, 330)
    out = Image.new("RGB", (size[0] * len(views), size[1] * len(names)))
    for row, name in enumerate(names):
        for column, view in enumerate(views):
            out.paste(draw(shape, painted, name, view, size=size, every=every), (column * size[0], row * size[1]))
        ImageDraw.Draw(out).text((4, row * size[1] + 4), name, fill="white")
    out.save(path)


OWN = {"Candle": ("candle", "staggered"), "CandleArcher": ("archer", "bow"), "CandleSergeant": ("sergeant",)}


def main():
    people = {"Candle": Candle, "CandleArcher": CandleArcher, "CandleSergeant": CandleSergeant}
    if "pack" in sys.argv:
        for shape in people:
            rival.pack(shape)
    OUT.mkdir(parents=True, exist_ok=True)
    painted = {shape: kind() for shape, kind in people.items()}
    for shape, name in (("Candle", "candle"), ("CandleArcher", "candle_archer"), ("CandleSergeant", "candle_sergeant")):
        Image.fromarray(painted[shape].skin).save(OUT / f"{name}.png")
        Image.fromarray(painted[shape].glow).save(OUT / f"{name}_glow.png")
    if "look" in sys.argv:
        folder = Path(sys.argv[sys.argv.index("look") + 1])
        folder.mkdir(parents=True, exist_ok=True)
        names = list(poses())
        for shape in people:
            own = [n for n in names if n.startswith(OWN[shape])]
            for i in range(0, len(own), 4):
                sheet(shape, painted[shape], own[i:i + 4], folder / f"{shape}-{i // 4}.png")
        far = Image.new("RGB", (240, 90), rival.GROUND)
        for i, (shape, name) in enumerate((("Candle", "candle_ready"), ("CandleArcher", "archer_ready"), ("CandleSergeant", "sergeant_ready"))):
            far.paste(draw(shape, painted[shape], name, (170, 6), scale=1.4, size=(80, 90)), (i * 80, 0))
        far.resize((960, 360), Image.NEAREST).save(folder / "far.png")


if __name__ == "__main__":
    main()
