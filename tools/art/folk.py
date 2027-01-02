"""Paints the skins of the neighbours: Zarza and Yesca. Original pixel art.

The shapes are read out of ZarzaShape.java and YescaShape.java with the tools of rival.py, and so is the way they are used:
`python tools/art/folk.py` writes the textures; with `pack` it first gives every box its place in the texture; with
`look <folder>` it also draws the poses of FolkPoses.java from several sides, without the game.
"""

import sys
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

import rival
from rival import EMBER, IRON, LEATHER, Painter, noise

rival.JAVA = rival.ROOT / "src/main/java/dev/doomforge/folk/client"
OUT = rival.OUT / "entity/folk"

TAN = ["#8a5a41", "#a8714f", "#c48a62", "#d9a276", "#e8b88c"]
BROWN = ["#5e3826", "#7a4a31", "#94603f", "#ab7550", "#c08a62"]
SOOT = ["#2b2220", "#40302a", "#5a4136"]
CHESTNUT = ["#24140f", "#371f15", "#4d2d1c", "#673f26", "#825334"]
AUBURN = ["#3a1a12", "#562717", "#74371e", "#8f4a28", "#a8623a"]
GREY = "#a79a92"
PLUM = ["#2c1c30", "#3f2843", "#553658", "#6b476d", "#835b83"]
MOSS = ["#1f2a1c", "#2d3c26", "#3e5232", "#52693f", "#6a8350"]
RED = ["#4e1016", "#74171d", "#9c2226", "#bf3a33", "#d95f4a"]
CANVAS = ["#5a4a30", "#75613f", "#917a50", "#ab9365", "#c4ad7e"]
BLANKET = ["#23384a", "#31506a", "#43688a", "#5d86a6", "#7fa5bf"]
HIDE = ["#3a241a", "#523324", "#6e4731", "#8a5d40", "#a57652"]
LINEN = ["#6d6352", "#8b8069", "#a99d82", "#c4b99c", "#d9d0b6"]
OCHRE = ["#7a4d14", "#a06a1c", "#c48a2a", "#dda945", "#edc76e"]
WOOD = ["#3a2618", "#523723", "#6d4b30", "#886140", "#a07a54"]
FLAME = ["#a83a12", "#e8842a", "#ffc25c", "#fff0b4"]


class Folk(Painter):
    def clear(self, face, x, y):
        u, v, w, h = self.box.faces()[face]
        if 0 <= x < w and 0 <= y < h:
            self.skin[v + y, u + x] = 0

    def empty(self, *faces):
        for face in faces:
            u, v, w, h = self.box.faces()[face]
            self.skin[v:v + h, u:u + w] = 0

    def around(self, y, colour):
        for face, w, h in self.sides():
            if face not in ("top", "bottom"):
                for x in range(w):
                    self.dot(face, x, y, colour)

    def picture(self, face, colours, *rows, x=0, y=0):
        """A drawing: a letter for each colour, and a dot for what is left as it is."""
        for j, row in enumerate(rows):
            for i, c in enumerate(row):
                if c != ".":
                    self.dot(face, x + i, y + j, colours[c])

    def flesh(self, palette, base=0.6):
        for face, w, h in self.sides():
            y, x = np.mgrid[0:h, 0:w]
            t = base + rival.LIGHT[face] * 0.7 + 0.03 * noise(self.seed(face), h, w) - 0.12 * y / max(1, h - 1)
            self.fill(face, np.clip(t, 0, 0.99), palette)

    def locks(self, palette, base=0.5):
        """Hair, combed downwards."""
        for face, w, h in self.sides():
            y, x = np.mgrid[0:h, 0:w]
            lines = noise(self.seed(face), 1, w, 0) * 0.1 if face not in ("top", "bottom") else 0.08 * noise(self.seed(face), h, w)
            self.fill(face, np.clip(base + rival.LIGHT[face] * 0.8 + lines - 0.12 * y / max(1, h - 1), 0, 0.99), palette)

    def holes(self, face, *rows):
        """Everything marked is left without hair."""
        for y, row in enumerate(rows):
            for x, c in enumerate(row):
                if c == "o":
                    self.clear(face, x, y)

    def boots(self, sole=1):
        for face, w, h in self.sides():
            if face not in ("top", "bottom"):
                for x in range(w):
                    self.dot(face, x, h - sole, LEATHER[0])


