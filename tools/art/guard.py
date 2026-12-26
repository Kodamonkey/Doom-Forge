"""Draws what the guard, the parry and the streak show. Needs Python 3 and Pillow; run `python tools/art/guard.py` from
the project folder.

Each letter of a drawing is one pixel, looked up in PALETTE; a dot is transparent.
"""
import math
from pathlib import Path

from PIL import Image

ASSETS = Path(__file__).resolve().parents[2] / "src/main/resources/assets/doomforge"

PALETTE = {
    "0": "14121a", "1": "2a2733", "2": "474352",
    # Cold steel, for a hit of the streak.
    "a": "5d7486", "b": "93aebd", "c": "d2e4ec",
    # Hot metal, for sparks and the full streak.
    "d": "8f3a12", "e": "dd7a1c", "f": "ffc24a", "g": "fff0b0", "w": "ffffff",
}


def color(letter, alpha=255):
    h = PALETTE[letter]
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (alpha,)


def draw(text):
    rows = [r.strip() for r in text.strip().splitlines()]
    image = Image.new("RGBA", (max(map(len, rows)), len(rows)))
    for y, row in enumerate(rows):
        for x, letter in enumerate(row):
            if letter != ".":
                image.putpixel((x, y), color(letter))
    return image


def save(image, path):
    file = ASSETS / "textures" / (path + ".png")
    file.parent.mkdir(parents=True, exist_ok=True)
    image.save(file)


def particle(name, images):
    for i, image in enumerate(images):
        save(image, "particle/%s_%d" % (name, i))
    file = ASSETS / "particles" / (name + ".json")
    file.parent.mkdir(parents=True, exist_ok=True)
    names = ",\n".join('    "doomforge:%s_%d"' % (name, i) for i in range(len(images)))
    file.write_text('{\n  "textures": [\n%s\n  ]\n}\n' % names, "utf-8", newline="\n")


def star(size, rays, bands):
    """A burst: ``rays`` are (angle, length, width at the middle) in pixels; ``bands`` the colours from the core out."""
    image = Image.new("RGBA", (size, size))
    middle = (size - 1) / 2
    for y in range(size):
        for x in range(size):
            dx, dy, best = x - middle, y - middle, 9.0
            for angle, length, width in rays:
                a = math.radians(angle)
                along, across = dx * math.cos(a) + dy * math.sin(a), abs(-dx * math.sin(a) + dy * math.cos(a))
                if along >= -width:
                    # 0 on the axis at the middle, 1 at the edge of a ray that narrows towards its point.
                    best = min(best, max(along, 0) / length + across / width)
            if best < 1:
                letter, alpha = next(b[1:] for b in bands if best < b[0])
                image.putpixel((x, y), color(letter, alpha))
    return image


WHITE = [(0.62, "w", 255), (0.82, "c", 235), (1, "b", 150)]
AMBER = [(0.4, "g", 255), (0.66, "f", 245), (0.85, "e", 215), (1, "d", 160)]
# Four long points and four short ones: a parry.
CROSS = [(a, 15.5, 2.6) for a in (0, 90, 180, 270)] + [(a, 8.5, 2.4) for a in (45, 135, 225, 315)] + [(0, 5, 5)]
# Shards of any length to any side: something has come apart.
SHARDS = [(8, 15, 2.6), (52, 9, 2.2), (97, 14, 2.4), (131, 11, 2.8), (170, 13, 2.2), (214, 15, 2.6), (255, 9, 2.4), (287, 14, 2.4), (329, 11, 2.6)]
particle("parry_flash", [star(32, CROSS, WHITE)])
particle("break_flash", [star(32, SHARDS, AMBER)])
particle("spark", [draw("""
    .ef.
    egwf
    fwge
    .fe.
    """), draw("""
    ....
    .fg.
    .ef.
    ....
    """), draw("""
    ....
    .e..
    .de.
    ....
    """)])
particle("white_spark", [draw("""
    .cw.
    cwww
    wwwc
    .wc.
    """), draw("""
    ....
    .wc.
    .cw.
    ....
    """), draw("""
    ....
    .c..
    .bc.
    ....
    """)])
particle("glimmer", [draw("""
    ...f...
    ...g...
    ..fwf..
    fgwwwgf
    ..fwf..
    ...g...
    ...f...
    """)])

# The marks of the streak on the screen: a notch, a hit that has connected, and all of them alight.
MARKS = {
    "streak_empty": """
        ....0....
        ...010...
        ..01110..
        .0111110.
        011121110
        .0111110.
        ..01110..
        ...010...
        ....0....
        """,
    "streak_hit": """
        ....0....
        ...0b0...
        ..0bcb0..
        .0bcwcb0.
        0abcccba0
        .0abcba0.
        ..0aba0..
        ...0a0...
        ....0....
        """,
    "streak_full": """
        ....e....
        ...ege...
        ..egwge..
        .egwwwge.
        efgwwwgfe
        .efgwgfe.
        ..efgfe..
        ...efe...
        ....e....
        """,
}
for name, text in MARKS.items():
    save(draw(text), "gui/sprites/hud/" + name)
