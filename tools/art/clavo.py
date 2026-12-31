"""Paints the skin of Clavo. Original pixel art.

His shape is read out of ClavoShape.java with the tools of rival.py, and so is the way he is used: `python tools/art/clavo.py` writes
the textures; with `pack` it first gives every box its place in the texture; with `look <folder>` it also draws the poses of
ClavoPoses.java from several sides, and him beside the other knights as small as they are seen from 12 blocks away.
"""

import sys
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

import rival
from folk import Folk
from rival import LEATHER

rival.JAVA = rival.ROOT / "src/main/java/dev/doomforge/rival/client"  # folk.py has pointed it at its own.
OUT = rival.OUT / "rival"

STEEL = ["#4b5566", "#69758a", "#8b98ad", "#afbccd", "#d2dce6", "#f2f7fb"]
BLUE = ["#132a5c", "#1c3d84", "#2853ac", "#3a6dcc", "#6393e4"]
GOLD = ["#8a5a10", "#b67d17", "#dea424", "#f5c63e", "#ffe486"]
RED = ["#5a0f16", "#861820", "#b4252b", "#d84238", "#ef6a52"]
CREAM = ["#8f8468", "#b3a786", "#d3c8a6", "#ebe2c6", "#faf5e4"]
SKIN = ["#a4654a", "#c17f5e", "#d99a76", "#ebb491", "#f6cbab"]
GINGER = ["#6e2c0c", "#983f10", "#c25a19", "#df7a2c", "#f49c4c"]


