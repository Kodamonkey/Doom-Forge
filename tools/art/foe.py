"""Draws the marks of the enemies' blows (fights design, 7.2). Original pixel art: every shape is computed here.

Needs Python 3, NumPy and Pillow; run `python tools/art/foe.py`.
"""

import math
from pathlib import Path

import numpy as np
from PIL import Image

OUT = Path(__file__).resolve().parents[2] / "src/main/resources/assets/doomforge/textures/foe"

GREEN = [(8, 58, 34), (28, 150, 76), (92, 232, 128), (226, 255, 232)]
RED = [(74, 6, 12), (188, 22, 28), (255, 82, 56), (255, 232, 206)]
VIOLET = [(44, 16, 88), (118, 52, 206), (186, 122, 255), (244, 230, 255)]
WHITE = [(70, 74, 92), (168, 178, 204), (228, 236, 250), (255, 255, 255)]
GOLD = [(96, 62, 14), (212, 156, 44), (255, 222, 110), (255, 250, 214)]


def canvas(w, h):
    return np.zeros((h, w, 4), np.uint8)


def paint(img, level, palette):
    """level: 0 outside, then up to 4 from the rim to the core."""
    for i, colour in enumerate(palette, start=1):
        img[level == i] = (*colour, 255)


def grid(w, h):
    y, x = np.mgrid[0:h, 0:w]
    return x + 0.5 - w / 2, y + 0.5 - h / 2


def star(size, points, reach, waist, palette, twist=0.0):
    """A star with concave sides; reach and waist are radii in pixels, alternating if reach is a pair."""
    x, y = grid(size, size)
    r = np.hypot(x, y)
    a = (np.arctan2(x, -y) + twist) % (2 * math.pi)
    sector = a / (2 * math.pi / points)
    index = np.round(sector).astype(int) % points
    off = np.abs(sector - np.round(sector)) * 2  # 0 at a tip, 1 halfway to the next
    tips = np.array(reach, float)[index % len(reach)]
    edge = waist + (tips - waist) * (1 - off) ** 2.4
    depth = edge - r
    level = np.zeros((size, size), int)
    level[depth > 0] = 1
    level[depth > 1.1] = 2
    level[depth > 2.6] = 3
    level[(depth > 4.2) | (r < waist * 0.62)] = 4
    img = canvas(size, size)
    paint(img, level, palette)
    return img


# Invented signs of 5 x 5, one per line of rows.
SIGNS = [
    ["#.#.#", ".###.", "..#..", "..#..", ".###."],
    ["..#..", ".#.#.", "#.#.#", ".#.#.", "..#.."],
    ["#...#", "#.#.#", "#####", "..#..", "..#.."],
    [".###.", "#...#", "..#..", "#...#", ".###."],
]


def runes(size=64):
    """Two rings with invented signs between them, and two crossed squares inside."""
    x, y = grid(size, size)
    r = np.hypot(x, y)
    level = np.zeros((size, size), int)

    def stroke(distance, where=True):
        level[(np.abs(distance) < 1.7) & where & (level < 2)] = 1
        level[(np.abs(distance) < 0.8) & where] = 3

    stroke(r - 30)
    stroke(r - 18.5)
    inside = r < 18
    stroke(np.maximum(np.abs(x), np.abs(y)) - 12.5, inside)
    stroke((np.abs(x) + np.abs(y)) / math.sqrt(2) - 12.5, inside)
    for s in range(8):
        middle = math.radians(s * 45)
        left = int(round(math.sin(middle) * 24.3 + size / 2 - 2.5))
        top = int(round(-math.cos(middle) * 24.3 + size / 2 - 2.5))
        for row, line in enumerate(SIGNS[s % len(SIGNS)]):
            for column, c in enumerate(line):
                if c == "#":
                    level[top + row, left + column] = 4
    img = canvas(size, size)
    paint(img, level, VIOLET)
    core = star(size, 4, [8], 3.2, VIOLET)
    lit = core[..., 3] > 0
    img[lit] = core[lit]
    return img


def arc(w=96, h=28):
    """A bow of light, thick in the middle and pointed at the ends. White: the game tints it."""
    img = canvas(w, h)
    x, y = grid(w, h)
    radius = 78.0
    cy = radius - h / 2 + 5
    r = np.hypot(x, y - cy)
    share = np.clip(np.abs(np.degrees(np.arctan2(x, cy - y))) / 34.0, 0, 1)
    thick = 4.6 * (1 - share ** 1.7)
    d = np.abs(r - radius)
    out = d < thick + 1.2
    img[out & (share < 1)] = (16, 14, 20, 150)
    img[d < thick] = (198, 198, 206, 235)
    img[d < thick * 0.45] = (255, 255, 255, 255)
    return img


