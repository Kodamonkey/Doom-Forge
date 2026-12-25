"""Draws every vesperite texture. Needs Python 3 and Pillow; run `python tools/art/vesperite.py` from the project folder.

Each letter of a drawing is one pixel, looked up in PALETTE; a dot is transparent.
"""
from pathlib import Path
import random

from PIL import Image

OUT = Path(__file__).resolve().parents[2] / "src/main/resources/assets/doomforge/textures"

PALETTE = {
    # Violet, from the outline to the shine: cold in the shadows and warm in the lights.
    "0": "1a0f2c", "1": "2c1746", "2": "41226a", "3": "58318d", "4": "7346b0", "5": "925fd0", "6": "b68cec", "7": "e4ccff",
    # The green of the essence, for the veins.
    "g": "1f7f55", "G": "3ddc84", "*": "b4ffd6",
    # Wood of the tools and leather of the grips.
    "a": "22160d", "b": "3d2919", "c": "5f4327", "d": "7f5f36",
    "k": "120e18", "l": "2b2333", "m": "463a52",
    # Stone and deepslate.
    "S": "686868", "s": "747474", "t": "7f7f7f", "T": "8f8f8f",
    "D": "2f2f38", "e": "3d3d43", "f": "505052", "F": "646464", "E": "757575",
}
VEINS = set("gG*")


def color(letter):
    h = PALETTE[letter]
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


class Canvas:
    def __init__(self, width, height=None):
        self.w, self.h = width, height or width
        self.px = [["."] * self.w for _ in range(self.h)]

    @staticmethod
    def of(text):
        rows = [r.strip() for r in text.strip().splitlines()]
        c = Canvas(max(map(len, rows)), len(rows))
        c.stamp(0, 0, text)
        return c

    def stamp(self, x, y, text, flip=False):
        """Puts a drawing with its corner at x, y; its transparent pixels change nothing."""
        for dy, row in enumerate(r.strip() for r in text.strip().splitlines()):
            for dx, letter in enumerate(reversed(row) if flip else row):
                if letter != ".":
                    self.put(x + dx, y + dy, letter)

    def put(self, x, y, letter):
        if 0 <= x < self.w and 0 <= y < self.h:
            self.px[y][x] = letter

    def save(self, name, only=None, without=None):
        image = Image.new("RGBA", (self.w, self.h))
        for y, row in enumerate(self.px):
            for x, letter in enumerate(row):
                if letter != "." and (only is None or letter in only):
                    image.putpixel((x, y), color(letter))
        path = OUT / (name + ".png")
        path.parent.mkdir(parents=True, exist_ok=True)
        image.save(path)

    def save_with_veins(self, name):
        """The veins go also in a texture of their own, which the model draws glowing on top."""
        self.save(name)
        self.save(name + "_veins", only=VEINS)


# Items, 16x16.

RAW = """
................
.....111110.....
...1177665410...
..17766657G430..
.1766665764G320.
.166665574gG320.
16655557544G330.
1555557G443g2110
144447gG43321650
03337G4433216G40
.03334g33321G430
..022333220154g0
...0022200144320
.....000..03320.
...........000..
................
"""

INGOT = """
................
................
................
.........111....
......1116651...
...111665555510.
.11665555Gg55760
1765555GG5567320
1476555g57643320
1544766674333220
144437433332220.
03433633222000..
.0333522200.....
..00342000......
....0000........
................
"""

SWORD = """
.............111
............1770
...........16530
..........165G30
.........165G30.
........165g30..
.......165G30...
.11...165G30....
.151.165g30.....
..14165430......
...14*40........
...km0430.......
..kml.0430......
.1ml...0320.....
1530....00......
020.............
"""

PICKAXE = """
................
....111110......
..117766554bc...
..165003G5bdc0..
..00...03bdcG40.
........bdca540.
.......bdca1640.
......bdca.1G30.
.....bdca..1530.
....bdca...1420.
...bdca....0320.
..bdca......020.
.bdca........0..
.bca............
.aa.............
................
"""

AXE = """
................
......1110......
.....166510bc...
...176555Gbdca..
...17655Gbdca40.
...1664gbdca4430
...0640bdca03320
....00bdca..000.
.....bdca.......
....bdca........
...bdca.........
..bdca..........
.bdca...........
.bca............
.aa.............
................
"""

