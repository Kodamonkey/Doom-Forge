"""Paints the Mould, the body of ash that trains at the Small Anvil, and the shadow that shows each step. Original pixel art.

Made with the tools of candle.py, and used in the same way: `python tools/art/mould.py` writes the textures; with `pack` it
first gives every box its place in the texture; with `look <folder>` it also draws the poses of MouldPoses.java.
"""

import re
import sys
from pathlib import Path

import numpy as np
from PIL import Image

import candle
import rival
from candle import Soldier
from rival import LIGHT, hash_of, noise

rival.JAVA = rival.ROOT / "src/main/java/dev/doomforge/lesson/client"
OUT = rival.OUT / "entity/lesson"

ASH = ["#3b3a3d", "#56555a", "#737177", "#918e93", "#b0acaf", "#cdc9c9"]
SOOT = ["#1f1e21", "#2e2c31", "#413f45", "#57545b"]
HEAT = ["#8a2d0c", "#d8601a", "#ffb04a", "#ffe6a0"]
ROPE = ["#4a3b27", "#6b5738", "#8c744c", "#ab9164"]


class Mould(Soldier):
    def __init__(self):
        super().__init__("Mould")

    def ash(self, base=0.55, palette=ASH):
        """Pressed by hand: blotches, and it crumbles at the lower edges."""
        for face, w, h in self.sides():
            y, x = np.mgrid[0:h, 0:w]
            t = base + LIGHT[face] + 0.07 * noise(self.seed(face), h, w, 2) + 0.03 * noise(self.seed(face) + 1, h, w, 0)
            self.fill(face, np.clip(t - 0.12 * y / max(1, h - 1), 0, 0.99), palette)

    def seams(self, face, *ways):
        """Cracks with fire inside, each a list of pixels from top to bottom."""
        for way in ways:
            for i, (x, y) in enumerate(way):
                self.dot(face, x, y, HEAT[1 if i in (0, len(way) - 1) else 2], True)

    def paint_trunk(self):
        self.ash(0.5)
        self.seams("front", [(5, 6), (5, 7), (4, 8), (4, 9)])
        self.seams("back", [(2, 5), (3, 6), (3, 7), (2, 8)])

    def paint_chest(self):
        self.ash(0.6)
        # The mark of a hand that pressed it.
        self.seams("front", [(2, 1), (3, 2), (3, 3), (4, 4)], [(4, 2), (5, 1)])
        self.seams("back", [(5, 0), (5, 1), (4, 2)])

    def paint_blank(self):
        self.ash(0.68)
        # Where the eyes would be, only a shade, and one seam down the middle.
        for x in (1, 2, 5, 6):
            self.dot("front", x, 4, ASH[2])
        self.seams("front", [(4, 3), (4, 4), (3, 5), (3, 6)])

    def paint_scalp(self):
        self.locks(SOOT, 0.62)
        self.holes("front", "........", "..oooo..", ".oooooo.", "oooooooo")
        for face in ("right", "left"):
            front = 7 if face == "right" else 0
            for x in range(3):
                self.clear(face, front - x if front else x, 3)
        self.empty("bottom")

    def paint_bun(self):
        self.locks(SOOT, 0.7)
        self.around(1, ROPE[2])

    def paint_rope(self):
        self.plate(ROPE, 0.6, rim=False)
        for face, w, h in self.sides():
            for x in range(w):
                for y in range(h):
                    if (x + y) % 3 == 0:
                        self.dot(face, x, y, ROPE[1])

    def paint_rag(self):
        self.cloth(["#2c292c", "#3e3a3d", "#524d50", "#676164"], 0.5, torn=2, folds=1.5)

    def paint_upper_arm(self):
        self.ash(0.58)
        self.seams("front", [(1, 1), (1, 2), (2, 3)])

    def paint_lower_arm(self):
        self.ash(0.52)
        for y in (1, 2):
            self.around(y, ROPE[1 + y % 2])
        for face, w, h in self.sides():
            if face == "bottom":
                continue
            for x in range(w):
                self.dot(face, x, h - 1, SOOT[2])

    def paint_thigh(self):
        self.ash(0.46)

    def paint_shin(self):
        self.ash(0.42)
        self.seams("front", [(1, 1), (2, 2), (2, 3)])
        self.around(5, SOOT[1])

    def paint_grip(self):
        self.plate(ROPE, 0.55, rim=False)

    def paint_cross(self):
        self.plate(SOOT, 0.7, rim=False)

    def paint_blade(self):
        """Ash too, and as long as a sword. Six strokes, and the fifth was never drawn."""
        self.plate(ASH, 0.5, rim=False)
        for face in ("left", "right"):
            _, _, w, h = self.box.faces()[face]
            for x in range(w):
                self.dot(face, x, h - 1, ASH[5])
            for i in range(6):
                x = 1 + i * 2
                x = x if face == "left" else w - 1 - x
                if i != 4:
                    self.dot(face, x, 0, HEAT[2], True)
                    self.dot(face, x, 1, HEAT[1], True)


# The boxes of a player, as Minecraft lays them out: where each begins in the texture, and how wide, high and deep it is.
BODY = [(0, 0, 8, 8, 8), (16, 16, 8, 12, 4), (40, 16, 4, 12, 4), (32, 48, 4, 12, 4), (0, 16, 4, 12, 4), (16, 48, 4, 12, 4)]


def shadow():
    """Whoever does each step first: a shade that lets light through, with its edges on fire."""
    skin = np.zeros((64, 64, 4), np.uint8)
    for part, (u, v, w, h, d) in enumerate(BODY):
        faces = [(u + d, v, w, d), (u + d + w, v, w, d), (u, v + d, d, h), (u + d, v + d, w, h), (u + d + w, v + d, d, h),
                 (u + 2 * d + w, v + d, w, h)]
        for face, (x0, y0, wide, high) in enumerate(faces):
            n = noise(part * 7 + face, high, wide, 1)
            for y in range(high):
                for x in range(wide):
                    rim = x in (0, wide - 1)
                    if rim and (x + y + part) % 3:
                        skin[y0 + y, x0 + x] = (*rival.rgb(HEAT[1]), 190)
                    else:
                        skin[y0 + y, x0 + x] = (*rival.rgb(SOOT[1 if n[y, x] > 0 else 0]), 150)
    return skin


def main():
    if "pack" in sys.argv:
        rival.pack("Mould")
    OUT.mkdir(parents=True, exist_ok=True)
    painted = Mould()
    Image.fromarray(painted.skin).save(OUT / "mould.png")
    Image.fromarray(painted.glow).save(OUT / "mould_glow.png")
    Image.fromarray(shadow()).save(OUT / "shadow.png")
    if "look" in sys.argv:
        folder = Path(sys.argv[sys.argv.index("look") + 1])
        folder.mkdir(parents=True, exist_ok=True)
        candle.poses = poses
        names = list(poses())
        for i in range(0, len(names), 4):
            candle.sheet("Mould", painted, names[i:i + 4], folder / f"mould-{i // 4}.png")


def poses():
    text = (rival.JAVA / "MouldPoses.java").read_text(encoding="utf8")
    out = {}
    for m in candle.STRIKE.finditer(text):
        for kind, p in zip(("raised", "struck"), rival.POSE.findall(m[2])):
            out[f"{m[1]}_{kind}"] = p
    for m in re.finditer(r"BodyPose (\w+) =\s*(pose\(.*?\));", text, re.S):
        out[m[1].lower()] = rival.POSE.findall(m[2])[0]
    return {k: [float(n.strip().rstrip("F")) for n in v.split(",")] for k, v in out.items()}


if __name__ == "__main__":
    main()
