"""Draws the weapons of the guardians and what the HUD shows of the Arcane Edge, and writes the models of the weapons.
Needs Python 3 and Pillow; run `python tools/art/arms.py` from the project folder.

The weapons are 32x32, with the grip in the lower left corner. Each one is worked out along its blade: ``u`` goes from the
pommel, 0, to the upper right corner, 62, and ``v`` across it, negative on the side of the light. What burns goes also in
a texture of its own, "<name>_glow", which the model draws unlit on top.
"""
import json
from pathlib import Path

from PIL import Image

ASSETS = Path(__file__).resolve().parents[2] / "src/main/resources/assets/doomforge"

PALETTE = {
    # Dark iron, from the outline to the shine.
    "0": "0f0d14", "1": "1d1a24", "2": "2f2b38", "3": "474252", "4": "676173", "5": "8f8a9c", "6": "bdb9c6", "7": "ecebf0",
    # Old gold of an oath, and the ember.
    "h": "4a2a10", "i": "8a5a1e", "j": "cf9a3a", "J": "ffe08a",
    "q": "6b1f0c", "r": "b8400f", "s": "f0791c", "t": "ffb73d", "T": "fff0a8",
    # Ash violet.
    "a": "170f22", "b": "2b1c40", "c": "473066", "d": "6b4c94", "e": "9a7bc4", "f": "d3bdf0",
    # Slag: burnt, with some red in it.
    "k": "120c0d", "l": "241a1b", "m": "3a2c2b", "n": "56433e", "o": "786056", "p": "a08a7a",
    # Green of the sorcery.
    "g": "1f7f55", "G": "3ddc84", "*": "c8ffe0",
}
GLOW = set("rstTG*J")


def color(letter):
    h = PALETTE[letter]
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