SHOVEL = """
................
..........11110.
.........1677550
........167G5540
........15G54430
........1g544330
........bdca300.
.......bdca00...
......bdca......
.....bdca.......
....bdca........
...bdca.........
..bdca..........
.bdca...........
.bca............
.aa.............
"""

HOE = """
................
................
....1111111.....
...17665555bc...
...160034Gbdc0..
...00...bdcaG30.
.......bdca0320.
......bdca.020..
.....bdca...0...
....bdca........
...bdca.........
..bdca..........
.bdca...........
.bca............
.aa.............
................
"""

HELMET = """
................
................
................
.....111111.....
....15665541....
...1566554431...
...155g**g431...
...154G44G430...
...1400000030...
...1400000030...
...0300000020...
....0......0....
................
................
................
................
"""

CHESTPLATE = """
................
.1111......1110.
.156511..115540.
.16655411554330.
.15g4454454g320.
.0334G5445G3220.
.00034G44G32000.
...014G**G320...
...0154GG4320...
...0144GG4320...
...0144gg4320...
...0134443320...
....01333320....
....00222200....
......0000......
................
"""

LEGGINGS = """
................
..111111111110..
..156655544430..
..12222**22220..
..155443344330..
..155400004330..
..14430..13320..
..14g30..13g20..
..14G30..13G20..
..14g30..13g20..
..14430..13320..
..13320..12220..
..13320..12220..
..00000..00000..
................
................
"""

BOOTS = """
................
................
................
..11110..11110..
..16540..15430..
..15440..14430..
..1gG*0..1*Gg0..
..14430..13320..
..14430..13320..
.154430..134430.
1544430..1444330
1333320..1333220
000000....000000
................
................
................
"""

GREATSWORD_ICON = """
...........11111
..........176770
.........1765540
........1765G430
.......1765G4320
......1765g4320.
.....1665G4320..
....1665G4320...
.11165g4320.....
.151654320......
..14G*430.......
...k*G0430......
..kml0.0430.....
.1ml....000.....
1530............
020.............
"""

DAGGER = """
......111
.....1760
....16G30
...16G30.
.116g30..
..14*0...
..m040...
.ml.00...
1k.......
"""

DAGGER_IN_HAND = """
................
................
................
................
.........111....
........1770....
.......16530....
......165G30....
.11..165G30.....
..14165g30......
...14*40........
...km040........
..kml.00........
.1ml............
1530............
020.............
"""


