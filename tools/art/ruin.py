"""Draws the textures of the ruins and writes the models of their blocks. Run from anywhere: python tools/art/ruin.py"""
import math

import numpy as np

from murk import ASH, ASSETS, EMBER, IRON, box, layers, paint, plates, rgb, save, turned, write

STONE = ["#202024", "#2b2b30", "#38383e", "#46464d", "#55555c", "#68686f"]
STATUE = ["#33333b", "#44444d", "#565660", "#6a6a75", "#7f7f8a", "#9898a2"]
CLOTH = ["#3a3544", "#524b5e", "#6d657a", "#898196", "#a59db0", "#c0b9c9"]
GREEN = ["#0f3d2c", "#17704a", "#2bb673", "#5bf09a", "#c8ffdc"]

# Letters of the people of the forge: a stem, and what hangs from it.
GLYPHS = [
    ["#.#", "#.#", "###", ".#.", ".#."],
    [".#.", "##.", ".#.", ".##", ".#."],
    ["#..", "##.", "#.#", "##.", "#.."],
    ["###", ".#.", ".#.", "#.#", "#.#"],
    [".#.", "#.#", ".#.", ".#.", "###"],
    ["..#", ".##", "#.#", ".##", "..#"],
    ["#.#", "##.", "#..", "##.", "#.#"],
    [".#.", "###", ".#.", "#.#", ".#."],
]


def bevel(tone, light=0.2, dark=0.2):
    """Lit from above and from the left, like the stone of the game."""
    tone[0, :] += light
    tone[:, 0] += light * 0.6
    tone[-1, :] -= dark
    tone[:, -1] -= dark * 0.6
    return tone


def glyph(mask, which, x, y):
    for j, row in enumerate(GLYPHS[which % len(GLYPHS)]):
        for i, c in enumerate(row):
            if c == "#" and 0 <= y + j < mask.shape[0] and 0 <= x + i < mask.shape[1]:
                mask[y + j, x + i] = True


def carve(stone, mask, palette, strength):
    """Cuts the letters into the stone, dark over their upper edge, and gives back their light on its own."""
    above = np.roll(mask, 1, axis=0) & ~mask
    stone[np.roll(mask, -1, axis=0) & ~mask] = (*rgb(STONE[0]), 255)
    stone[above] = (*rgb(STONE[4]), 255)
    stone[mask] = (*rgb(palette[0]), 255)
    light = paint(np.clip(strength, 0, 0.99), palette[1:])
    light[~mask] = 0
    return light


def dark_iron():
    tone = bevel(0.36 + layers(16, 4, 3, 3) * 0.22, 0.34, 0.24)
    tone[7, :] = 0.12
    tone[8, :] += 0.16
    for x in (3, 12):
        for y in (3, 11):
            tone[y, x] = 0.9
            tone[y + 1, x] = 0.62
            tone[y + 1, x + 1] = 0.08
            tone[y, x + 1] = 0.2
    out = paint(np.clip(tone, 0, 0.99), IRON)
    # Rust, where the seams let the water in.
    rust = layers(16, 4, 77, 2)
    for y in (6, 9, 14):
        for x in range(16):
            if rust[y, x] > 0.6:
                out[y, x] = (*rgb("#5a3024" if y != 14 else "#43261f"), 255)
    save(out, "block/dark_iron.png")


def runes():
    for name, palette in (("ember_runes", EMBER), ("veiled_runes", GREEN)):
        for i in range(3):
            stone = paint(np.clip(bevel(0.42 + layers(16, 4, 30 + i, 3) * 0.26, 0.2, 0.28), 0, 0.99), STONE)
            stone[2, 2:14] = stone[13, 2:14] = (*rgb(STONE[1]), 255)
            mask = np.zeros((16, 16), bool)
            glyph(mask, i * 2, 3, 5)
            glyph(mask, i * 2 + 5, 9, 5)
            light = carve(stone, mask, palette, 0.45 + layers(16, 4, 60 + i, 2) * 0.5)
            save(stone, f"block/{name}_{i}.png")
            save(light, f"block/{name}_{i}_glow.png")
            write(ASSETS / f"models/block/{name}_{i}.json", {"parent": "doomforge:block/glowing_ore", "textures": {
                "all": f"doomforge:block/{name}_{i}", "veins": f"doomforge:block/{name}_{i}_glow"}})
        write(ASSETS / f"blockstates/{name}.json", {"variants": {
            "": [{"model": f"doomforge:block/{name}_{i}"} for i in range(3)]}})
        write(ASSETS / f"models/item/{name}.json", {"parent": f"doomforge:block/{name}_0"})