class Clavo(Folk):
    def __init__(self):
        super().__init__("Clavo")

    def halves(self, right, left, base=0.55, faces=("front", "back", "top", "bottom")):
        """Quartered as a coat of arms: one colour on each side of the middle."""
        for face, w, h in self.sides():
            if face not in faces:
                continue
            for y in range(h):
                for x in range(w):
                    his_right = x < w / 2 if face != "back" else x >= w / 2
                    ramp = right if his_right else left
                    t = base + rival.LIGHT[face] - 0.12 * y / h + (0.08 if (x + y) % 5 == 0 else 0)
                    self.dot(face, x, y, ramp[int(np.clip(t * len(ramp), 0, len(ramp) - 1))])

    def paint_belt(self):
        self.plate(LEATHER, 0.62, rim=False)

    def paint_buckle(self):
        self.plate(GOLD, 0.7)
        self.dot("front", 1, 1, LEATHER[1])

    def paint_flap_blue(self):
        self.cloth(BLUE, 0.55, torn=1, folds=1.3)
        self.dot("front", 1, 2, GOLD[3])
        self.dot("front", 2, 3, GOLD[2])

    def paint_flap_gold(self):
        self.cloth(GOLD, 0.6, torn=1, folds=1.3)

    def paint_skirt(self):
        self.cloth(BLUE, 0.5, torn=1, folds=1.3)

    def paint_scabbard(self):
        self.plate(LEATHER, 0.66, rim=False)
        for face in ("left", "right"):
            for x in (0, 1, 11, 12):
                for y in range(4):
                    self.dot(face, x, y, GOLD[3 if y < 2 else 1])

    def paint_cross(self):
        self.plate(GOLD, 0.62, rim=False)

    def paint_grip(self):
        for face, w, h in self.sides():
            y, x = np.mgrid[0:h, 0:w]
            self.fill(face, np.where((x + y) % 2 == 0, 0.8, 0.4), RED)

    paint_grip_short = paint_grip

    def paint_pommel(self):
        self.plate(GOLD, 0.75, rim=False)

    def paint_tabard(self):
        self.cloth(BLUE, 0.55, folds=1.2, only=("right",))
        self.cloth(GOLD, 0.6, folds=1.2, only=("left",))
        self.halves(BLUE, GOLD)

    def paint_paunch(self):
        self.halves(BLUE, GOLD, 0.68)
        self.cloth(BLUE, 0.6, only=("right",))
        self.cloth(GOLD, 0.65, only=("left",))
        # His coat of arms: a nail, head up. Embroidered by himself.
        self.picture("front", {"w": CREAM[4], "g": CREAM[2]}, ".wwwww.", "...w...", "...w...", "...g...", "...w...")

    def paint_chest(self):
        self.plate(STEEL, 0.62)
        for x in (1, 7):
            self.dot("front", x, 1, GOLD[3])

    def paint_ruff(self):
        for face, w, h in self.sides():
            y, x = np.mgrid[0:h, 0:w]
            self.fill(face, np.where(x % 2 == 0, 0.9, 0.5) + rival.LIGHT[face] * 0.6, CREAM)

    def paint_cape(self):
        self.cloth(RED, 0.6, folds=1.5)

    def paint_cape_low(self):
        """He is told that it used to be longer."""
        self.cloth(RED, 0.5, torn=2, folds=1.5)
        self.picture("back", {"p": GOLD[2], "o": GOLD[4]}, "pop", "opo", x=5, y=0)

    def paint_face(self):
        self.flesh(SKIN, 0.68)
        for face in ("back", "left", "right"):
            _, _, w, h = self.box.faces()[face]
            for y in range(6):
                for x in range(w):
                    if not (face == "right" and x > 4 or face == "left" and x < 2):
                        self.dot(face, x, y, GINGER[1 + (x + y) % 2])
        self.picture("front", {"b": GINGER[1], "w": "#fffaf0", "k": "#1c2a3a", "r": SKIN[1], "m": "#7b3030", "s": SKIN[1]},
                     ".......", "bb..bbb", "ww..ww.", "wk..wk.", "r.....r", "..mmm..", "..sss..")

    def paint_nose(self):
        self.flesh(["#b7604a", "#cc7459", "#e08a6b", "#f0a384"], 0.7)

    def paint_whisker(self):
        self.locks(GINGER, 0.66)

    def paint_curl(self):
        self.locks(GINGER, 0.8)

    def paint_bucket(self):
        self.plate(STEEL, 0.6)
        # A slit, a row of holes for the air, a dent and a rivet that holds nothing.
        for x in range(1, 8):
            self.dot("front", x, 4, "#0c0f16")
            self.dot("front", x, 5, "#0c0f16")
        for x, y, c in ((2, 4, "#fffaf0"), (3, 4, "#2c4a6c"), (6, 4, "#fffaf0"), (7, 4, "#2c4a6c"), (2, 5, "#c9c2b4"), (6, 5, "#c9c2b4")):
            self.dot("front", x, y, c)  # Two eyes that look where they like.
        for y in range(7):
            self.dot("front", 4, y, GOLD[3 if y < 4 else 2])
        for x in (1, 2, 6, 7):
            self.dot("front", x, 2, STEEL[1])
        self.picture("left", {"d": STEEL[0], "l": STEEL[5]}, "dd.", "dld", ".ll", x=3, y=1)
        self.around(0, STEEL[5])

    def paint_rim(self):
        self.plate(GOLD, 0.66, rim=False)

    def paint_lid(self):
        self.plate(GOLD, 0.6)

    def paint_plume(self):
        self.locks(RED, 0.66)
        for face in ("left", "right"):
            for y in range(0, 7, 2):
                self.dot(face, 0 if face == "right" else 2, y, RED[4])

    paint_plume_tip = paint_plume

    def paint_sleeve_gold(self):
        self.cloth(GOLD, 0.6, folds=2)

    def paint_sleeve_blue(self):
        self.cloth(BLUE, 0.58, folds=2)

    def paint_globe(self):
        """The big shoulder: polished until it is a mirror."""
        self.plate(STEEL, 0.7)
        for face in ("front", "right", "back", "left"):
            self.picture(face, {"w": "#ffffff", "l": STEEL[5]}, "ww.", "wl.", x=1, y=1)
            self.dot(face, 6, 5, STEEL[4])
        for face in ("front", "right", "back"):
            _, _, w, h = self.box.faces()[face]
            for x in range(w):
                self.dot(face, x, h - 1, GOLD[3])

    def paint_cap(self):
        self.plate(STEEL, 0.4)

    def paint_forearm(self):
        self.cloth(CREAM, 0.6, folds=2)

    def paint_glove(self):
        self.plate(LEATHER, 0.72, rim=False)
        self.around(0, GOLD[2])

    def hose(self, palette):
        for face, w, h in self.sides():
            for y in range(h):
                for x in range(w):
                    self.dot(face, x, y, palette[3 if (y // 2) % 2 else 2] if face != "back" else palette[2 if (y // 2) % 2 else 1])

    def paint_hose_blue(self):
        self.hose(BLUE)

    def paint_hose_gold(self):
        self.hose(GOLD)

    paint_shin_blue = paint_hose_blue
    paint_shin_gold = paint_hose_gold

    def paint_kneecap(self):
        self.plate(STEEL, 0.62)

    def paint_boot(self):
        self.plate(LEATHER, 0.6)
        self.boots()

    def paint_blade(self):
        self.plate(STEEL, 0.62, rim=False)
        for face in ("left", "right"):
            _, _, w, h = self.box.faces()[face]
            for x in range(w):
                self.dot(face, x, 0, STEEL[5])
                self.dot(face, x, 2, STEEL[1])
                self.dot(face, x, h - 1, "#ffffff")

    def paint_tip(self):
        self.paint_blade()
        for face in ("left", "right"):
            u, v, w, h = self.box.faces()[face]
            for x in range(w):
                at = x if face == "left" else w - 1 - x  # 0 is the point
                for y in range(h):
                    if y not in [(2, 3), (1, 2, 3), (1, 2, 3, 4), (0, 1, 2, 3, 4)][at]:
                        self.skin[v + y, u + x] = 0
        self.empty("front", "top", "bottom")


def draw(skin, glow, every, name, view, **more):
    drawn = name not in ("idle", "drawing")
    whole = rival.read
    gone = "sheathed" if drawn else "sword"
    rival.read = lambda s: [j if j[0] != gone else (*j[:4], []) for j in whole(s)]
    try:
        return rival.look("Clavo", skin, glow, every[name], *view, bend=lambda p: rival.turns(p, True), **more)
    finally:
        rival.read = whole


def main():
    if "pack" in sys.argv:
        rival.pack("Clavo")
    clavo = Clavo()
    Image.fromarray(clavo.skin).save(OUT / "clavo.png")
    Image.fromarray(clavo.glow).save(OUT / "clavo_glow.png")
    if "look" in sys.argv:
        folder = Path(sys.argv[sys.argv.index("look") + 1])
        folder.mkdir(parents=True, exist_ok=True)
        every = rival.poses("ClavoPoses")
        views = [(180, 8), (140, 12), (90, 4), (0, 12)]
        names = list(every)
        for i in range(0, len(names), 5):
            part = names[i:i + 5]
            out = Image.new("RGB", (260 * len(views), 290 * len(part)))
            for row, name in enumerate(part):
                for column, view in enumerate(views):
                    out.paste(draw(clavo.skin, clavo.glow, every, name, view, size=(260, 290)), (column * 260, row * 290))
                ImageDraw.Draw(out).text((4, row * 290 + 4), name, fill="white")
            out.save(folder / f"clavo-{i // 5}.png")
        far = Image.new("RGB", (240, 90), rival.GROUND)
        knight = rival.Knight()
        far.paste(draw(clavo.skin, clavo.glow, every, "ready", (170, 6), scale=1.4, size=(80, 90)), (0, 0))
        far.paste(rival.look("Knight", knight.skin, knight.glow, rival.poses()["knight_ready"], 170, 6, scale=1.4, size=(80, 90)), (80, 0))
        arcanist = rival.Arcanist()
        far.paste(rival.look("Arcanist", arcanist.skin, arcanist.glow, rival.poses()["arcanist_ready"], 170, 6, scale=1.4, size=(80, 90)), (160, 0))
        far.resize((960, 360), Image.NEAREST).save(folder / "far.png")


if __name__ == "__main__":
    main()
