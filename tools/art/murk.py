"""Draws the fog's textures and writes the models of its two blocks. Run from anywhere: python tools/art/murk.py"""
import json
import math
from pathlib import Path

import numpy as np
from PIL import Image

ASSETS = Path(__file__).resolve().parents[2] / "src/main/resources/assets/doomforge"
TEX = ASSETS / "textures"

ASH = ["#1d1a24", "#2b2733", "#3b3547", "#4f475e", "#6a617c", "#8b819c", "#b3a9c0"]
IRON = ["#17161b", "#26252d", "#383842", "#50515d", "#6d6f7c", "#9497a3"]
VIOLET = ["#33204d", "#533080", "#7a49b8", "#a778e8", "#d3b4ff"]
EMBER = ["#4a1410", "#8c2814", "#d4501c", "#ff8a2e", "#ffc35c", "#fff1b8"]
FLAME = ["#c98a2e", "#f0b84a", "#ffdf86", "#fff4c8", "#fffdf0"]


def rgb(code):
    return tuple(int(code[i:i + 2], 16) for i in (1, 3, 5))


def tileable(size, cells, seed, height=None):
    """Smooth value noise that repeats at its edges, from 0 to 1."""
    height = height or size
    rng = np.random.default_rng(seed)
    grid = rng.random((cells, cells))
    ys, xs = np.mgrid[0:height, 0:size]
    x, y = xs * cells / size, ys * cells / height
    x0, y0 = x.astype(int), y.astype(int)
    fx, fy = x - x0, y - y0
    fx, fy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)
    g = lambda a, b: grid[b % cells, a % cells]
    top = g(x0, y0) * (1 - fx) + g(x0 + 1, y0) * fx
    low = g(x0, y0 + 1) * (1 - fx) + g(x0 + 1, y0 + 1) * fx
    return top * (1 - fy) + low * fy


def layers(size, cells, seed, count):
    total = sum(tileable(size, cells * 2 ** i, seed + i) * 0.55 ** i for i in range(count))
    return (total - total.min()) / (total.max() - total.min())


def paint(values, palette):
    """One colour of the palette for each step of the values: flat areas, as in pixel art."""
    out = np.zeros((*values.shape, 4), np.uint8)
    steps = np.clip((values * len(palette)).astype(int), 0, len(palette) - 1)
    for i, code in enumerate(palette):
        out[steps == i] = (*rgb(code), 255)
    return out


def save(array, path, frametime=None, extra=None):
    path = TEX / path
    path.parent.mkdir(parents=True, exist_ok=True)
    Image.fromarray(array.astype(np.uint8), "RGBA").save(path)
    meta = dict(extra or {})
    if frametime:
        meta["animation"] = {"frametime": frametime, "interpolate": True}
    if meta:
        Path(str(path) + ".mcmeta").write_text(json.dumps(meta, indent=2) + "\n", newline="\n")


def plates(seed):
    """Cells of dried ash: which plate each pixel belongs to, and whether it is on a seam."""
    rng = np.random.default_rng(seed)
    points = rng.random((9, 2)) * 16
    own = np.zeros((16, 16), int)
    for y in range(16):
        for x in range(16):
            d = []
            for px, py in points:
                dx, dy = abs(x + 0.5 - px), abs(y + 0.5 - py)
                d.append(math.hypot(min(dx, 16 - dx), min(dy, 16 - dy)))
            own[y, x] = np.argmin(d)
    # One pixel wide: each looks only at the next one, to the right and down.
    seam = (own != np.roll(own, -1, axis=0)) | (own != np.roll(own, -1, axis=1))
    return own, seam


def crust():
    own, seam = plates(5)
    tone = np.random.default_rng(2).random(9)[own] * 0.30 + 0.28 + layers(16, 4, 9, 2) * 0.30
    lit = np.roll(seam, 1, axis=0) & ~seam
    dark = np.roll(seam, -1, axis=0) & ~seam
    tone = tone + lit * 0.17 - dark * 0.12
    tone[seam] = 0.05
    save(paint(np.clip(tone, 0, 0.99), ASH), "block/murk_crust.png")
    return seam


def beat(t):
    """Strength of a heartbeat at t from 0 to 1: a knock, another weaker one, and rest."""
    bump = lambda at, wide: math.exp(-((t - at) / wide) ** 2)
    return min(1, bump(0.12, 0.09) + 0.65 * bump(0.38, 0.10))