class Weapon:
    def __init__(self, size=32):
        self.n, self.px = size, {}

    def along(self, x, y):
        """u and v of a pixel."""
        return x + self.n - 1 - y, x - self.n + 1 + y

    def fill(self, part):
        """``part`` gives the letter of each u, v, or None where the weapon has nothing."""
        for y in range(self.n):
            for x in range(self.n):
                letter = part(*self.along(x, y))
                if letter:
                    self.px[x, y] = letter

    def at(self, u, v, letter):
        self.px[(u + v) // 2, self.n - 1 - (u - v) // 2] = letter

    def outline(self, light, dark, skip=""):
        """Darkens the pixels at the border: ``light`` on the side of the light."""
        edge = {}
        for (x, y), letter in self.px.items():
            around = ((x - 1, y), (x + 1, y), (x, y - 1), (x, y + 1))
            if letter not in skip and any(p not in self.px for p in around):
                edge[x, y] = light if self.along(x, y)[1] < 0 else dark
        self.px.update(edge)

    def stamp(self, x, y, text):
        for dy, row in enumerate(r.strip() for r in text.strip().splitlines()):
            for dx, letter in enumerate(row):
                if letter != "." and 0 <= x + dx < self.n and 0 <= y + dy < self.n:
                    self.px[x + dx, y + dy] = letter

    def image(self, only=None):
        image = Image.new("RGBA", (self.n, self.n))
        for (x, y), letter in self.px.items():
            if only is None or letter in only:
                image.putpixel((x, y), color(letter))
        return image


def save(image, path):
    file = ASSETS / "textures" / (path + ".png")
    file.parent.mkdir(parents=True, exist_ok=True)
    image.save(file)


def oath():
    """A knight's sword: broad and straight, square at the shoulders, with its vow written down the middle in gold."""
    w = Weapon()
    w.fill(lambda u, v: ("a" if abs(v) == 2 else "d" if u % 4 < 2 and v <= 0 else "b") if 5 <= u <= 15 and abs(v) <= 2 else None)

    def blade(u, v):
        wide = 4 if u < 52 else (62 - u) * 4 // 9
        if not (18 < u <= 61) or abs(v) > wide:
            return None
        if abs(v) <= 1 and u < 51:
            return "2" if v else ("j" if u % 10 in (2, 4, 8) else "J" if u % 10 == 6 else "1")
        return ("6" if v == -2 else "7" if u % 16 < 6 else "5") if v < 0 else ("3" if v >= 3 else "4")

    w.fill(blade)
    w.outline("5", "2")

    def guard(u, v):
        # Its arms reach forward, to catch the other blade.
        side = abs(v)
        middle = 17 + max(0, side - 6)
        if side <= 11 and abs(u - middle) <= (2 if side < 9 else 1):
            return "j" if side >= 9 else ("J" if u > middle else "j") if v < 0 else ("j" if u > middle else "i")
        return None

    w.fill(guard)
    for (x, y), letter in list(w.px.items()):
        u, v = w.along(x, y)
        if letter in "ijJ" and u < 32 and abs(v) > 0 and any(p not in w.px for p in ((x - 1, y), (x, y + 1))):
            w.px[x, y] = "h"
    w.stamp(5, 21, """
        .hj..
        hJdJh
        jdfdi
        hJdih
        ..hh.
    """)
    w.stamp(0, 27, """
        .hhh.
        hJji.
        hj.ih
        hiiih
        .hhh.
    """)
    # A strip of violet cloth tied to the grip.
    w.stamp(1, 20, """
        ..cd
        .cdb
        .db.
        bc..
        .cdd
        ..bc
    """)
    return w


def needle():
    """Hardly wider than a needle, of ash violet, with a green thread in it and a guard like two folds of a veil."""
    w = Weapon()

    def blade(u, v):
        wide = 2 if u < 34 else 1 if u < 47 else 0
        if not (16 <= u <= 53) or abs(v) > wide:
            return None
        if v == 0:
            return "*" if u % 12 == 6 else "G" if u % 12 in (2, 4, 8) else "f" if u > 47 else "g"
        return ("f" if u % 10 < 4 else "e") if v < 0 else "c"

    w.fill(blade)
    w.fill(lambda u, v: ("a" if u % 4 < 2 else "2") if 5 <= u <= 15 and abs(v) <= 1 else None)
    w.stamp(5, 15, """
        .ab......
        abeb.....
        bed......
        bdb.ab...
        .bdbedb..
        ..bdG*db.
        ...bGGdcb
        ....bddb.
        .....bcba
        ....bdb.b
        ....bb...
    """)
    w.stamp(1, 27, """
        .bb.
        bedb
        bdcb
        .bb.
    """)
    return w


def anvilbreaker():
    """A slab that ends as a hammer does. Slag, still burning along its cracks."""
    w = Weapon()
    w.fill(lambda u, v: ("k" if abs(v) == 2 else "m" if u % 6 < 3 else "l") if 4 <= u <= 16 and abs(v) <= 2 else None)

    def blade(u, v):
        wide = 6 if u < 28 else 7 if u < 40 else 8 if u < 44 else 10
        # Its end is cut square, with its corners knocked off.
        if not (17 < u <= 53) or abs(v) > wide or u + abs(v) > 61 or (27 <= u <= 28 and abs(v) > 4):
            return None
        if u >= 52 and abs(v) < 9:
            return "p" if v < 4 else "o"
        if u >= 44:
            return ("p" if v < -6 else "o") if v < 0 else "n" if v < 6 else "m"
        return ("o" if v < -4 else "n") if v < 0 else "m" if v < 5 else "l"

    w.fill(blade)
    for u, v, letter in ((46, -5, "n"), (50, -3, "p"), (38, -4, "p"), (32, 4, "l"), (36, 6, "m"), (48, 6, "l"), (24, -4, "o"), (34, -6, "p"),
                         (52, 2, "o"), (51, -7, "n"), (45, 7, "n"), (30, -2, "m")):
        w.at(u, v, letter)
    w.outline("m", "k")
    # The cracks: they run from the guard to the head and open there.
    spine = [0, 0, 1, 1, 0, -1, -1, 0, 1, 2, 1, 0, 0, -1, 0, 1, 1]
    for i, v in enumerate(spine):
        u = 20 + 2 * i
        v = v * 2 if u < 48 else v * 2
        for side, letter in ((0, "T" if i % 5 == 3 else "t"), (-1, "s"), (1, "r")):
            if (u + v + side) % 2 == 0:
                w.at(u, v + side, letter)
            else:
                w.at(u + 1, v + side, letter)
    for u, v, letter in ((45, -4, "s"), (47, -5, "s"), (48, -6, "r"), (46, 4, "s"), (47, 5, "r"), (49, 7, "r"), (33, 3, "r"), (34, 4, "r"),
                         (28, -2, "r"), (29, -3, "q"), (38, -4, "r"), (39, -5, "q")):
        w.at(u, v, letter)
    w.fill(lambda u, v: ("4" if u >= 18 else "3") if v < 0 and 16 <= u <= 19 and v >= -9
           else ("3" if u >= 18 else "2") if 16 <= u <= 19 and 0 <= v <= 9 else None)
    for u, v in ((16, -8), (16, 8), (17, -9), (17, 9), (18, 10), (18, -10)):
        w.at(u, v, "1")
    w.stamp(0, 27, """
        .111.
        15431
        14s21
        13221
        .111.
    """)
    return w


def last_blade():
    """The one that was never finished: no guard, one edge ground and the other as it left the fire, still hot."""
    w = Weapon()
    rough = [0, 0, 1, 1, 0, 1, 2, 1, 1, 0, 1, 1, 2, 2, 1, 0, 0, 1, 1, 0, 0, 1]

    def blade(u, v):
        # It bends a little towards its good edge.
        bend = -(max(0, u - 30) ** 2) // 260
        v -= bend
        good, bad = -4, 4 - rough[u // 2 % len(rough)]
        if u > 48:
            good, bad = -4 + (u - 48) // 5, bad - (u - 48) // 3
        if not (15 <= u <= 61) or not good <= v <= bad:
            return None
        heat = (u - 26) / 30 + v * 0.09
        if v <= -3:
            return "7" if u % 12 < 7 else "6"
        if heat > 1.05:
            return "T"
        if heat > 0.8:
            return "t"
        if heat > 0.55:
            return "s"
        if heat > 0.34:
            return "r"
        if heat > 0.18:
            return "q"
        return ("5" if v < -1 else "3") if v < 1 else "2" if v < 3 else "1"

    w.fill(blade)
    w.outline("6", "0", skip="T")
    # Hammer marks in the part that is already cold.
    for u, v, letter in ((20, 0, "2"), (24, -1, "2"), (28, 1, "1"), (22, 2, "3"), (30, -1, "4"), (26, 0, "4")):
        w.at(u, v, letter)
    w.fill(lambda u, v: ("a" if abs(v) == 2 or (u + v) % 6 < 2 else "d" if v <= 0 else "c") if 4 <= u <= 14 and abs(v) <= 2 else None)
    # A bare collar with the mark of the smith, and the end of the tang, out of the wrapping.
    w.stamp(5, 21, """
        .13..
        13541
        35ts2
        .4s21
        ..21.
    """)
    w.stamp(0, 28, """
        .11.
        1431
        1321
        .11.
    """)
    # Threads of the wrapping that came loose.
    w.stamp(1, 22, """
        .cd
        cb.
        d..
        cdd
    """)
    return w


def pair():
    """The icon of the needles: both, crossed."""
    one = needle().image()
    image = Image.new("RGBA", (32, 32))
    image.alpha_composite(one.transpose(Image.Transpose.FLIP_LEFT_RIGHT), (0, 0))
    image.alpha_composite(one, (0, 0))
    return image


BLADE = """
    .......01
    ......01*
    .....01G0
    ....01G0.
    .0.01G0..
    .g01G0...
    .0gG0....
    .0ggg0...
    0g0.0....
"""


def icon(dull):
    image = Image.new("RGBA", (9, 9))
    for y, row in enumerate(r.strip() for r in BLADE.strip().splitlines()):
        for x, letter in enumerate(row):
            if letter != ".":
                image.putpixel((x, y), color(letter if not dull else {"*": "5", "G": "4", "g": "3", "1": "2"}.get(letter, letter)))
    return image


def hold(third, first):
    """How it is held: (turn, height, depth, scale) from outside and (turn, x, y, z, scale) in first person."""
    display = {}
    for hand, side in (("right", 1), ("left", -1)):
        display["thirdperson_%shand" % hand] = {"rotation": [0, -90 * side, third[0] * side], "translation": [0, third[1], third[2]],
                                                "scale": [third[3]] * 3}
        display["firstperson_%shand" % hand] = {"rotation": [0, -90 * side, first[0] * side], "translation": list(first[1:4]),
                                                "scale": [first[4]] * 3}
    return display


def model(name, display, icon_texture=None):
    held = {
        "parent": "minecraft:item/handheld",
        "loader": "neoforge:item_layers",
        "textures": {"layer0": "doomforge:item/" + name, "layer1": "doomforge:item/%s_glow" % name},
        "render_types": {"neoforge:item_unlit": [1]},
        "neoforge_data": {"layers": {"1": {"block_light": 15, "sky_light": 0}}},
        "display": display,
    }
    if icon_texture:
        flat = {"parent": "minecraft:item/generated", "textures": {"layer0": "doomforge:item/" + icon_texture}}
        held = {"parent": "neoforge:item/default", "loader": "neoforge:separate_transforms", "gui_light": "front",
                "textures": {"particle": "doomforge:item/" + icon_texture}, "base": held,
                "perspectives": {p: flat for p in ("gui", "ground", "fixed")}}
    file = ASSETS / "models/item" / (name + ".json")
    file.write_text(json.dumps(held, indent=2) + "\n", "utf-8", newline="\n")


LONG = hold((55, 6.2, 0.1, 1.2), (25, 1.13, 4.7, 1.6, 0.95))
GREAT = hold((55, 7.9, -0.15, 1.6), (25, 1.13, 5.9, 2.1, 1.2))
SMALL = hold((55, 4.6, 0.4, 0.95), (25, 1.13, 3.6, 1.2, 0.75))

if __name__ == "__main__":
    for name, weapon in (("oath", oath()), ("veiled_needle", needle()), ("anvilbreaker", anvilbreaker()), ("last_blade", last_blade())):
        save(weapon.image(), "item/" + name)
        save(weapon.image(GLOW), "item/%s_glow" % name)
    save(pair(), "item/veiled_needles")
    model("oath", LONG)
    model("veiled_needle", SMALL, "veiled_needles")
    model("anvilbreaker", GREAT)
    model("last_blade", LONG)
    save(icon(False), "gui/sprites/hud/arcane_edge")
    save(icon(True), "gui/sprites/hud/arcane_edge_dull")