class Zarza(Folk):
    def __init__(self):
        super().__init__("Zarza")

    def paint_face(self):
        self.flesh(TAN, 0.68)
        self.picture("front", {"b": CHESTNUT[1], "w": "#efe6da", "g": "#4f7a3c", "n": TAN[1], "f": TAN[1], "m": "#8a3f33", "s": TAN[0]},
                     "........",
                     "........",
                     ".bb..bb.",
                     ".wg..gw.",
                     "..f..f..",
                     ".f.nn.f.",
                     "...mmmm.",
                     "........")

    def paint_hair(self):
        self.locks(CHESTNUT, 0.52)
        # Combed to one side and away from the face.
        self.holes("front", "........", "...ooo..", ".oooooo.", ".oooooo.", ".oooooo.", ".oooooo.", "oooooooo", "oooooooo")
        for face in ("right", "left"):
            front = 7 if face == "right" else 0
            # The lock of the temple stays joined to the one in front: from the side it was a loose line.
            for y in range(5, 8):
                for x in range(1 if y == 5 else 0, 3):
                    self.clear(face, front - x if front else x, y)
            for x in range(8):
                self.clear(face, x, 7)
        for x in range(8):
            self.clear("back", x, 7)
        self.empty("bottom")
        # A green band round the head.
        self.around(1, MOSS[4])
        self.around(2, MOSS[2])
        for x in range(1, 7):
            self.clear("front", x, 2)

    def paint_leaf(self):
        self.plate(MOSS, 0.75, rim=False)
        self.empty("top", "bottom", "front", "back")
        for face in ("left", "right"):
            for y, keep in enumerate((".x.", "xxx", "xxx", "xx.", ".x.")):
                for x, c in enumerate(keep):
                    if c == ".":
                        self.clear(face, x, y)
            for y in range(5):
                if y in (1, 2, 3):
                    self.dot(face, 1, y, MOSS[2])

    def paint_braid(self):
        self.locks(CHESTNUT, 0.62)
        for face, w, h in self.sides():
            if face in ("top", "bottom"):
                continue
            for y in range(h):
                self.dot(face, y % 2, y, CHESTNUT[4])
                if y % 3 == 2:
                    self.dot(face, 1 - y % 2, y, CHESTNUT[1])
            self.dot(face, 0, h - 3, RED[3])
            self.dot(face, 1, h - 3, RED[2])

    def paint_scarf(self):
        self.cloth(RED, 0.6, folds=1.4)
        for face, w, h in self.sides():
            if face not in ("top", "bottom"):
                for x in range(w):
                    if (x + 1) % 4 < 2:
                        self.dot(face, x, 1, RED[1])

    def paint_scarf_end(self):
        self.cloth(RED, 0.6, torn=2, folds=1.6)
        for face in ("front", "back"):
            for x in range(3):
                self.dot(face, x, 4, OCHRE[2])

    def paint_chest(self):
        self.cloth(PLUM, 0.55, folds=1.2)
        # A shirt under the tunic, and the straps of the pack over it.
        self.picture("front", {"l": LINEN[3], "k": LINEN[1], "p": PLUM[0]}, "...l...", "..plp..", "...k...", "...p...", "...k...")
        for y in range(12):
            for face, xs in (("front", (0, 1, 5, 6)), ("back", (0, 1, 5, 6))):
                for x in xs:
                    self.dot(face, x, y, HIDE[3 if x in (1, 5) else 1])
        self.dot("front", 1, 5, IRON[6])
        self.dot("front", 5, 5, IRON[6])
        self.dot("front", 1, 6, IRON[4])
        self.dot("front", 5, 6, IRON[4])

    def paint_belt(self):
        self.plate(HIDE, 0.5, rim=False)
        self.picture("front", {"b": OCHRE[3], "d": OCHRE[1]}, "..bdb..", "..bbb..")

    def paint_purse(self):
        self.plate(HIDE, 0.55)
        self.dot("right", 1, 1, OCHRE[3])

    def paint_tunic_front(self):
        self.cloth(PLUM, 0.5, folds=1.2)
        for face, w, h in self.sides():
            if face not in ("top", "bottom"):
                for x in range(w):
                    self.dot(face, x, h - 1, MOSS[3 if x % 2 else 2])
        for y in range(1, 5):
            self.dot("front", 3, y, PLUM[0])

    paint_tunic_back = paint_tunic_front

    def paint_sleeve(self):
        self.cloth(PLUM, 0.6, folds=1.2)
        self.around(5, PLUM[0])

    def paint_forearm(self):
        self.flesh(TAN, 0.64)
        # Wrapped up to the hand.
        for y in range(5):
            self.around(y, LINEN[(3, 2, 1)[y % 3]])

    def paint_apple(self):
        self.plate(RED, 0.72, rim=False)
        self.dot("top", 1, 1, WOOD[1])
        self.dot("top", 2, 1, MOSS[3])
        self.dot("front", 0, 0, RED[4])

    def paint_thigh(self):
        self.cloth(MOSS, 0.42, folds=1.1)

    def paint_shin(self):
        self.cloth(MOSS, 0.38, folds=1.1)

    def paint_boot(self):
        self.plate(HIDE, 0.46, rim=False)
        self.around(0, HIDE[4])
        self.boots()
        self.dot("front", 1, 1, LINEN[2])
        self.dot("front", 2, 2, LINEN[2])

    def paint_toe(self):
        self.plate(HIDE, 0.46, rim=False)
        self.boots()

    def paint_bag(self):
        self.cloth(CANVAS, 0.56, folds=0.9)
        for face, xs in (("back", (1, 6)), ("front", (1, 6))):
            for x in xs:
                for y in range(11):
                    self.dot(face, x, y, HIDE[2])
        # A patch, sewn on by somebody who was in a hurry.
        for face, x0 in (("right", 1), ("left", 1)):
            self.picture(face, {"g": MOSS[3], "h": MOSS[2], "s": LINEN[4]}, "sgs", "ghg", "sgs", x=x0, y=6)

    def paint_flap(self):
        self.plate(HIDE, 0.6)
        for x in (1, 6):
            self.dot("back", x, 2, OCHRE[3])
            self.dot("back", x, 3, OCHRE[1])

    def paint_pocket(self):
        self.plate(CANVAS, 0.66)
        for x in range(6):
            self.dot("back", x, 1, CANVAS[1])
        self.dot("back", 3, 2, OCHRE[3])

    def paint_roll(self):
        self.cloth(BLANKET, 0.6, folds=0.4)
        for face, w, h in self.sides():
            if w == 12:
                for y in range(h):
                    for x in (2, 9):
                        self.dot(face, x, y, HIDE[1])
                    for x in (4, 7):
                        self.dot(face, x, y, LINEN[3])
        for face in ("left", "right"):  # Its rolled end.
            self.picture(face, {"a": BLANKET[1], "b": BLANKET[4]}, "bbbb", "baab", "babb", "bbbb")

    def paint_staff(self):
        self.plate(WOOD, 0.6, rim=False)
        for y in range(1, 26, 5):
            self.around(y, WOOD[1])
        self.around(0, WOOD[4])

    def paint_ribbon(self):
        for face, w, h in self.sides():
            if face in ("front", "back"):
                self.cloth(RED, 0.7, folds=1.1, only=(face,))
                self.clear(face, 0 if face == "front" else 2, 1)

    def paint_lantern(self):
        self.plate(IRON, 0.45, rim=False)
        for face in ("front", "back", "left", "right"):
            for x in range(3):
                for y in (1, 2):
                    self.dot(face, x, y, FLAME[2 if x == 1 else 1], True)
            self.dot(face, 1, 2, FLAME[3], True)

    def paint_ring(self):
        self.plate(IRON, 0.7, rim=False)