def cracks(seam):
    depth = layers(16, 4, 21, 2)
    still = np.zeros((16, 16, 4), np.uint8)
    still[seam & (depth > 0.35)] = (*rgb(EMBER[0]), 255)
    still[seam & (depth > 0.65)] = (*rgb(EMBER[1]), 255)
    save(still, "block/murk_cracks_dim.png")
    frames = []
    for i in range(8):
        level = np.clip(depth * 0.35 + 0.18 + 0.38 * beat(i / 8), 0, 0.82)
        frame = paint(level, EMBER)
        frame[~seam] = 0
        frames.append(frame)
    save(np.vstack(frames), "block/murk_cracks.png", frametime=3)


def core():
    """Flesh of ember under a net of darker veins: at each beat the light comes up through them."""
    frames = []
    ys, xs = np.mgrid[0:16, 0:16]
    round_ = 1 - np.clip(np.hypot(xs - 7.5, ys - 7.5) / 11, 0, 1)
    _, veins = plates(23)
    flesh = layers(16, 4, 33, 2)
    for i in range(8):
        level = round_ * 0.35 + flesh * 0.45 + 0.05 + 0.24 * beat(i / 8)
        level[veins] -= 0.34
        frames.append(paint(np.clip(level, 0.05, 0.99), EMBER))
    save(np.vstack(frames), "block/murk_core.png", frametime=3)


def root():
    ys, xs = np.mgrid[0:16, 0:16]
    grain = np.sin((ys + 1.6 * np.sin(xs * 0.7)) * 1.6) * 0.5 + 0.5
    save(paint(np.clip(grain * 0.32 + layers(16, 4, 14, 2) * 0.35 + 0.12, 0, 0.9), ASH), "block/murk_root.png")


def iron():
    ys, xs = np.mgrid[0:16, 0:16]
    tone = 0.42 + layers(16, 4, 50, 2) * 0.22 - ys * 0.008
    tone[0, :] = 0.88
    tone[:, 0] = 0.75
    tone[15, :] = 0.12
    tone[:, 15] = 0.2
    save(paint(np.clip(tone, 0, 0.99), IRON), "block/ward_lantern_iron.png")
    trim = 0.45 + layers(16, 4, 52, 2) * 0.35
    trim[0, :] = 0.9
    trim[15, :] = 0.1
    save(paint(np.clip(trim, 0, 0.99), VIOLET), "block/ward_lantern_trim.png")


def lantern_light():
    """Behind the glass: a flame that breathes, brightest at its foot."""
    frames = []
    ys, xs = np.mgrid[0:16, 0:16]
    for i in range(6):
        lean = 0.7 * math.sin(2 * math.pi * i / 6)
        height = (15 - ys) / 15
        centre = 7.5 + lean * height
        wide = 7.5 * (1 - height) ** 0.55 + 1.2
        level = 1.05 - np.abs(xs - centre) / wide * 0.75 - height * 0.32
        frames.append(paint(np.clip(level, 0.02, 0.99), FLAME))
    save(np.vstack(frames), "block/ward_lantern_light.png", frametime=5)


def particles():
    shapes = [
        ["....", ".##.", ".#+.", "...."],
        [".#..", "##+.", ".#..", "...."],
        ["....", "#+#.", ".##.", "...."],
        ["....", ".#..", "..#.", "...."],
    ]
    for i, rows in enumerate(shapes):
        a = np.zeros((4, 4, 4), np.uint8)
        for y, row in enumerate(rows):
            for x, c in enumerate(row):
                if c != ".":
                    v = 255 if c == "#" else 175
                    a[y, x] = (v, v, v, 255)
        save(a, f"particle/murk_ash_{i}.png")
    glint = np.zeros((5, 5, 4), np.uint8)
    glint[2, :] = glint[:, 2] = (255, 214, 150, 255)
    glint[1:4, 1:4] = (255, 238, 190, 255)
    glint[2, 2] = (255, 255, 255, 255)
    save(glint, "particle/murk_gold_0.png")
    dot = np.zeros((3, 3, 4), np.uint8)
    dot[1, :] = dot[:, 1] = (255, 240, 200, 255)
    save(dot, "particle/murk_gold_1.png")
    ys, xs = np.mgrid[0:16, 0:16]
    far = np.hypot(xs - 7.5, ys - 7.5) / 8
    for i in range(4):
        puff = 1.05 - far + (layers(16, 4, 60, 2) - 0.5) * (0.5 + 0.35 * i) - 0.13 * i
        a = np.zeros((16, 16, 4), np.uint8)
        for edge, v, alpha in ((0.12, 170, 90), (0.32, 215, 150), (0.55, 255, 205)):
            a[puff > edge] = (v, v, v, alpha)
        save(a, f"particle/murk_wisp_{i}.png")
    for name, count in (("murk_ash", 4), ("murk_gold", 2), ("murk_wisp", 4)):
        path = ASSETS / f"particles/{name}.json"
        path.parent.mkdir(parents=True, exist_ok=True)
        write(path, {"textures": [f"doomforge:{name}_{i}" for i in range(count)]})


