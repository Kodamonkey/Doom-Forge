"""Draws the tombstone (its model and both textures) and the marks of the map.

Needs Python 3 and Pillow; run `python tools/art/grave.py` from the project folder.

The tombstone is a slab of dark iron with the outline of an anvil, split by a crack where the ember still
glows. The model is a list of boxes; every visible face gets its own piece of the texture, one pixel per
sixteenth of a block, so nothing is stretched. What shines goes in a second texture drawn at full light.
"""
import json
from pathlib import Path
import random

from PIL import Image

ASSETS = Path(__file__).resolve().parents[2] / "src/main/resources/assets/doomforge"
SHEET = 128
SCALE = 16 / SHEET

IRON = ["100e14", "18161d", "211e27", "2b2831", "37333d", "46414c", "5a5460"]
RUST = ["3a211a", "4c2a1d"]
EMBER = ["7a1f0a", "c2410c", "f97316", "ffc15a", "fff0b8"]
RUNE = ["1f7f55", "3ddc84", "b4ffd6"]

# name, from, to, darkness. In pixels, on a block of 16; the slab faces north and south.
BOXES = [
    ("foot", (0, 0, 4), (16, 2, 12), 0),
    ("step", (2, 2, 5), (14, 4, 11), 0),
    ("waist", (5, 4, 6), (11, 10, 10), 1),
    ("neck", (3, 10, 5.5), (13, 12, 10.5), 0),
    ("head", (1, 12, 5), (8, 18, 11), 0),
    ("broken", (9, 11.4, 5), (15, 17.4, 11), 0),
    ("horn", (-3, 14, 6), (1, 18, 10), 0),
    ("tip", (-5, 16, 7), (-3, 18, 9), 0),
    ("ember", (7.5, 12, 6), (9.5, 17, 10), None),
]
SIDES = {
    "north": (0, 1), "south": (0, 1), "west": (2, 1), "east": (2, 1), "up": (0, 2), "down": (0, 2),
}
# On the head, split by the crack: a hammer over an ember.
RUNE_PIXELS = {
    "head": [(3, 1, 1), (4, 1, 2), (5, 1, 2), (6, 1, 1), (3, 2, 1), (6, 2, 1), (5, 3, 1), (5, 4, 2), (5, 5, 0)],
}


def rgb(h, a=255):
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (a,)


def size(box, side):
    a, b = SIDES[side]
    return tuple(max(1, round(box[2][i] - box[1][i])) for i in (a, b))


class Sheet:
    def __init__(self):
        self.x = self.y = 1
        self.row = 0

    def place(self, w, h):
        if self.x + w + 1 > SHEET:
            self.x, self.y, self.row = 1, self.y + self.row + 2, 0
        at = (self.x, self.y)
        self.x += w + 2
        self.row = max(self.row, h)
        return at


def cracks(rng, w, h, side):
    """A vein or two that start at an edge and wander: list of (x, y, heat)."""
    if side == "down" or w < 4:
        return []
    out = []
    for _ in range(1 if w * h < 60 else 2):
        x, y = rng.randrange(w), h - 1
        for step in range(rng.randrange(3, max(4, h + 1))):
            out.append((x, y, 2 if step % 3 else 1))
            y -= 1
            x += rng.choice((-1, 0, 0, 1))
            if not (0 <= x < w and 0 <= y < h):
                break
    return out


def paint(img, glow, at, w, h, box, side, rng):
    name, _, _, dark = box
    ox, oy = at
    if dark is None:
        for x in range(w):
            for y in range(h):
                heat = 3 + (abs(y - h / 2) < h / 4) - (rng.random() < 0.35)
                img.putpixel((ox + x, oy + y), rgb(EMBER[heat]))
                glow.putpixel((ox + x, oy + y), rgb(EMBER[heat]))
        return
    base = {"up": 4, "down": 1, "north": 3, "south": 3, "west": 2, "east": 2}[side] - dark
    for x in range(w):
        for y in range(h):
            tone = base
            if side != "up" and y == 0 or side == "up" and (x in (0, w - 1) or y in (0, h - 1)):
                tone += 1  # The light catches the edges.
            if side not in ("up", "down") and y == h - 1 and h > 2:
                tone -= 1
            r = rng.random()
            tone += (r > 0.86) - (r < 0.16)
            c = IRON[max(0, min(len(IRON) - 1, tone))]
            if rng.random() < 0.05:
                c = rng.choice(RUST)
            img.putpixel((ox + x, oy + y), rgb(c))
    for x, y, heat in cracks(rng, w, h, side):
        img.putpixel((ox + x, oy + y), rgb(IRON[0]))
        glow.putpixel((ox + x, oy + y), rgb(EMBER[heat]))
    if side in ("north", "south"):
        for x, y, tone in RUNE_PIXELS.get(name, []):
            px = (ox + (x if side == "south" else w - 1 - x), oy + y)
            img.putpixel(px, rgb(IRON[0]))
            glow.putpixel(px, rgb(RUNE[tone]))


def bleed(img):
    """Repeats the border of each piece outwards, or the mipmaps would mix it with nothing."""
    src = img.copy()
    for x in range(SHEET):
        for y in range(SHEET):
            if src.getpixel((x, y))[3] == 0:
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    if 0 <= x + dx < SHEET and 0 <= y + dy < SHEET and src.getpixel((x + dx, y + dy))[3]:
                        img.putpixel((x, y), src.getpixel((x + dx, y + dy)))
                        break