def cube(name):
    write(ASSETS / f"models/block/{name}.json", {"parent": "minecraft:block/cube_all",
                                                 "textures": {"all": f"doomforge:block/{name}"}})
    write(ASSETS / f"models/item/{name}.json", {"parent": f"doomforge:block/{name}"})


def ash():
    tone = 0.52 + layers(16, 4, 41, 3) * 0.36
    specks = np.random.default_rng(6).random((16, 16))
    tone[specks > 0.95] -= 0.26
    tone[specks < 0.05] += 0.12
    save(paint(np.clip(tone, 0, 0.99), ASH), "block/ash_block.png")
    cube("ash_block")
    write(ASSETS / "blockstates/ash_block.json", {"variants": {
        "": [{"model": "doomforge:block/ash_block"} | ({"y": y} if y else {}) for y in (0, 90, 180, 270)]}})
    cube("dark_iron")
    write(ASSETS / "blockstates/dark_iron.json", {"variants": {"": {"model": "doomforge:block/dark_iron"}}})


def root():
    ys, xs = np.mgrid[0:16, 0:16]
    twist = xs + 1.7 * np.sin(ys * math.pi / 8) + 0.8 * np.sin(ys * math.pi / 4 + 1)
    grain = np.sin(twist * math.pi / 2) * 0.5 + 0.5
    tone = grain * 0.42 + layers(16, 4, 90, 2) * 0.3 + 0.04
    save(paint(np.clip(tone, 0, 0.84), ASH), "block/ash_root.png")
    far = np.hypot(xs - 7.5, ys - 7.5)
    rings = np.sin(far * 1.9 + layers(16, 4, 91, 2) * 2.5) * 0.5 + 0.5
    end = rings * 0.38 + 0.2
    end[(far > 7) | (xs % 15 == 0) | (ys % 15 == 0)] = 0.12
    save(paint(np.clip(end, 0, 0.84), ASH), "block/ash_root_end.png")
    write(ASSETS / "models/block/ash_root.json", {"parent": "minecraft:block/cube_column", "textures": {
        "side": "doomforge:block/ash_root", "end": "doomforge:block/ash_root_end"}})
    write(ASSETS / "models/item/ash_root.json", {"parent": "doomforge:block/ash_root"})
    write(ASSETS / "blockstates/ash_root.json", {"variants": {
        "axis=y": {"model": "doomforge:block/ash_root"},
        "axis=z": {"model": "doomforge:block/ash_root", "x": 90},
        "axis=x": {"model": "doomforge:block/ash_root", "x": 90, "y": 90}}})


def veil():
    """Heavy folds, moth-eaten; the last block ends in rags."""
    ys, xs = np.mgrid[0:16, 0:16]
    folds = np.sin(xs * math.pi / 4 + 0.6) * 0.5 + 0.5
    tone = folds * 0.55 + layers(16, 4, 12, 3) * 0.3 + 0.06
    whole = paint(np.clip(tone, 0, 0.99), CLOTH)
    worn = layers(16, 8, 15, 2)
    whole[worn > 0.93] = 0
    save(whole, "block/ash_veil.png")
    end = whole.copy()
    rng = np.random.default_rng(4)
    for x in range(16):
        reach = 7 + int(6 * (0.5 + 0.5 * math.sin(x * 1.3))) + rng.integers(0, 3)
        end[min(16, reach):, x] = 0
        if reach < 16:
            end[reach - 1, x] = (*rgb(CLOTH[0]), 255)
    save(end, "block/ash_veil_end.png")
    for name in ("ash_veil", "ash_veil_end"):
        cloth = box((0, 0, 0.6), (16, 16, 0.6), "#cloth", skip=("down", "up", "west", "east"))
        write(ASSETS / f"models/block/{name}.json", {
            "render_type": "minecraft:cutout", "ambientocclusion": False,
            "textures": {"particle": "doomforge:block/ash_veil", "cloth": f"doomforge:block/{name}"},
            "elements": [cloth]})
    write(ASSETS / "blockstates/ash_veil.json", {"variants": {
        f"end={str(end).lower()},facing={side}": {"model": "doomforge:block/ash_veil" + ("_end" if end else "")} | (
            {"y": y} if y else {})
        for end in (False, True) for side, y in SIDES}})
    write(ASSETS / "models/item/ash_veil.json", {"parent": "minecraft:item/generated", "textures": {
        "layer0": "doomforge:block/ash_veil_end"}})