def breath():
    frame = np.zeros((9, 91, 4), np.uint8)
    frame[1:8, 8:90] = (*rgb(ASH[0]), 255)
    frame[2:7, 9:88] = (*rgb(ASH[1]), 200)
    frame[1, 8:90] = frame[7, 8:90] = (*rgb(ASH[3]), 255)
    frame[1:8, 89] = (*rgb(ASH[3]), 255)
    frame[2:7, 88] = (*rgb(ASH[0]), 255)
    # A flake of ash in place of a letter.
    flake = ["....#....",
             ".#..#..#.",
             "..#.#.#..",
             "...###...",
             "####.####",
             "...###...",
             "..#.#.#..",
             ".#..#..#.",
             "....#...."]
    frame[:, 0:9] = 0
    for y, row in enumerate(flake):
        for x, c in enumerate(row):
            if c == "#":
                frame[y, x] = (*rgb(ASH[6 if (x + y) % 3 else 5]), 255)
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    if 0 <= x + dx < 9 and 0 <= y + dy < 9 and flake[y + dy][x + dx] == ".":
                        frame[y + dy, x + dx] = (*rgb(ASH[0]), 255)
    save(frame, "gui/sprites/murk/breath_frame.png")
    ash = np.random.default_rng(8).random((5, 79)) * 0.28 + np.array([0.86, 0.72, 0.6, 0.48, 0.34])[:, None] * 0.85
    save(paint(np.clip(ash, 0, 0.99), ASH), "gui/sprites/murk/breath_ash.png")
    ember = np.zeros((7, 5, 4), np.uint8)
    for x, (code, alpha, inset) in enumerate((("#8c2814", 70, 1), ("#d4501c", 150, 1), ("#ff8a2e", 230, 1),
                                              ("#ffc35c", 255, 0), ("#fff1b8", 255, 1))):
        ember[inset:7 - inset, x] = (*rgb(code), alpha)
    save(ember, "gui/sprites/murk/breath_ember.png")


def mist():
    value = layers(128, 4, 70, 5)
    grey = (np.clip((value - 0.15) / 0.7, 0, 1) * 255).astype(np.uint8)
    out = np.dstack([grey, grey, grey, np.full_like(grey, 255)])
    save(out, "effect/murk_mist.png", extra={"texture": {"blur": True}})


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n", newline="\n")


FACES = ("down", "up", "north", "south", "west", "east")


def box(a, b, texture, glow=None, rotation=None, skip=(), uv=None, tint=None):
    element = {"from": list(a), "to": list(b)}
    if rotation:
        element["rotation"] = rotation
    if glow is not None:
        element["shade"] = False
        element["neoforge_data"] = {"block_light": glow, "sky_light": glow, "ambient_occlusion": False}
    element["faces"] = {f: ({"texture": texture} | ({"uv": uv} if uv else {})) for f in FACES if f not in skip}
    return element


def turned(a, b, texture, axis, angle, origin):
    return box(a, b, texture, rotation={"origin": list(origin), "axis": axis, "angle": angle})