class Yesca(Folk):
    def __init__(self):
        super().__init__("Yesca")

    def paint_face(self):
        self.flesh(BROWN, 0.66)
        self.picture("front", {"b": AUBURN[0], "w": "#efe6da", "a": "#c46a1c", "n": BROWN[1], "s": SOOT[2], "m": "#6d2c24", "t": "#f2ead8", "l": BROWN[1]},
                     "........",
                     "........",
                     "bbb..bbb",
                     ".wa..aw.",
                     "l......l",
                     ".ssnn...",
                     ".smttm..",
                     "...mm...")

    def paint_hair(self):
        self.locks(AUBURN, 0.6)
        self.holes("front", "........", "..oooo..", ".oooooo.", "oooooooo", "oooooooo", "oooooooo", "oooooooo", "oooooooo")
        for face in ("right", "left"):
            front = 7 if face == "right" else 0
            for y in range(8):
                for x in range(8):
                    from_front = front - x if front else x
                    if y > 2 + from_front // 2 + (1 if from_front > 1 else 0) or y > 5:
                        self.clear(face, x, y)
        for x in range(8):
            self.clear("back", x, 6)
            self.clear("back", x, 7)
        self.empty("bottom")
        # Grey at the temples, and the strap of the goggles.
        for face in ("right", "left"):
            front = 7 if face == "right" else 0
            for y in (2, 3):
                self.dot(face, front - 1 if front else 1, y, GREY)
        self.dot("front", 1, 1, GREY)
        self.around(1, LEATHER[2])

    def paint_lens(self):
        self.plate(["#4a3514", "#6e5220", "#94722f", "#b8924a"], 0.6, rim=False)
        for x, y, c in ((0, 0, "#dfe9ee"), (1, 0, "#e0a04a"), (1, 1, "#b06a24"), (0, 1, "#b06a24")):
            self.dot("front", x, y, c)

    def paint_bun(self):
        self.locks(AUBURN, 0.62)
        for face, w, h in self.sides():
            for x in range(w):
                if (x * 7 + h) % 3 == 0 and face not in ("top", "bottom"):
                    self.dot(face, x, 1, AUBURN[1])
        self.dot("back", 1, 2, GREY)
        self.dot("left", 2, 1, GREY)

    def paint_tuft(self):
        """Its tips are embers."""
        self.locks(AUBURN, 0.7)
        for face, w, h in self.sides():
            if face == "bottom":
                continue
            for x in range(w):
                if face == "top":
                    for y in range(h):
                        self.dot(face, x, y, FLAME[1 if (x + y) % 2 else 2], True)
                    continue
                self.dot(face, x, 0, FLAME[2 if x % 2 else 1], True)
                if x % 2 == 0:
                    self.dot(face, x, 1, FLAME[0], True)

    def paint_kerchief(self):
        self.cloth(OCHRE, 0.62, folds=1.3)
        self.dot("front", 3, 1, OCHRE[0])

    def paint_chest(self):
        self.cloth(LINEN, 0.5, folds=1)
        for y in range(12):  # The apron is tied behind.
            self.dot("back", max(0, 4 - y // 2), y, HIDE[1])
            self.dot("back", min(8, 4 + y // 2), y, HIDE[1])
        for y in range(3):
            self.dot("front", 1, y, HIDE[1])
            self.dot("front", 7, y, HIDE[1])

    def paint_apron(self):
        self.plate(HIDE, 0.5)
        self.stains(7, 9)
        self.picture("front", {"d": HIDE[0], "l": HIDE[4]}, "lllll", "d...d", "d...d", "ddddd", x=1, y=4)

    def stains(self, w, h):
        for i in range(w * h // 9):
            x, y = rival.hash_of(f"{self.box.name}{i}") % w, rival.hash_of(f"{i}{self.box.name}y") % h
            self.dot("front", x, y, HIDE[0] if i % 3 else SOOT[0])

    def paint_apron_low(self):
        self.plate(HIDE, 0.46)
        self.stains(9, 8)
        for x in (1, 5, 6):  # Burnt by what falls.
            self.dot("front", x, 7, SOOT[0])
        self.dot("front", 5, 6, SOOT[1])

    def paint_skirt(self):
        self.cloth(LINEN, 0.42, folds=1)

    def paint_belt(self):
        self.plate(LEATHER, 0.55, rim=False)
        self.picture("front", {"b": IRON[6], "d": IRON[3]}, "...bdb...", "...bbb...")

    def paint_tinderbox(self):
        self.plate(IRON, 0.5)
        self.dot("front", 1, 1, FLAME[2], True)
        self.dot("front", 0, 1, FLAME[0], True)
        self.dot("front", 2, 1, FLAME[0], True)

    def paint_sleeve(self):
        self.cloth(LINEN, 0.6, folds=1)
        self.around(3, LINEN[4])
        self.around(4, LINEN[1])

    def paint_forearm(self):
        self.flesh(BROWN, 0.62)
        for face, w, h in self.sides():
            if face in ("top", "bottom"):
                continue
            for x in range(w):  # Soot up to the wrist, and a burn.
                for y in range(4 + (x + len(face)) % 2, h):
                    self.dot(face, x, y, SOOT[2 if y < 6 else 1])
        self.dot("right", 1, 2, "#c98a78")
        self.dot("right", 2, 2, "#c98a78")

    def paint_glove(self):
        self.plate(["#4a2f16", "#6b4722", "#8d6230", "#ab7d43", "#c69a5c"], 0.58, rim=False)
        self.around(6, SOOT[0])
        self.around(5, "#4a2f16")

    def paint_cuff(self):
        self.plate(["#4a2f16", "#6b4722", "#8d6230", "#ab7d43", "#c69a5c"], 0.72, rim=False)

    def paint_handle(self):
        self.plate(WOOD, 0.6, rim=False)

    def paint_hammer(self):
        self.plate(IRON, 0.62)
        for face in ("front", "back", "left", "right"):
            for x in range(3):
                self.dot(face, x, 0, IRON[7])
                self.dot(face, x, 4, IRON[6])

    def paint_tongs(self):
        self.plate(IRON, 0.5, rim=False)
        for y in range(10):
            if y < 7:
                self.dot("top", 0 if y % 6 else 1, y, IRON[1])

    def paint_iron(self):
        for face, w, h in self.sides():
            y, x = np.mgrid[0:h, 0:w]
            self.fill(face, np.clip(0.72 + 0.18 * noise(self.seed(face), h, w), 0, 0.99), FLAME)
            u, v, _, _ = self.box.faces()[face]
            self.glow[v:v + h, u:u + w] = self.skin[v:v + h, u:u + w]

    def paint_bread(self):
        self.plate(OCHRE, 0.55, rim=False)
        for y in range(0, 5, 2):
            for x in range(3):
                self.dot("top", x, y, OCHRE[4])

    def paint_thigh(self):
        self.cloth(IRON[1:6], 0.45, folds=1.1)

    def paint_shin(self):
        self.cloth(IRON[1:6], 0.4, folds=1.1)

    def paint_boot(self):
        self.plate(LEATHER, 0.5, rim=False)
        self.around(0, LEATHER[4])
        self.boots()

    def paint_toe(self):
        self.plate(IRON, 0.5, rim=False)
        self.boots()


# Looking at them without the game: what FolkModel does with a pose.

def bend(p):
    out, drop = rival.turns(p, True)
    r, l = out["right_leg"][0], out["left_leg"][0]
    lean = out["torso"][0]
    out["skirt_front"] = (min(-2, min(r, l) * 0.85), 0, 0)
    out["skirt_back"] = (max(3, max(r, l) * 0.8, drop * 8), 0, 0)
    out["tool"] = p[12:15]
    out["tongs"] = (-(lean + out["left_arm"][0] + out["left_forearm"][0]), -out["left_arm"][1], 0)
    for name in ("scarf_end", "braid"):
        out[name] = (min(0, -lean), 0, 0)
    out["lantern"] = (-lean, 0, 0)
    return out, drop


FORGE = ("yesca_low", "yesca_high", "yesca_hit", "yesca_bounce", "yesca_inspect", "yesca_inspect_again", "yesca_chokes")
HANDS_FREE = ("sits", "gives_hand", "turns_back", "holds_food", "bites", "waves", "wary", "yesca_fans", "yesca_fans_back", "looks_left", "looks_right")


def hidden(name):
    out = {"food", "tongs", "ground_pack", "ground_flap", "belt_hammer"}
    if name in FORGE:
        out -= {"tongs"}
    if name == "sits":
        out = out | {"tool"}
    elif name in HANDS_FREE:
        out = out - {"belt_hammer"} | {"tool"}
    if name in ("holds_food", "bites"):
        out -= {"food"}
    if name in ("zarza_digs", "zarza_digs_again", "zarza_ties"):
        out = out - {"ground_pack", "ground_flap"} | {"pack", "staff", "lantern"}
    return out


def sheet(shape, painted, names, path):
    every = rival.poses("FolkPoses")
    views = [(180, 8), (140, 12), (90, 4), (0, 12)]
    size = (230, 290)
    out = Image.new("RGB", (size[0] * len(views), size[1] * len(names)))
    whole = rival.read
    for row, name in enumerate(names):
        gone = hidden(name)
        rival.read = lambda s: [j if j[0] not in gone else (*j[:4], []) for j in whole(s)]
        for column, view in enumerate(views):
            out.paste(rival.look(shape, painted.skin, painted.glow, every[name], *view, scale=6, size=size, bend=bend, low=0.64),
                      (column * size[0], row * size[1]))
        ImageDraw.Draw(out).text((4, row * size[1] + 4), name, fill="white")
    rival.read = whole
    out.save(path)


def main():
    if "pack" in sys.argv:
        rival.pack("Zarza")
        rival.pack("Yesca")
    OUT.mkdir(parents=True, exist_ok=True)
    people = {"Zarza": Zarza(), "Yesca": Yesca()}
    for name, painted in people.items():
        Image.fromarray(painted.skin).save(OUT / f"{name.lower()}.png")
        Image.fromarray(painted.glow).save(OUT / f"{name.lower()}_glow.png")
    if "look" in sys.argv:
        folder = Path(sys.argv[sys.argv.index("look") + 1])
        folder.mkdir(parents=True, exist_ok=True)
        names = list(rival.poses("FolkPoses"))
        for shape, painted in people.items():
            other = "yesca" if shape == "Zarza" else "zarza"
            own = [n for n in names if not n.startswith(other)]
            for i in range(0, len(own), 4):
                sheet(shape, painted, own[i:i + 4], folder / f"{shape.lower()}-{i // 4}.png")


if __name__ == "__main__":
    main()
