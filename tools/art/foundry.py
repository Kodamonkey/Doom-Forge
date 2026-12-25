"""Draws the iron of the sunken foundry: plates, grates, lamps, fire mouths, the crucible and the great door.

Needs Python 3, numpy and Pillow; run `python tools/art/foundry.py` from the project folder.
"""
from pathlib import Path
import json
import math

import numpy as np
from PIL import Image

OUT = Path(__file__).resolve().parents[2] / "src/main/resources/assets/doomforge/textures"

IRON = ["101116", "191b21", "24272f", "31353f", "414651", "555b68", "6e7583", "8b93a1"]
FIRE = ["2a0a0c", "5a140f", "a8281a", "e0561b", "ff9a2e", "ffd257", "fff3b8"]
SOOT = ["0b0a0d", "131116", "1c1a20", "282429"]


def rgb(h):
    return np.array([int(h[i:i + 2], 16) for i in (0, 2, 4)], float)


def ramp(v, colours):
    """Flat steps, as somebody who draws pixel by pixel would."""
    return rgb(colours[int(max(0, min(len(colours) - 1, v * len(colours))))])


def noise(w, h, seed, cell):
    """Soft blotches that repeat at the edges."""
    r = np.random.default_rng(seed).random((h // cell, w // cell))
    out = np.zeros((h, w))
    for y in range(h):
        for x in range(w):
            fy, fx = y / cell, x / cell
            y0, x0 = int(fy), int(fx)
            ty, tx = fy - y0, fx - x0
            y1, x1 = (y0 + 1) % r.shape[0], (x0 + 1) % r.shape[1]
            out[y, x] = (r[y0, x0] * (1 - tx) + r[y0, x1] * tx) * (1 - ty) + (r[y1, x0] * (1 - tx) + r[y1, x1] * tx) * ty
    return out


def grain(w, h, seed):
    fine = np.random.default_rng(seed + 100).random((h, w))
    return noise(w, h, seed, 4) * 0.6 + fine * 0.4


def canvas(w, h):
    return np.zeros((h, w, 4))


def put(a, x, y, colour, alpha=255):
    a[y, x, :3] = colour
    a[y, x, 3] = alpha


def save(a, name, animation=None):
    path = OUT / (name + ".png")
    path.parent.mkdir(parents=True, exist_ok=True)
    Image.fromarray(a.round().clip(0, 255).astype(np.uint8), "RGBA").save(path)
    meta = path.with_suffix(".png.mcmeta")
    if animation:
        meta.write_text(json.dumps({"animation": animation}, indent=2) + "\n", encoding="utf-8")


def tint(a, red, green, blue):
    """For what has to stand out in a dark room."""
    a[..., :3] = np.clip(a[..., :3] * np.array([red, green, blue]), 0, 255)


def panel(seed, tone=0.36):
    """A plate with its lit upper edge and its shadow below."""
    a = canvas(16, 16)
    g = grain(16, 16, seed)
    for y in range(16):
        for x in range(16):
            v = tone + (g[y, x] - 0.5) * 0.28
            if y == 0 or x == 0:
                v = tone + 0.24 + (g[y, x] - 0.5) * 0.1
            if y == 15 or x == 15:
                v = tone - 0.26
            put(a, x, y, ramp(v, IRON))
    return a


def rivet(a, x, y, head="8b93a1", foot="101116"):
    put(a, x, y, rgb(head))
    put(a, x, y + 1, rgb(foot))


def plates():
    a = panel(1)
    for x in (2, 13):
        for y in (2, 12):
            rivet(a, x, y)
    save(a, "block/foundry_plate")

    # A brace across it.
    a = panel(2)
    for i in range(1, 15):
        for d in (-1, 0, 1):
            y = 15 - i + d
            if 0 < y < 15:
                put(a, i, y, ramp((0.62, 0.46, 0.2)[d + 1], IRON))
    rivet(a, 3, 11)
    rivet(a, 12, 3)
    save(a, "block/foundry_plate_brace")

    # Slits to breathe through.
    a = panel(3)
    for y in (4, 7, 10):
        for x in range(3, 13):
            put(a, x, y, rgb("0b0c10"))
            put(a, x, y + 1, ramp(0.66, IRON))
    save(a, "block/foundry_plate_vent")

    # While the guardian lives something burns inside it.
    a = panel(1, 0.33)
    for x in range(4, 12):
        for y in (3, 12):
            put(a, x, y, rgb("0b0c10"))
    for i in range(5, 11):
        put(a, 3, i, rgb("0b0c10"))
        put(a, 12, i, rgb("0b0c10"))
    for x, y in ((2, 2), (13, 2), (2, 12), (13, 12)):
        rivet(a, x, y, "e0561b", "5a140f")
    for x, y in ((7, 6), (8, 6), (6, 7), (9, 7), (6, 8), (9, 8), (7, 9), (8, 9)):
        put(a, x, y, rgb("a8281a" if (x + y) % 2 else "e0561b"))
    save(a, "block/foundry_plate_sealed")


def grate():
    a = canvas(16, 16)
    g = grain(16, 16, 4)
    for y in range(16):
        for x in range(16):
            bar_x, bar_y = x in (0, 5, 10, 15), y in (0, 5, 10, 15)
            if bar_x or bar_y:
                v = 0.4 + (g[y, x] - 0.5) * 0.25 + (0.18 if bar_x and bar_y else 0) - (0.2 if y == 15 or x == 15 else 0)
                put(a, x, y, ramp(v, IRON))
    save(a, "block/foundry_grate")


def lamp():
    frames = 4
    a = canvas(16, 16 * frames)
    for f in range(frames):
        a[f * 16:(f + 1) * 16] = lamp_face(FIRE, 0.62 + 0.1 * math.sin(f * math.pi / 2), 30 + f)
    save(a, "block/foundry_lamp", {"frametime": 9, "interpolate": True})
    save(lamp_face(["120d10", "1c1315", "2a1a1a", "3a2320", "4a2d26"], 0.42, 30), "block/foundry_lamp_off")


def lamp_face(colours, heat, seed):
    a = panel(5)
    g = grain(16, 16, seed)
    for y in range(3, 13):
        for x in range(3, 13):
            far = math.hypot(x - 7.5, y - 8.5) / 6.4
            put(a, x, y, ramp(heat + 0.3 - far * 0.5 + (g[y, x] - 0.5) * 0.25, colours))
    for i in range(3, 13):
        put(a, i, 2, rgb(IRON[0]))
        put(a, 2, i, rgb(IRON[0]))
        put(a, i, 13, ramp(0.7, IRON))
        put(a, 13, i, ramp(0.6, IRON))
    # The cage.
    for y in range(3, 13):
        put(a, 7, y, rgb(IRON[2]))
        put(a, 8, y, rgb(IRON[1]))
    for x in range(3, 13):
        put(a, x, 8, rgb(IRON[2]))
    for x, y in ((1, 1), (14, 1), (1, 13), (14, 13)):
        put(a, x, y, rgb(IRON[7]))
    return a


def jet():
    a = panel(6, 0.3)
    glow = canvas(16, 16)
    for y in range(16):
        for x in range(16):
            far = math.hypot(x - 7.5, y - 7.5)
            if far < 6.6:
                if far > 5.4:
                    put(a, x, y, ramp(0.72 if x + y < 15 else 0.42, IRON))
                elif far > 4.3:
                    put(a, x, y, ramp(0.3, IRON))
                else:
                    slit = (x + y) % 3 == 0
                    put(a, x, y, rgb(SOOT[0] if not slit else "3a1a14"))
                    put(glow, x, y, ramp(1 - far / 6.5, FIRE))
            elif far < 8.6:
                put(a, x, y, ramp(0.22 + 0.1 * ((x * 7 + y * 3) % 3), SOOT + IRON[1:4]))
    for x, y in ((1, 1), (14, 1), (1, 13), (14, 13)):
        rivet(a, x, y)
    save(a, "block/fire_jet")
    save(glow, "block/fire_jet_glow")


def crucible():
    # The belly: iron with a band of cut signs.
    a = panel(7, 0.42)
    lit = canvas(16, 16)
    signs = ["1.1.111.1.1.11.1", "111.1.1.111.1..1", "1.1.111.1.1.11.1"]
    for x in range(16):
        put(a, x, 4, ramp(0.7, IRON))
        put(a, x, 10, rgb(IRON[0]))
        for y in range(5, 10):
            put(a, x, y, ramp(0.24, IRON))
    for row, text in enumerate(signs):
        for x, mark in enumerate(text):
            if mark == "1":
                put(a, x, 6 + row, rgb("0b0c10"))
                put(lit, x, 6 + row, rgb("ff9a2e" if (x + row) % 3 else "ffd257"))
    # Old bronze, not iron: it is the one thing in its room that is told from the walls.
    tint(a, 2.3, 1.75, 1.25)
    save(a, "block/crucible_side")
    save(lit, "block/crucible_signs")
    # What is in it: a crust, or metal.
    g = grain(16, 16, 8)
    cold = canvas(16, 16)
    for y in range(16):
        for x in range(16):
            put(cold, x, y, ramp(g[y, x], SOOT))
    for x, y in ((4, 5), (5, 5), (5, 6), (6, 7), (9, 9), (10, 9), (10, 10), (8, 4), (3, 10), (7, 8), (11, 6), (11, 7), (6, 11), (12, 12)):
        put(cold, x, y, rgb("c2401a" if (x + y) % 2 else "8a1f12"))
    save(cold, "block/crucible_slag")
    frames = 6
    hot = canvas(16, 16 * frames)
    for f in range(frames):
        turn = 2 * math.pi * f / frames
        one, two = noise(16, 16, 50, 4), noise(16, 16, 51, 4)
        for y in range(16):
            for x in range(16):
                v = 0.5 + 0.5 * math.sin(6 * one[y, x] + turn) * 0.6 + (two[y, x] - 0.5) * 0.7
                put(hot, x, f * 16 + y, ramp(0.35 + v * 0.55, FIRE))
    save(hot, "block/crucible_metal", {"frametime": 5, "interpolate": True})


DOOR_W, DOOR_H = 80, 96


def door():
    """Five blocks by six. What lights up is in three other pictures of the same size: a seal, the other, and the rest."""
    a = canvas(DOOR_W, DOOR_H)
    left, right, whole = canvas(DOOR_W, DOOR_H), canvas(DOOR_W, DOOR_H), canvas(DOOR_W, DOOR_H)
    big = np.tile(noise(80, 96, 9, 8), (1, 1))
    fine = np.random.default_rng(12).random((DOOR_H, DOOR_W))
    for y in range(DOOR_H):
        for x in range(DOOR_W):
            v = 0.3 + (big[y, x] - 0.5) * 0.3 + (fine[y, x] - 0.5) * 0.1
            # Rust and soot run down from the seams.
            v -= 0.08 * max(0.0, math.sin(x * 1.7) * math.sin(x * 0.43)) * (y % 32) / 32
            put(a, x, y, ramp(v, IRON))

    def bar(x0, y0, x1, y1, tone=0.5):
        for y in range(y0, y1):
            for x in range(x0, x1):
                v = tone + (fine[y, x] - 0.5) * 0.12 + (big[y, x] - 0.5) * 0.15
                if y == y0 or x == x0:
                    v += 0.2
                if y == y1 - 1 or x == x1 - 1:
                    v -= 0.28
                put(a, x, y, ramp(v, IRON))

    for y in (32, 64):
        for x in range(DOOR_W):
            put(a, x, y, rgb(IRON[0]))
            put(a, x, y + 1, ramp(0.55, IRON))
    # The frame and the cross pieces: Relief in the renderer follows the same numbers.
    bar(0, 0, 80, 8)
    bar(0, 88, 80, 96)
    bar(0, 8, 8, 88)
    bar(72, 8, 80, 88)
    bar(36, 8, 44, 88, 0.46)
    bar(8, 66, 72, 74, 0.46)
    for x in list(range(4, 80, 12)):
        for y in (3, 91, 69):
            rivet(a, min(x, 78), y)
    for y in range(14, 88, 12):
        for x in (3, 76, 39):
            rivet(a, x, y)

    def seal(cx, cy, r, lit):
        for y in range(cy - r - 1, cy + r + 2):
            for x in range(cx - r - 1, cx + r + 2):
                far = math.hypot(x - cx + 0.5, y - cy + 0.5)
                turn = math.atan2(y - cy + 0.5, x - cx + 0.5)
                if far <= r:
                    light = -math.cos(turn - math.pi / 4) * 0.2
                    if far > r - 2:
                        put(a, x, y, ramp(0.6 + light, IRON))
                    elif far > r - 5:
                        sign = int((turn + math.pi) / math.pi * 12) % 2 == 0 and r - 4.4 < far < r - 2.4
                        put(a, x, y, rgb("0b0c10") if sign else ramp(0.28, IRON))
                        if sign:
                            put(lit, x, y, rgb("ff9a2e"))
                    elif far > r - 6.2:
                        put(a, x, y, ramp(0.55 - light, IRON))
                        put(lit, x, y, rgb("e0561b"), 150)
                    else:
                        put(a, x, y, ramp(0.16 + (fine[y, x] - 0.5) * 0.1, IRON))
                        put(lit, x, y, ramp(0.95 - far / (r - 5) * 0.55 + (fine[y, x] - 0.5) * 0.2, FIRE))
        # A crucible cut in the middle of it.
        cup = ["#......#", "########", ".######.", "..####..", "...##...", "..####.."]
        for dy, row in enumerate(cup):
            for dx, mark in enumerate(row):
                if mark == "#":
                    put(a, cx - 4 + dx, cy - 3 + dy, ramp(0.62, IRON))
                    put(lit, cx - 4 + dx, cy - 3 + dy, rgb("fff3b8"))

    seal(22, 42, 13, left)
    seal(58, 42, 13, right)
    # The old signs over the seals: lit once both burn.
    words = [
        "#.#.###.#..##.#.###..#.#.##",
        "###..#..##.#.##.#.##.###.#.",
        "#.#.##..#.##..#.##.#..#..##",
        "#.#..##.#..#.##.#..##.#.##.",
    ]
    for half in (9, 45):
        for dy, row in enumerate(words):
            for dx, mark in enumerate(row):
                if mark == "#":
                    put(a, half + dx, 14 + dy * 2, rgb("0b0c10"))
                    put(a, half + dx, 15 + dy * 2, rgb("0b0c10"))
                    put(whole, half + dx, 14 + dy * 2, rgb("ffd257"))
                    put(whole, half + dx, 15 + dy * 2, rgb("ff9a2e"))
    for y in range(9, 88):
        put(whole, 39, y, rgb("ff9a2e"))
        put(whole, 40, y, rgb("e0561b"))
    # Seen by the light of a few lamps, twenty blocks away.
    tint(a, 1.75, 1.7, 1.65)
    save(a, "entity/foundry_door")
    save(left, "entity/foundry_door_left")
    save(right, "entity/foundry_door_right")
    save(whole, "entity/foundry_door_whole")


if __name__ == "__main__":
    plates()
    grate()
    lamp()
    jet()
    crucible()
    door()