def heart_models():
    roots = [
        box((0, 0, 6), (16, 3, 10), "#root"),
        box((6, 0, 0), (10, 3, 16), "#root"),
        turned((3, 0, 6.5), (13, 2, 9.5), "#root", "y", 45, (8, 0, 8)),
        turned((6.5, 0, 3), (9.5, 2, 13), "#root", "y", 45, (8, 0, 8)),
        turned((0.5, 0, 6.8), (3, 8, 9.2), "#root", "z", -22.5, (2, 0, 8)),
        turned((13, 0, 6.8), (15.5, 8, 9.2), "#root", "z", 22.5, (14, 0, 8)),
        turned((6.8, 0, 0.5), (9.2, 8, 3), "#root", "x", 22.5, (8, 0, 2)),
        turned((6.8, 0, 13), (9.2, 8, 15.5), "#root", "x", -22.5, (8, 0, 14)),
    ]
    lumps = [((2.5, 1.5, 2.5), (13.5, 11.5, 13.5)), ((3.5, 11.5, 3.5), (12.5, 13.5, 12.5)),
             ((5, 13.5, 6), (10, 15, 11))]
    textures = {"particle": "doomforge:block/murk_crust", "crust": "doomforge:block/murk_crust",
                "root": "doomforge:block/murk_root"}
    for look, glow in (("sealed", 4), ("awake", 15)):
        cracks_ = "doomforge:block/murk_cracks" + ("_dim" if look == "sealed" else "")
        elements = roots + [box(a, b, "#crust") for a, b in lumps]
        grow = lambda p, s: tuple(v + s * 0.02 for v in p)
        elements += [box(grow(a, -1), grow(b, 1), "#cracks", glow=glow) for a, b in lumps]
        write(ASSETS / f"models/block/murk_heart_{look}.json", {
            "parent": "minecraft:block/block", "render_type": "minecraft:cutout",
            "textures": textures | {"cracks": cracks_}, "elements": elements})
    petals = [
        turned((3.5, 1.5, 1.5), (12.5, 12, 3), "#crust", "x", 22.5, (8, 2, 2.5)),
        turned((3.5, 1.5, 13), (12.5, 11, 14.5), "#crust", "x", -22.5, (8, 2, 13.5)),
        turned((1.5, 1.5, 3.5), (3, 10, 12.5), "#crust", "z", -22.5, (2.5, 2, 8)),
        turned((13, 1.5, 3.5), (14.5, 9, 12.5), "#crust", "z", 22.5, (13.5, 2, 8)),
    ]
    write(ASSETS / "models/block/murk_heart_open.json", {
        "parent": "minecraft:block/block", "render_type": "minecraft:cutout",
        "textures": textures | {"core": "doomforge:block/murk_core"},
        "elements": roots + [box((3, 1, 3), (13, 3.5, 13), "#crust")] + petals
        + [box((4, 4, 4), (12, 12, 12), "#core", glow=15),
           box((5.5, 12, 5.5), (10.5, 13.5, 10.5), "#core", glow=15),
           box((5.5, 3.2, 5.5), (10.5, 4, 10.5), "#core", glow=15)]})
    write(ASSETS / "blockstates/murk_heart.json", {"variants": {
        f"look={look}": {"model": f"doomforge:block/murk_heart_{look}"} for look in ("sealed", "awake", "open")}})
    write(ASSETS / "models/item/murk_heart.json", {"parent": "doomforge:block/murk_heart_awake"})


def lantern_models():
    def elements(up):
        lift = lambda p: (p[0], p[1] + up, p[2])
        parts = [((3, 0, 3), (13, 2, 13), "#iron"), ((4, 2, 4), (12, 3, 12), "#trim"),
                 ((3, 10, 3), (13, 12, 13), "#iron"), ((5, 12, 5), (11, 13.5, 11), "#trim")]
        parts += [((x, 2, z), (x + 1.5, 10, z + 1.5), "#iron") for x in (3.5, 11) for z in (3.5, 11)]
        made = [box(lift(a), lift(b), t) for a, b, t in parts]
        made.append(box(lift((5, 3, 5)), lift((11, 10, 11)), "#light", glow=15, skip=("down", "up"), uv=[2, 0, 14, 16]))
        # The thin bars in the middle of each side.
        made += [box(lift(a), lift(b), "#iron") for a, b in (
            ((7.5, 2, 3.6), (8.5, 10, 4.4)), ((7.5, 2, 11.6), (8.5, 10, 12.4)),
            ((3.6, 2, 7.5), (4.4, 10, 8.5)), ((11.6, 2, 7.5), (12.4, 10, 8.5)))]
        return made

    handle = [box((6, 13.5, 7.6), (6.8, 15.5, 8.4), "#iron"), box((9.2, 13.5, 7.6), (10, 15.5, 8.4), "#iron"),
              box((6, 15.2, 7.6), (10, 16, 8.4), "#iron")]
    chain = [box((7.4, 15.4, 7.4), (8.6, 16, 8.6), "#iron")]
    textures = {"particle": "doomforge:block/ward_lantern_iron", "iron": "doomforge:block/ward_lantern_iron",
                "trim": "doomforge:block/ward_lantern_trim", "light": "doomforge:block/ward_lantern_light"}
    for name, parts in (("ward_lantern", elements(0) + handle), ("ward_lantern_hanging", elements(2) + chain)):
        write(ASSETS / f"models/block/{name}.json", {
            "parent": "minecraft:block/block", "render_type": "minecraft:cutout", "textures": textures, "elements": parts})
    write(ASSETS / "blockstates/ward_lantern.json", {"variants": {
        "hanging=false": {"model": "doomforge:block/ward_lantern"},
        "hanging=true": {"model": "doomforge:block/ward_lantern_hanging"}}})
    write(ASSETS / "models/item/ward_lantern.json", {"parent": "doomforge:block/ward_lantern"})


if __name__ == "__main__":
    cracks(crust())
    core()
    root()
    iron()
    lantern_light()
    particles()
    breath()
    mist()
    heart_models()
    lantern_models()