def tombstone():
    rng = random.Random(11)
    img = Image.new("RGBA", (SHEET, SHEET))
    glow = Image.new("RGBA", (SHEET, SHEET))
    sheet = Sheet()
    solid, light = [], []
    for box in BOXES:
        faces = {}
        for side in SIDES:
            w, h = size(box, side)
            at = sheet.place(w, h)
            paint(img, glow, at, w, h, box, side, rng)
            faces[side] = {"uv": [at[0] * SCALE, at[1] * SCALE, (at[0] + w) * SCALE, (at[1] + h) * SCALE],
                           "texture": "#iron"}
        element = {"name": box[0], "from": list(box[1]), "to": list(box[2]), "faces": faces}
        if box[3] is not None:
            solid.append(element)
        light.append({**element, "name": box[0] + "_glow", "shade": False,
                      "neoforge_data": {"block_light": 15, "sky_light": 15, "ambient_occlusion": False},
                      "faces": {s: {**f, "texture": "#glow"} for s, f in faces.items()}})
    bleed(img)
    model = {
        "credit": "Made by tools/art/grave.py",
        "render_type": "minecraft:cutout",
        "textures": {"iron": "doomforge:block/tombstone", "glow": "doomforge:block/tombstone_glow",
                     "particle": "doomforge:block/tombstone"},
        "elements": solid + light,
    }
    img.save(ASSETS / "textures/block/tombstone.png")
    glow.save(ASSETS / "textures/block/tombstone_glow.png")
    (ASSETS / "models/block/tombstone.json").write_text(json.dumps(model, indent=1) + "\n", encoding="utf8",
                                                        newline="\n")


# The marks of the map. 11 by 11 with a dark outline added around them, in the order of MapMarks.Kind.
PAL = {
    "g": "1f7f55", "G": "3ddc84", "*": "d2ffe6",
    "e": "a63a0c", "E": "f97316", "Y": "ffd27a",
    "r": "8f1626", "R": "e8374b", "P": "ffb3b8",
    "b": "2f6fae", "B": "7cc4ff", "W": "f4f8ff",
    "s": "8a8494", "S": "cfc9d8",
}
MARKS = {
    "tombstone": [
        "...........",
        "...........",
        ".gGGGGGGG..",
        "..GG***GG..",
        "...GG*GG...",
        "....GGG....",
        "....G*G....",
        "...GGGGG...",
        "..gGGGGGg..",
        "...........",
        "...........",
    ],
    "forge": [
        "...........",
        ".....E.....",
        "....EE.....",
        "....EYE....",
        "...EEYE....",
        "..EEYYEE...",
        "..EYYYYE...",
        "..EEYYEE...",
        "...eEEe....",
        "...........",
        "...........",
    ],
    "rival": [
        "...........",
        ".P.......P.",
        ".RP.....PR.",
        "..RP...PR..",
        "...RP.PR...",
        "....RPR....",
        "...PRRR....",
        ".rR.R.R.Rr.",
        "..rR...Rr..",
        ".r.r...r.r.",
        "...........",
    ],
    "spark": [
        "...........",
        ".....B.....",
        ".....B.....",
        "....BWB....",
        "....BWB....",
        ".BBBWWWBBB.",
        "....BWB....",
        "....BWB....",
        ".....B.....",
        ".....B.....",
        "...........",
    ],
    "structure": [
        "...........",
        "...........",
        "..S.S.S.S..",
        "..SSSSSSS..",
        "...sSSSs...",
        "...SS.SS...",
        "...S...S...",
        "...S...S...",
        "..SS...SS..",
        "...........",
        "...........",
    ],
}
# The player, pointing up.
ARROW = [
    "...........",
    ".....W.....",
    "....WWW....",
    "....WWW....",
    "...WWWWW...",
    "...WWWWW...",
    "..WWWSWWW..",
    "..WWS.SWW..",
    "..WS...SW..",
    "...........",
    "...........",
]
CELL = 13
MARK_SHEET = 128


def drawing(img, column, rows):
    cell = Image.new("RGBA", (CELL, CELL))
    for y, row in enumerate(rows):
        for x, letter in enumerate(row):
            if letter != ".":
                cell.putpixel((x + 1, y + 1), rgb(PAL[letter]))
    outline = cell.copy()
    for x in range(CELL):
        for y in range(CELL):
            if cell.getpixel((x, y))[3] == 0 and any(
                    0 <= x + dx < CELL and 0 <= y + dy < CELL and cell.getpixel((x + dx, y + dy))[3]
                    for dx in (-1, 0, 1) for dy in (-1, 0, 1)):
                outline.putpixel((x, y), rgb("0d0b12", 235))
    img.paste(outline, (column * CELL, 0))


def marks():
    img = Image.new("RGBA", (MARK_SHEET, MARK_SHEET))
    for i, rows in enumerate([*MARKS.values(), ARROW]):
        drawing(img, i, rows)
    (ASSETS / "textures/gui").mkdir(exist_ok=True)
    img.save(ASSETS / "textures/gui/map_marks.png")


if __name__ == "__main__":
    tombstone()
    marks()