def greatsword():
    """32x32, for the hand only: big as it is, its pixels end up the size of any other sword's.

    Measured along the blade (u, from the pommel) and across it (v, negative on the side of the light).
    """
    c = Canvas(32)

    def part(x, y):
        if not (0 <= x < 32 and 0 <= y < 32):
            return ""
        u, side = x + 31 - y, abs(x - 31 + y)
        if side <= 13 and abs(u - 18 - side * side // 40) <= 3:
            return "guard"
        # The lugs near the guard keep the other blade off the hand.
        wide = 4 if u < 27 else 7 - abs(u - 29) // 2 if u < 32 else min(5, (64 - u) * 2 // 3)
        return "blade" if u > 18 and side <= wide else ""

    vein = "gG*GgGG*Gg.gGGg."
    for y in range(32):
        for x in range(32):
            u, v = x + 31 - y, x - 31 + y
            side, here = abs(v), part(x, y)
            around = [part(x - 1, y), part(x + 1, y), part(x, y - 1), part(x, y + 1)]
            if 5 <= u <= 16 and side <= 2:
                c.put(x, y, "k" if side == 2 else "m" if u % 4 < 2 and v <= 0 else "l")
            if here and ("" in around or here == "guard" and "blade" in around):
                c.put(x, y, "1" if v < 0 else "0")
            elif here == "guard":
                top = u > 18 + side * side // 40
                c.put(x, y, ("6" if top else "5") if v < 0 else "4" if top else "3")
            elif here == "blade" and side <= 1 and u < 56:
                c.put(x, y, vein[u // 2 % len(vein)].replace(".", "2") if v == 0 else "2")
            elif here == "blade":
                edge = not part(x - 2 if v < 0 else x + 2, y)
                if v < 0:
                    c.put(x, y, ("7" if u % 14 < 5 else "6") if edge else "5")
                else:
                    c.put(x, y, "3" if edge else "4")
    # A crack that leaves the vein on each side.
    for u, v, letter in [(40, 2, "G"), (41, 3, "g"), (46, -2, "G"), (47, -3, "g"), (34, -2, "g")]:
        c.put((u + v) // 2, 31 - (u - v) // 2, letter)
    c.stamp(6, 19, """
        ..00..
        .1GG0.
        1G**G0
        1G**G0
        .1gg0.
        ..00..
    """)
    c.stamp(0, 27, """
        .111.
        15640
        15G30
        14320
        .000.
    """)
    return c


ITEMS = {"raw_vesperite": RAW, "vesperite_ingot": INGOT, "vesperite_helmet": HELMET,
         "vesperite_chestplate": CHESTPLATE, "vesperite_leggings": LEGGINGS, "vesperite_boots": BOOTS,
         "vesperite_greatsword": GREATSWORD_ICON}
TOOLS = {"vesperite_sword": SWORD, "vesperite_pickaxe": PICKAXE, "vesperite_axe": AXE, "vesperite_shovel": SHOVEL,
         "vesperite_hoe": HOE, "vesperite_dagger_in_hand": DAGGER_IN_HAND}

for name, text in ITEMS.items():
    Canvas.of(text).save("item/" + name)
for name, text in TOOLS.items():
    Canvas.of(text).save_with_veins("item/" + name)
greatsword().save_with_veins("item/vesperite_greatsword_in_hand")
daggers = Canvas(16)
daggers.stamp(0, 0, DAGGER)
daggers.stamp(7, 7, DAGGER)
daggers.save("item/vesperite_daggers")


# Blocks, 16x16. Everything wraps around, so that they tile.

def ground(tones, seed, dashes, longest):
    """Short sideways strokes of a few tones, like layered rock. The first tone is the background."""
    rnd = random.Random(seed)
    c = Canvas(16)
    for y in range(16):
        for x in range(16):
            c.put(x, y, tones[0])
    for i in range(dashes):
        letter = tones[1 + i % (len(tones) - 1)]
        x, y = rnd.randrange(16), rnd.randrange(16)
        for dx in range(rnd.randint(2, longest)):
            c.put((x + dx) % 16, y, letter)
    return c


CRYSTALS = [
    (1, 1, """
        ..65..
        .654g.
        154Gg2
        .1G321
        ..021.
    """),
    (9, 0, """
        .165.
        154G3
        .1g20
    """),
    (6, 6, """
        ...165.
        .1654G3
        1544G32
        .13G320
        ..0120.
    """),
    (0, 9, """
        .15.
        154g
        1G32
        .021
    """),
    (13, 5, """
        .65.
        15G3
        .120
    """),
    (4, 13, """
        .16.
        15G3
        .020
    """),
    (11, 12, """
        ..65.
        165G3
        14g32
        .0110
    """),
]


def ore(base):
    for x, y, text in CRYSTALS:
        for dy, row in enumerate(r.strip() for r in text.strip().splitlines()):
            for dx, letter in enumerate(row):
                if letter != ".":
                    base.put((x + dx) % 16, (y + dy) % 16, letter)
    return base


def raw_block():
    """Lumps pressed together: each one lit from the top left, with the vein running in some of the gaps."""
    rnd = random.Random(12)
    seeds = [(2, 2), (8, 1), (13, 4), (5, 7), (11, 9), (0, 11), (6, 13), (14, 14)]
    c = Canvas(16)
    owner = [[0] * 16 for _ in range(16)]
    away = [[(0, 0)] * 16 for _ in range(16)]
    for y in range(16):
        for x in range(16):
            best = 999
            for n, (sx, sy) in enumerate(seeds):
                dx, dy = (x - sx + 8) % 16 - 8, (y - sy + 8) % 16 - 8
                if dx * dx + 1.3 * dy * dy < best:
                    best = dx * dx + 1.3 * dy * dy
                    owner[y][x], away[y][x] = n, (dx, dy)
    for y in range(16):
        for x in range(16):
            dx, dy = away[y][x]
            light = -(dx + dy) + rnd.choice([-1, 0, 0, 0, 1])
            letter = "6" if light >= 4 else "5" if light >= 2 else "4" if light >= -1 else "3"
            edge = owner[y][x] != owner[(y + 1) % 16][x] or owner[y][x] != owner[y][(x + 1) % 16]
            c.put(x, y, "2" if edge else letter)
    for x, y, letter in [(9, 5, "g"), (8, 5, "G"), (8, 4, "G"), (7, 4, "g"), (2, 7, "g"), (2, 8, "G"), (3, 9, "G"), (3, 10, "g"),
                         (12, 12, "g"), (11, 12, "G"), (10, 13, "g")]:
        c.put(x, y, letter)
    return c


VESPERITE_BLOCK = """
    3444444444444432
    4677665555544431
    47655555444444g1
    465555544444gG31
    45555444444G3321
    4554444444G33321
    454444444gG33321
    444444gGG*333321
    44444G*G33333321
    4444gG3333332221
    4444G33333322221
    444G333333222221
    43gG333322222221
    4Gg3333222222211
    3333222222222111
    2111111111111110
"""

ore(ground("tsTSt", 5, 46, 6)).save_with_veins("block/vesperite_ore")
ore(ground("fDFeDE", 9, 52, 6)).save_with_veins("block/deepslate_vesperite_ore")
raw_block().save("block/raw_vesperite_block")
Canvas.of(VESPERITE_BLOCK).save("block/vesperite_block")


# Armor, 64x32, laid out as Minecraft unfolds it. Elbows and knees bend at row 26: nothing pointy there.

def armor(faces):
    c = Canvas(64, 32)
    for x, y, text, *flip in faces:
        c.stamp(x, y, text, bool(flip))
    return c


HELMET_SIDE = """
    45555554
    34444443
    2gggGGGg
    22333332
    12333321
    .1233321
    ..111221
    ......11
"""
CHEST_SIDE = """
    3443
    2332
    2332
    2332
    2332
    2332
    2332
    1221
    2332
    1221
    1111
"""
ARM_FRONT = """
    5665
    4554
    gGGg
    1221
    ....
    ....
    ....
    3443
    4G54
    2332
"""
ARM_SIDE = """
    4554
    3443
    gGGg
    1111
    ....
    ....
    ....
    2332
    3443
    1221
"""
BOOT_FRONT = """
    4554
    gGGg
    3443
    4554
    1221
"""
BOOT_SIDE = """
    2332
    gggg
    2332
    3443
    1111
"""
LEG_FRONT = """
    3443
    4554
    4G53
    4G43
    4g43
    5665
    4554
    2332
    1221
"""
LEG_SIDE = """
    2332
    3443
    3443
    3443
    2332
    3443
    2332
    1221
    1111
"""

armor([
    (8, 0, """
        34444443
        45555554
        45666654
        45677654
        45666654
        45566554
        45555554
        45666654
    """),
    (0, 8, HELMET_SIDE), (16, 8, HELMET_SIDE, True),
    (8, 8, """
        45666654
        34555543
        2gG**Gg2
        13.22.31
        12....21
        12....21
        1......1
    """),
    (24, 8, """
        45555554
        34444443
        2gggggg2
        23333332
        23333332
        12333321
        .122221.
    """),
    (20, 16, """
        45....54
        45....54
        45....54
        45....54
    """),
    (16, 20, CHEST_SIDE), (28, 20, CHEST_SIDE, True),
    (20, 20, """
        56....65
        456..654
        4G5555G3
        35G44G43
        344**433
        234GG432
        234gg432
        12344321
        13433431
        12344321
        .133331.
        ..1221..
    """),
    (32, 20, """
        45555554
        45666654
        34555543
        344gg443
        334GG433
        234GG432
        233gg332
        12344321
        13433431
        12333321
        .122221.
    """),
    (44, 16, """
        4554
        5665
        5675
        4554
    """),
    (40, 20, ARM_SIDE), (44, 20, ARM_FRONT), (48, 20, ARM_SIDE), (52, 20, ARM_FRONT),
    (8, 16, """
        1111
        1111
        1111
        1111
    """),
    (0, 27, BOOT_SIDE), (4, 27, BOOT_FRONT), (8, 27, BOOT_SIDE), (12, 27, BOOT_SIDE),
]).save("models/armor/vesperite_layer_1")

armor([
    (4, 16, """
        2332
        3443
        3443
        2332
    """),
    (0, 20, LEG_SIDE), (4, 20, LEG_FRONT), (8, 20, LEG_SIDE), (12, 20, LEG_SIDE),
    (16, 27, """
        2332
        gggg
        2332
        2332
        1111
    """),
    (20, 27, """
        34444443
        gGG**GGg
        23344332
        12333321
        11222211
    """),
    (28, 27, """
        2332
        gggg
        2332
        2332
        1111
    """),
    (32, 27, """
        33444433
        gggggggg
        23333332
        12333321
        11222211
    """),
]).save("models/armor/vesperite_layer_2")