SIDES = (("north", 0), ("east", 90), ("south", 180), ("west", 270))


def trap():
    """A heap of ash with coals in it, and the same coals under a cracked slab."""
    own, seam = plates(47)
    far = np.hypot(*(np.mgrid[0:16, 0:16] - 7.5))
    heat = np.clip(1.25 - far / 7.5, 0, 1) * (0.55 + 0.45 * layers(16, 4, 71, 2))
    heap = paint(np.clip(0.25 + layers(16, 4, 72, 3) * 0.42, 0, 0.99), ASH)
    heap[far + layers(16, 4, 73, 2) * 3 > 8.2] = 0
    coals = (np.random.default_rng(9).random((16, 16)) * 0.6 + heat * 0.7 > 0.86) & (far < 5.6)
    heap[coals] = (*rgb(ASH[0]), 255)
    save(heap, "block/ember_trap_heap.png")
    tile = paint(np.clip(bevel(0.42 + np.random.default_rng(1).random(9)[own] * 0.16
                               + layers(16, 4, 74, 2) * 0.14, 0.16, 0.24), 0, 0.99), STONE)
    cracks = seam & (far < 7)
    tile[seam] = (*rgb(STONE[0]), 255)
    save(tile, "block/ember_trap_tile.png")
    for kind, mask in (("heap", coals), ("tile", cracks)):
        for look, level in (("armed", 0.34), ("out", 0.06), ("waking", None)):
            frames = []
            for i in range(8 if level is None or look == "armed" else 1):
                breath = 0.5 + 0.5 * math.sin(2 * math.pi * i / 8)
                strength = heat * 0.45 + (level + 0.16 * breath if level is not None else 0.62 + 0.2 * breath)
                frame = paint(np.clip(strength, 0, 0.99), EMBER)
                frame[~mask] = 0
                frames.append(frame)
            save(np.vstack(frames), f"block/ember_trap_{kind}_{look}.png",
                 frametime=None if len(frames) == 1 else 2 if look == "waking" else 8)
    variants = {}
    for look, glow in (("armed", 13), ("waking", 15), ("out", 6), ("spent", None)):
        for kind in ("heap", "tile"):
            textures = {"particle": f"doomforge:block/ember_trap_{kind}", "base": f"doomforge:block/ember_trap_{kind}"}
            if kind == "heap":
                elements = [flat(0.25, "#base"), turned((3, 0, 5), (12, 1.2, 11), "#base", "y", 22.5, (8, 0, 8)),
                            box((5, 0.8, 4.5), (11, 2, 11), "#base")]
            else:
                elements = [box((0, 0, 0), (16, 16, 16), "#base")]
            if glow is not None:
                textures["glow"] = f"doomforge:block/ember_trap_{kind}_{look}"
                if kind == "heap":
                    elements += [flat(0.3, "#glow", glow), flat(1.25, "#glow", glow), flat(2.05, "#glow", glow, 5, 4.5, 11, 11)]
                else:
                    elements.append(box((-0.01, -0.01, -0.01), (16.01, 16.01, 16.01), "#glow", glow=glow, uv=[0, 0, 16, 16]))
            write(ASSETS / f"models/block/ember_trap_{kind}_{look}.json", {
                "parent": "minecraft:block/block", "render_type": "minecraft:cutout", "textures": textures,
                "elements": elements})
            variants[f"look={look},sunk={str(kind == 'tile').lower()}"] = {"model": f"doomforge:block/ember_trap_{kind}_{look}"}
    write(ASSETS / "blockstates/ember_trap.json", {"variants": variants})