ICONS = {
    "person": [
        "................",
        "......####......",
        "......####......",
        "......####......",
        "......####......",
        "....########....",
        "...##########...",
        "...##.####.##...",
        "...##.####.##...",
        "...##.####.##...",
        "......####......",
        "......####......",
        ".....##..##.....",
        ".....##..##.....",
        ".....##..##.....",
        "................",
    ],
    "beast": [
        "................",
        "................",
        "................",
        "............##..",
        "...########.###.",
        "..#############.",
        ".##############.",
        ".#.###########..",
        ".#.##########...",
        "...##########...",
        "...##.##.##.#...",
        "...##.##.##.#...",
        "...#..#...#.#...",
        "...#..#...#.#...",
        "................",
        "................",
    ],
    "spider": [
        "................",
        "..#..........#..",
        ".#.#........#.#.",
        ".#..#......#..#.",
        "#....######....#",
        "..#.########.#..",
        ".#.##########.#.",
        "#...########...#",
        ".....######.....",
        "...##.####.##...",
        "..#...####...#..",
        ".#....#..#....#.",
        ".#............#.",
        "................",
        "................",
        "................",
    ],
    "bow": [
        "................",
        "....####........",
        "......####......",
        ".......#.##.....",
        ".......#..##....",
        ".......#...##...",
        ".......#....#...",
        "..#....#....##..",
        ".##############.",
        "..#....#....##..",
        ".......#....#...",
        ".......#...##...",
        ".......#..##....",
        ".......#.##.....",
        "......####......",
        "....####........",
    ],
}


AMBER = [(52, 22, 6), (190, 104, 22), (255, 178, 54), (255, 236, 176)]


def eye(open_by, palette, wide=14.0):
    """An eye that opens: how far each lid is from the middle, in pixels."""
    size = 32
    x, y = grid(size, size)
    lid = open_by * np.clip(1 - (x / wide) ** 2, 0, 1) ** (0.75 if open_by < wide else 0.5)
    inside = (np.abs(y) < lid) & (np.abs(x) < wide)
    rim = np.zeros_like(inside)
    for dy in (-2, -1, 0, 1, 2):
        for dx in (-1, 0, 1):
            rim |= np.roll(np.roll(inside, dy, 0), dx, 1)
    img = canvas(size, size)
    level = np.zeros((size, size), int)
    level[rim] = 1
    level[inside] = 2
    level[(np.abs(y) < lid - 1.2) & inside] = 3
    paint(img, level, palette)
    r = np.hypot(x, y)
    img[inside & (r < 5.6)] = (*palette[3], 255)
    img[inside & (np.abs(x) < 1.6) & (r < 5.2)] = (*palette[0], 255)
    return img


def eyelid():
    """Side by side: five steps of doubt, being found out, and somebody who will not know what killed them."""
    return np.concatenate([eye(h, AMBER) for h in (1.6, 3.4, 5.2, 7.2, 9.2)] + [eye(13, RED, 13.01), eye(9.2, WHITE)], axis=1)


def icon(rows):
    solid = np.array([[c == "#" for c in row] for row in rows])
    img = canvas(16, 16)
    rim = np.zeros_like(solid)
    for dy, dx in ((0, 1), (1, 0), (0, -1), (-1, 0)):
        rim |= np.roll(np.roll(solid, dy, 0), dx, 1)
    img[rim & ~solid] = (16, 14, 20, 170)
    img[solid] = (255, 255, 255, 255)
    return img


# How high the splinters of a wave stand in each of its frames, in pixels from the bottom, column by column.
CREST = [
    [0, 0, 1, 2, 3, 5, 7, 9, 6, 8, 5, 3, 2, 1, 0, 0],
    [0, 1, 3, 4, 7, 9, 12, 15, 10, 13, 8, 6, 4, 2, 1, 0],
    [1, 2, 3, 6, 8, 7, 11, 13, 8, 12, 9, 5, 5, 3, 1, 1],
    [1, 1, 3, 4, 5, 4, 7, 8, 4, 7, 5, 3, 3, 1, 1, 0],
    [0, 1, 1, 2, 2, 1, 3, 4, 1, 3, 2, 1, 1, 1, 0, 0],
]
EMBER = [(58, 26, 26), (168, 52, 18), (246, 132, 30), (255, 226, 140)]


def crest(heights, frame):
    """Splinters of dark iron ground, molten at the root; they cool down from the tip."""
    img = canvas(16, 16)
    for x, tall in enumerate(heights):
        for up in range(tall):
            heat = 3 - int((up / max(tall, 1)) * 3.4) - (1 if frame > 2 else 0)
            img[15 - up, x] = (*EMBER[max(0, min(3, heat))], 255)
    return img


def save_particle(name, img):
    Image.fromarray(img, "RGBA").save(OUT.parent / "particle" / f"{name}.png")


def save(name, img):
    OUT.mkdir(parents=True, exist_ok=True)
    Image.fromarray(img, "RGBA").save(OUT / f"{name}.png")


def main():
    save("strong", star(32, 4, [15.8], 4.6, GREEN))
    save("unstoppable", star(32, 12, [15.8, 10.5], 6.0, RED))
    save("magic", runes())
    save("glint", star(16, 4, [7.9], 2.4, WHITE))
    save("dazed", star(16, 5, [7.5], 2.9, GOLD))
    save("threat_arc", arc())
    save("eyelid", eyelid())
    for name, rows in ICONS.items():
        save(f"threat_{name}", icon(rows))
    for i, heights in enumerate(CREST):
        save_particle(f"wave_crest_{i}", crest(heights, i))


if __name__ == "__main__":
    main()