def flat(y, texture, glow=None, x0=0, z0=0, x1=16, z1=16):
    return box((x0, y, z0), (x1, y, z1), texture, glow=glow, skip=("down", "north", "south", "west", "east"))


def tall(name, lower, upper, textures):
    """Models of the two halves."""
    parts = {"lower": lower, "upper": upper}
    for half, elements in parts.items():
        write(ASSETS / f"models/block/{name}_{half}.json", {
            "parent": "minecraft:block/block", "render_type": "minecraft:cutout", "textures": textures, "elements": elements})


def lifted(elements, by):
    out = []
    for e in elements:
        e = dict(e) | {"from": [e["from"][0], e["from"][1] + by, e["from"][2]], "to": [e["to"][0], e["to"][1] + by, e["to"][2]]}
        if "rotation" in e:
            o = e["rotation"]["origin"]
            e["rotation"] = dict(e["rotation"]) | {"origin": [o[0], o[1] + by, o[2]]}
        # What takes its place in the texture from its height would run out of it.
        lo, hi = e["from"][1] - by, e["to"][1] - by
        e["faces"] = {f: v if "uv" in v or f in ("up", "down") else dict(v) | {"uv": side_uv(e, f, lo, hi)}
                      for f, v in e["faces"].items()}
        out.append(e)
    return out


def side_uv(e, face, lo, hi):
    a, b = e["from"], e["to"]
    x = {"north": (16 - b[0], 16 - a[0]), "south": (a[0], b[0]), "west": (a[2], b[2]), "east": (16 - b[2], 16 - a[2])}[face]
    return [x[0], 16 - hi, x[1], 16 - lo]


def tall_item(name, lower, upper, textures):
    write(ASSETS / f"models/item/{name}.json", {
        "parent": "minecraft:block/block", "render_type": "minecraft:cutout", "textures": textures,
        "elements": lower + lifted(upper, 16),
        "display": {
            "gui": {"rotation": [20, 145, 0], "translation": [0, -3.6, 0], "scale": [0.46, 0.46, 0.46]},
            "ground": {"translation": [0, 1, 0], "scale": [0.22, 0.22, 0.22]},
            "fixed": {"translation": [0, -4, 0], "scale": [0.45, 0.45, 0.45]},
            "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 0.5, 0], "scale": [0.26, 0.26, 0.26]},
            "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [0, -1.5, 0], "scale": [0.28, 0.28, 0.28]}}})


# Of the face with the letters: 13 wide and 27 high, counted from its top left corner as it is seen.
FACE_W, FACE_H = 13, 27


def ember_mark(mask, x, y):
    """The ember that does not cool: a point of fire in a rhombus."""
    for j in range(-4, 5):
        for i in range(-4, 5):
            if abs(i) + abs(j) in (0, 1, 4):
                mask[y + j, x + i] = True


def stele():
    """Twice as fine as the rest, so that what is on it looks like writing and not like a sign."""
    w, h = FACE_W * 2, FACE_H * 2
    tone = 0.36 + layers(64, 8, 25, 4) * 0.3
    # Worn darker where the rain runs.
    tone[:, 0:2] += 0.14
    tone[:, w - 2:w] -= 0.14
    stone = paint(np.clip(tone, 0, 0.99), STONE)
    rng = np.random.default_rng(31)
    mask = np.zeros((64, 64), bool)
    ember_mark(mask, w // 2 - 1, 14)
    for row in range(4):
        for col in range(5):
            if rng.random() > 0.08:
                glyph(mask, int(rng.integers(0, 8)), 3 + col * 4 + (col > 1) + (col > 2), 22 + row * 7)
    crack, x = np.zeros((64, 64), bool), 19.0
    for y in range(4, 34):
        crack[y, int(np.clip(x, 0, w - 1))] = True
        x += rng.choice([-1, 0, 0, 0, 1])
    mask &= ~crack
    light = carve(stone, mask, EMBER, 0.4 + layers(64, 16, 26, 2) * 0.5)
    stone[crack] = (*rgb(STONE[0]), 255)
    save(stone, "block/stele.png")
    save(light, "block/stele_glow.png")
    save(paint(np.clip(bevel(0.36 + layers(16, 4, 27, 3) * 0.3, 0.12, 0.1), 0, 0.99), STONE), "block/stele_side.png")

    def slab(a, b, top):
        """A box whose front takes its place in the drawing. top: height of the top of its half in the drawing."""
        e = box(a, b, "#side")
        e["faces"]["north"] = {"texture": "#front", "uv": place(a, b, top)}
        return e

    def place(a, b, top):
        return [(14.5 - b[0]) / 2, (top - b[1]) / 2, (14.5 - a[0]) / 2, (top - a[1]) / 2]

    def lit(a, b, top):
        z = a[2] - 0.02
        e = box((a[0], a[1], z), (b[0], b[1], z), "#glow", glow=14, skip=("down", "up", "south", "west", "east"))
        e["faces"]["north"]["uv"] = place(a, b, top)
        return e

    shaft = ((1.5, 3, 5), (14.5, 16, 11))
    high = [((1.5, 0, 5), (14.5, 8, 11)), ((1.5, 8, 5.3), (12.5, 11, 10.7)), ((3.5, 11, 5.6), (9.5, 14, 10.4))]
    textures = {"particle": "doomforge:block/stele_side", "front": "doomforge:block/stele",
                "side": "doomforge:block/stele_side", "glow": "doomforge:block/stele_glow"}
    lower = [box((0, 0, 3), (16, 2, 13), "#side"), box((0.8, 2, 4), (15.2, 3, 12), "#side"), slab(*shaft, 30), lit(*shaft, 30)]
    upper = [slab(a, b, 14) for a, b in high] + [lit(a, b, 14) for a, b in high]
    tall("stele", lower, upper, textures)
    tall_item("stele", lower, upper, textures)
    write(ASSETS / "blockstates/stele.json", {"variants": {
        f"facing={side},half={half}": {"model": f"doomforge:block/stele_{half}"} | ({"y": y} if y else {})
        for side, y in SIDES for half in ("lower", "upper")}})


def knight():
    ys, xs = np.mgrid[0:16, 0:16]
    save(paint(np.clip(0.3 + layers(16, 4, 81, 3) * 0.44 - ys * 0.006, 0, 0.99), STATUE), "block/stone_knight.png")
    folds = np.sin(xs * math.pi / 2 + 0.7) * 0.5 + 0.5
    save(paint(np.clip(0.12 + folds * 0.38 + layers(16, 4, 82, 3) * 0.3, 0, 0.99), STATUE), "block/stone_knight_cloth.png")
    save(paint(np.clip(0.5 + layers(16, 4, 83, 3) * 0.44, 0, 0.99), STATUE), "block/stone_knight_edge.png")
    save(paint(np.clip(layers(16, 4, 84, 2) * 0.16, 0, 0.99), STATUE), "block/stone_knight_dark.png")
    s, c, e, k = "#stone", "#cloth", "#edge", "#dark"
    textures = {"particle": "doomforge:block/stone_knight", "stone": "doomforge:block/stone_knight",
                "cloth": "doomforge:block/stone_knight_cloth", "edge": "doomforge:block/stone_knight_edge",
                "dark": "doomforge:block/stone_knight_dark"}
    lower = [
        box((1, 0, 1), (15, 2.5, 15), s), box((2, 2.5, 2), (14, 4, 14), e),
        # Feet, skirt of the surcoat and its belt.
        box((4.3, 4, 4.6), (7.4, 6, 9), e), box((8.6, 4, 4.6), (11.7, 6, 9), e),
        box((4.2, 5.6, 6), (11.8, 12, 11), c), box((4.8, 12, 6.4), (11.2, 16, 10.6), c),
        box((4.5, 14.4, 6.1), (11.5, 15.8, 10.9), e),
        # The cloak behind him.
        turned((3.2, 4.4, 11), (12.8, 16, 12), c, "x", 0, (8, 16, 11)),
        # The blade, planted in the plinth.
        box((7.1, 4, 3.5), (8.9, 16, 4.3), e), box((7.7, 4, 3.35), (8.3, 16, 4.45), k),
    ]
    body = [
        box((4, 0, 6), (12, 9, 10.8), s), box((5, 1, 5.5), (11, 8, 6.2), e),
        box((3.2, 0, 10.8), (12.8, 9.4, 11.9), c),
        turned((2.2, 1.8, 6.6), (4.6, 8.4, 9.8), s, "x", -22.5, (3.4, 8, 8.2)),
        turned((11.4, 1.8, 6.6), (13.8, 8.4, 9.8), s, "x", -22.5, (12.6, 8, 8.2)),
    ]
    hands = [
        turned((2.6, 2.6, 4.6), (8, 4.8, 6.8), s, "y", 22.5, (3.6, 3, 5.7)),
        turned((8, 2.6, 4.6), (13.4, 4.8, 6.8), s, "y", -22.5, (12.4, 3, 5.7)),
        box((6.4, 2.4, 3), (9.6, 5, 5.2), e),
        box((7.1, 0, 3.5), (8.9, 1.2, 4.3), e), box((4.6, 1.2, 3.2), (11.4, 2.4, 4.6), s),
        box((7.3, 5, 3.4), (8.7, 6.4, 4.8), k),
    ]
    left = turned((1.4, 7, 5.6), (5.2, 10, 11), e, "z", 22.5, (3.4, 8, 8))
    right = turned((10.8, 7, 5.6), (14.6, 10, 11), e, "z", -22.5, (12.6, 8, 8))
    head = [
        box((6.4, 8.8, 6.8), (9.6, 10, 9.8), k),
        box((5.4, 9.6, 5.4), (10.6, 14.4, 10.6), s), box((5.8, 14.4, 5.8), (10.2, 15.2, 10.2), e),
        box((5.2, 11.9, 5.2), (10.8, 12.7, 8), k), box((7.6, 9.6, 5), (8.4, 14.8, 5.6), e),
        box((5.2, 12.7, 5.1), (10.8, 13.4, 10.8), e),
    ]
    stump = [
        box((4, 0, 6), (12, 4.6, 10.8), s), box((5, 1, 5.5), (10, 4, 6.2), e), box((4, 4.6, 6.4), (8.5, 6.6, 10.8), s),
        box((4.4, 6.6, 7.4), (6.6, 7.6, 10), k), box((3.2, 0, 10.8), (9.6, 6, 11.9), c), box((9.6, 0, 10.8), (12.8, 3, 11.9), c),
        turned((2.2, 1, 6.6), (4.6, 7, 9.8), s, "x", -22.5, (3.4, 7, 8.2)),
        box((11.4, 0, 7), (13.4, 2.4, 9.8), k),
        box((7.1, 0, 3.5), (8.9, 1.2, 4.3), e), box((4.6, 1.2, 3.2), (8.6, 2.4, 4.6), s),
        turned((2.6, 2.6, 4.6), (8, 4.8, 6.8), s, "y", 22.5, (3.6, 3, 5.7)), box((6.4, 2.4, 3), (8.6, 4.6, 5.2), e),
    ]
    tall("stone_knight", lower, body + hands + [left, right] + head, textures)
    write(ASSETS / "models/block/stone_knight_upper_broken.json", {
        "parent": "minecraft:block/block", "render_type": "minecraft:cutout", "textures": textures, "elements": stump})
    tall_item("stone_knight", lower, body + hands + [left, right] + head, textures)
    write(ASSETS / "blockstates/stone_knight.json", {"variants": {
        f"broken={str(broken).lower()},facing={side},half={half}": {
            "model": f"doomforge:block/stone_knight_{half}" + ("_broken" if broken and half == "upper" else "")}
        | ({"y": y} if y else {})
        for broken in (False, True) for side, y in SIDES for half in ("lower", "upper")}})


def brazier():
    """An iron bowl on a foot of stone, one of its sides broken off, with a low fire. Drawn with what the forge is made of."""
    textures = {k: f"doomforge:block/{v}" for k, v in {"particle": "forge_iron", "iron": "forge_iron", "stone": "forge_stone",
                                                       "coals": "forge_coals_lit", "fire": "forge_fire"}.items()}
    flame = {"origin": [8, 8, 8], "axis": "y", "angle": 45}
    elements = [
        box((4, 0, 4), (12, 2, 12), "#stone"), box((6, 2, 6), (10, 5, 10), "#stone"),
        box((2, 5, 2), (14, 7, 14), "#iron"),
        box((1, 6, 1), (15, 11, 3), "#iron"), box((1, 6, 3), (3, 11, 15), "#iron"),
        box((13, 6, 3), (15, 11, 9), "#iron"), box((13, 6, 9), (15, 8.5, 15), "#iron"),
        box((3, 6, 13), (7, 10, 15), "#iron"), box((7, 6, 13), (13, 8, 15), "#iron"),
        flat(9, "#coals", glow=15, x0=3, z0=3, x1=13, z1=13),
        box((3, 8.5, 8), (13, 18, 8), "#fire", glow=15, rotation=flame, uv=[0, 0, 16, 16], skip=("up", "down", "east", "west")),
        box((8, 8.5, 3), (8, 18, 13), "#fire", glow=15, rotation=flame, uv=[0, 0, 16, 16], skip=("up", "down", "north", "south")),
    ]
    write(ASSETS / "models/block/brazier.json", {"parent": "minecraft:block/block", "render_type": "minecraft:cutout",
                                                 "textures": textures, "elements": elements})
    write(ASSETS / "models/item/brazier.json", {"parent": "doomforge:block/brazier"})
    write(ASSETS / "blockstates/brazier.json", {"variants": {
        "": [{"model": "doomforge:block/brazier"} | ({"y": y} if y else {}) for y in (0, 90, 180, 270)]}})


def reading():
    """The stone that is read: its slab, and on its own what glows."""
    w, h = 248, 168
    tone = 0.3 + layers(256, 8, 101, 5)[:h, :w] * 0.3
    ys, xs = np.mgrid[0:h, 0:w]
    rng = np.random.default_rng(102)
    # Its outline: straight where the chisel went, bitten where the years did.
    bites = lambda n, seed: (np.interp(np.arange(n) / 12, np.arange(n // 12 + 2),
                                       np.random.default_rng(seed).random(n // 12 + 2) ** 3) * 7).astype(int)
    top, low, left, right = bites(w, 1) + 1, bites(w, 2) + 1, bites(h, 3) + 1, bites(h, 4) + 1
    inside = np.minimum.reduce([ys - top[None, :], h - 1 - low[None, :] - ys, xs - left[:, None], w - 1 - right[:, None] - xs])
    tone[(inside >= 0) & (inside < 2)] += 0.22
    lower = np.minimum(h - 1 - low[None, :] - ys, w - 1 - right[:, None] - xs)
    tone[(lower >= 0) & (lower < 3)] -= 0.3
    frame = np.minimum.reduce([ys - 9, h - 10 - ys, xs - 9, w - 10 - xs])
    tone[frame == 0] -= 0.22
    tone[frame == 1] += 0.1
    # Darker behind the words, so they are read.
    tone -= 0.12 * np.clip(frame / 26, 0, 1)
    out = paint(np.clip(tone, 0, 0.99), STONE)
    mask = np.zeros((h, w), bool)
    for i, x in enumerate(range(24, w - 26, 9)):
        if abs(x + 1 - w / 2) > 16:
            glyph(mask, int(rng.integers(0, 8)), x, 16)
            glyph(mask, int(rng.integers(0, 8)), x, h - 21)
    # In the middle of both bands, the ember that does not cool.
    for y in (18, h - 19):
        ember_mark(mask, w // 2, y)
    light = carve(out, mask, EMBER, 0.45 + layers(256, 32, 103, 2)[:h, :w] * 0.5)
    crack, x = np.zeros((h, w), bool), 196.0
    for y in range(0, 64):
        crack[y, int(x)] = True
        x += rng.choice([-1, 0, 0, 1, 1])
    out[crack] = (*rgb(STONE[0]), 255)
    light[crack] = 0
    out[inside < 0] = 0
    light[inside < 0] = 0
    for name, art in (("stele", out), ("stele_glow", light)):
        sheet = np.zeros((256, 256, 4), np.uint8)
        sheet[:h, :w] = art
        save(sheet, f"gui/{name}.png")


if __name__ == "__main__":
    dark_iron()
    runes()
    ash()
    root()
    veil()
    trap()
    stele()
    knight()
    brazier()
    reading()
