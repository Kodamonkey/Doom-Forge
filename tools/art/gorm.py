"""Draws the Anvilbreaker and writes the boxes of his body as a Java class.

Needs Python 3, numpy and Pillow; run `python tools/art/gorm.py` from the project folder. The body is the table BODY:
his textures and dev.doomforge.rival.client.GormShape both come from it, so they cannot disagree. The iron and the
packing are those of deep.py.
"""
from pathlib import Path
import sys

import numpy as np
from PIL import Image

import deep
from deep import COAL, FIRE, IRON, Face, SHADE, chain, drawn, iron, noise, plate, ramp, rgb

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / "src/main/resources/assets/doomforge/textures/entity/gorm"
SHAPE = ROOT / "src/main/java/dev/doomforge/rival/client/GormShape.java"
WIDE, HIGH = 512, 256
# Cooled slag: greyer and greener than iron, and it never shines.
SLAG = ["0b0a0c", "151316", "1f1c20", "2b272b", "3a3538", "4b4546", "605857", "7a706c"]


def shards(rng, w, h, cell):
    """A crust broken into plates: which plate each pixel is of, and how far it is from the border."""
    n = max(2, int(w * h / cell ** 2) + 2)
    px, py = rng.random(n) * (w + 4) - 2, rng.random(n) * (h + 4) - 2
    ys, xs = np.mgrid[0:h, 0:w]
    away = np.hypot(xs[..., None] - px, ys[..., None] - py)
    near = np.sort(away, axis=-1)
    return away.argmin(-1), near[..., 1] - near[..., 0], xs - px[away.argmin(-1)], ys - py[away.argmin(-1)]


def crust(rng, w, h, side, heat=0.0, tone=0.42, cell=6.5):
    """Slag that cooled in plates. The fire is under it: one seam in three shows it, and more once he is half broken."""
    f = Face(w, h)
    which, border, dx, dy = shards(rng, w, h, cell)
    tones = rng.random(which.max() + 1)
    # Each plate has its own light side, as whatever has been broken by hand.
    t = tone + SHADE[side] * 1.2 + (tones[which] - 0.5) * 0.3 - (dx + dy) / cell * 0.13 + (rng.random((h, w)) - 0.5) * 0.1
    f.colour[..., :3] = ramp(SLAG, np.clip(t, 0, 0.99))
    seam = border < 1.0
    f.paint(seam, rgb(SLAG[0]))
    lit = noise(rng, w, h, 7) + heat
    for phase, limit in enumerate((0.72, 0.52, 0.34)):
        on = seam & (lit > limit)
        hot = ramp(FIRE[2:6], np.clip((lit - limit) * 1.7 + 0.18 + (rng.random((h, w)) - 0.5) * 0.2, 0, 0.99))
        f.glow[phase] = np.where(on[..., None], hot, 0)
        if phase == 0:
            f.paint(on, hot * 0.8)
    if side in ("front", "back", "left", "right") and h > 9:
        # What ran down before it stopped.
        for _ in range(max(1, w // 9)):
            x, long = rng.integers(0, w), rng.integers(3, max(4, h // 2))
            f.colour[:long, x, :3] = rgb(SLAG[6])
            f.colour[long - 1, x, :3] = rgb(SLAG[7])
            if x + 1 < w:
                f.colour[:long, x + 1, :3] = rgb(SLAG[1])
            f.glow[:, :long, x] = 0
    return f


def slag(heat=0.0, tone=0.42, cell=6.5):
    return lambda rng, w, h, side: crust(rng, w, h, side, heat, tone, cell)


def ember(rng, w, h, side):
    """The arm that never cooled: fire with islands of crust."""
    f = Face(w, h)
    which, border, _, _ = shards(rng, w, h, 4.5)
    ys = np.mgrid[0:h, 0:w][0] / max(1, h - 1)
    solid = border > 1.3 + 1.0 * (ys if side not in ("top", "bottom") else 0.4)
    hot = ramp(FIRE[2:6], np.clip(0.85 - border / 3 + (noise(rng, w, h, 4) - 0.5) * 0.5, 0, 0.99))
    f.paint(np.ones((h, w), bool), hot * 0.85)
    for phase, k in enumerate((0.7, 0.9, 1)):
        f.glow[phase] = np.where(solid[..., None], 0, hot * k)
    tones = rng.random(which.max() + 1)
    f.paint(solid, ramp(SLAG, np.clip(0.36 + (tones[which] - 0.5) * 0.3, 0, 0.99)))
    return f


HEART = """
122333333221
123444444321
234455554432
234556655432
345566665543
345666666543
345666666543
345566665543
234556655432
123445544321
112233332211
"""


def heart(rng, w, h, side):
    """The core. Behind the plates one sees only its light."""
    f = drawn(HEART) if side == "front" else plate(rng, w, h, side, 0.1, False)
    f.glow[0] *= 0.8
    return f


GATE = """
dKwsssss
Kwssssss
wsSSDDDs
sSDDDDDS
sSDkkkkk
SDDk3444
SDDkkkkk
SDDDDDDS
SDDk3445
SDDkkkkk
SdDDDDDS
KSdDDDDs
dKSddDDS
KdKSSSSD
"""


def gate(mirrored):
    """A plate of his chest, with slits through which the core is seen."""
    def make(rng, w, h, side):
        if side == "front":
            f = drawn(GATE)
            if mirrored:
                f.colour, f.glow = f.colour[:, ::-1], f.glow[:, :, ::-1]
            return f
        if side == "back":
            f = plate(rng, w, h, side, 0.2, False)
            f.shine(noise(rng, w, h, 3) > 0.45, rgb(FIRE[3]), strength=0.6)
            return f
        return plate(rng, w, h, side, 0.45, False)
    return make


# What is left of a face: a crooked slit, and one drop that fell from it.
FACE = """
cCaAAcCaAc
CaAAaCCaAa
aAkkkaCkkk
ak3454kk34
ak56665554
aakk454kkk
CaAkk4kaAa
cCaAk3AaAC
cckCaaCkcc
"""


def face(rng, w, h, side):
    return drawn(FACE) if side == "front" else crust(rng, w, h, side, 0.0, 0.36, 4)


def cauldron(rng, w, h, side):
    """The crucible the metal stopped in, grown into his back."""
    f = plate(rng, w, h, side, 0.36, False)
    ys, xs = np.mgrid[0:h, 0:w]
    if side == "top":
        inside = (xs > 1) & (xs < w - 2) & (ys > 1) & (ys < h - 2)
        c = noise(rng, w, h, 3)
        f.shine(inside, ramp(FIRE[2:], np.clip(0.25 + c * 0.75, 0, 0.99)))
        f.shine(inside & (shards(rng, w, h, 5)[1] > 2.1), rgb(COAL[2]), strength=0)
        f.paint(~inside, rgb(IRON[5]))
    elif side != "bottom":
        for band in (h // 3, h - 3):
            f.paint(ys == band, rgb(IRON[5]))
            f.paint(ys == band + 1, rgb(IRON[0]))
        # It has run over more than once.
        for _ in range(max(2, w // 4)):
            x, long = rng.integers(1, w - 1), rng.integers(min(3, h - 1), h)
            col = ramp(FIRE[1:5], np.clip(1 - np.arange(long) / long + rng.random() * 0.2 - 0.1, 0, 0.99))
            f.colour[:long, x, :3] = col
            f.glow[:, :long, x] = col * 0.8
            f.colour[:long, x - 1, :3] = rgb(SLAG[2])
    return f


def anvil(rng, w, h, side):
    """His left hand. It broke across the middle, and there it still burns."""
    f = plate(rng, w, h, side, 0.5, False)
    ys, xs = np.mgrid[0:h, 0:w]
    if side == "back":
        c = noise(rng, w, h, 3)
        f.shine(np.ones((h, w), bool), ramp(FIRE[1:6], np.clip(0.2 + c * 0.8, 0, 0.99)))
        f.shine((xs + ys * 2) % 5 == 0, rgb(SLAG[1]), strength=0)
    elif side == "bottom":
        # The face of the anvil, worn bright by a whole life.
        f.colour[..., :3] = ramp(IRON[4:], np.clip(0.6 + (noise(rng, w, h, 5) - 0.5) * 0.6, 0, 0.99))
    elif side in ("left", "right"):
        along = xs if side == "left" else w - 1 - xs
        jag = along > w - 3 - (np.arange(h) * 7 % 4)[:, None]
        f.shine(jag, ramp(FIRE[2:6], np.clip(rng.random((h, w)) * 0.7 + 0.2, 0, 0.99)))
        f.paint(ys == h - 2, rgb(IRON[6]))
    return f


def knuckles(rng, w, h, side):
    f = crust(rng, w, h, side, 0.1, 0.45, 5)
    if side == "front":
        ys, xs = np.mgrid[0:h, 0:w]
        f.paint(xs % 4 == 3, rgb(SLAG[0]))
        f.shine((xs % 4 == 3) & (ys > h // 2), rgb(FIRE[3]))
    return f


# name, parent, pivot in pixels from the parent's, boxes: (corner, size, material). y goes down and -z is ahead.
BODY = [
    ("hips", None, (0, 8, 0), [((-9, -4, -7), (18, 8, 13), slag(0.0, 0.36)), ((-10, -3, -8), (20, 3, 15), iron(0.42))]),
    ("belly", "hips", (0, -3, 0), [((-10, -7, -7), (20, 9, 14), slag(0.22, 0.32, 5))]),
    ("chest", "belly", (0, -5, 0), [
        ((-15, -16, -9), (30, 17, 18), slag(0.02, 0.44, 7.5)),
        ((-6, -11, -9.6), (12, 11, 1), heart),
        ((-12, -19, -8), (24, 5, 11), slag(-0.1, 0.5)),
        ((-13, 0, -7), (26, 4, 13), slag(0.1, 0.36)),
    ]),
    ("gate_right", "chest", (-8, -13, -9.8), [((0, 0, -2.4), (8, 14, 3), gate(False))]),
    ("gate_left", "chest", (8, -13, -9.8), [((-8, 0, -2.4), (8, 14, 3), gate(True))]),
    ("cauldron", "chest", (2, -13, 7), [
        ((-9, -11, -7), (18, 17, 15), cauldron),
        ((-10, -13, -8), (20, 3, 17), cauldron),
        ((-11, -8, -1), (22, 4, 4), iron(0.55, False)),
    ]),
    ("chains", "chest", (0, -15, 8), [((-13, 0, 1), (3, 19, 0), chain), ((12, 0, 2), (3, 14, 0), chain)]),
    ("head", "chest", (0, -17, -8), [
        ((-5, -4, -8), (10, 9, 9), face),
        ((-6, -6, -9), (12, 4, 9), iron(0.38, False)),
        ((-5.5, 4, -8.7), (11, 4, 8), iron(0.46, False)),
    ]),
    ("arm_right", "chest", (-17, -11, 0), [
        ((-8, -3, -5.5), (10, 15, 11), slag(0.1, 0.4)),
        ((-13, -9, -8), (16, 12, 16), slag(0.0, 0.5, 7.5)),
        ((-11, -16, -4), (6, 8, 6), slag(0.0, 0.46, 4)),
        ((-5, -13, 1), (5, 5, 5), slag(0.0, 0.42, 4)),
        ((-15, -6, -4), (4, 7, 8), slag(0.0, 0.46, 4)),
    ]),
    ("fore_right", "arm_right", (-3, 11, 0), [
        ((-6, 0, -6), (12, 13, 12), slag(0.14, 0.42)),
        ((-7, 3, -7), (14, 4, 14), iron(0.44)),
        ((-6.5, 12, -6.5), (13, 8, 13), knuckles),
    ]),
    ("arm_left", "chest", (17, -11, 0), [
        ((-2, -3, -5), (10, 15, 10), ember),
        ((-2, -6, -7), (12, 8, 14), iron(0.44)),
        ((8, -8, -5), (3, 7, 10), iron(0.56, False)),
    ]),
    ("fore_left", "arm_left", (3, 11, 0), [
        ((-5, 0, -5), (10, 9, 10), ember),
        ((-6, 6, -7), (12, 4, 14), iron(0.4, False)),
        ((-4, 9, -5), (8, 5, 10), iron(0.3, False)),
        ((-6.5, 13, -11), (13, 9, 20), anvil),
        ((-4, 14, -19), (8, 6, 8), iron(0.54, False)),
        ((-2, 14.5, -24), (4, 4, 5), iron(0.62, False)),
    ]),
    ("leg_right", "hips", (-6.5, 0, 0), [((-5.5, -1, -6), (11, 10, 12), slag(0.06, 0.38))]),
    ("shin_right", "leg_right", (0, 8, 0), [
        ((-6, 0, -6), (12, 8, 12), slag(0.0, 0.42)),
        ((-6.5, 4, -9), (13, 4, 15), iron(0.44, False)),
    ]),
    ("leg_left", "hips", (6.5, 0, 0), [((-5.5, -1, -6), (11, 10, 12), slag(0.06, 0.38))]),
    ("shin_left", "leg_left", (0, 8, 0), [
        ((-6, 0, -6), (12, 8, 12), slag(0.0, 0.42)),
        ((-6.5, 4, -9), (13, 4, 15), slag(-0.1, 0.5)),
    ]),
]

# Drawn this much smaller on every side, with the same texture: the forearm would share its faces with the upper arm,
# and both would flicker at the elbow. By part and number of box.
INSET = {("fore_left", 0): 0.2}


def body():
    boxes = [(part, *box) for part in BODY for box in part[3]]
    deep.SHEET = WIDE
    at = deep.pack([b[2] for b in boxes])
    low = max(at[i][1] + b[2][1] + b[2][2] for i, b in enumerate(boxes))
    if low > HIGH:
        sys.exit(f"the body does not fit: {low}")
    sheet = np.zeros((HIGH, WIDE, 4))
    glow = np.zeros((3, HIGH, WIDE, 3))
    for i, (part, corner, (w, h, d), material) in enumerate(boxes):
        u, v = at[i]
        sides = {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h),
                 "front": (u + d, v + d, w, h), "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}
        for n, (side, (x, y, fw, fh)) in enumerate(sides.items()):
            if fw == 0 or fh == 0:
                continue
            f = material(np.random.default_rng(7000 + 1000 * i + n), fw, fh, side)
            assert f.colour.shape[:2] == (fh, fw), (part[0], side, f.colour.shape, (fh, fw))
            sheet[y:y + fh, x:x + fw] = f.colour
            glow[:, y:y + fh, x:x + fw] = f.glow
    OUT.mkdir(parents=True, exist_ok=True)
    Image.fromarray(sheet.clip(0, 255).astype(np.uint8), "RGBA").save(OUT / "gorm.png")
    for p, name in enumerate(("glow", "glow_loose", "glow_open")):
        g = np.concatenate([glow[p], np.full((HIGH, WIDE, 1), 255.0)], -1)
        g[glow[p].sum(-1) == 0] = 0
        Image.fromarray(g.clip(0, 255).astype(np.uint8), "RGBA").save(OUT / f"{name}.png")
    write_shape(at)
    return at


def write_shape(at):
    def n(v):
        return f"{v:g}F"

    parents = {p[1] for p in BODY}
    lines, i = [], 0
    for name, parent, pivot, boxes in BODY:
        var = f"PartDefinition {name} = " if name in parents else ""
        lines.append(f'        {var}{parent or "root"}.addOrReplaceChild("{name}", CubeListBuilder.create()')
        for k, (corner, size, _) in enumerate(boxes):
            u, v = at[i]
            i += 1
            inset = f", new CubeDeformation({n(-INSET[name, k])})" if (name, k) in INSET else ""
            lines.append(f"                .texOffs({u}, {v}).addBox({', '.join(n(c) for c in corner)}, {', '.join(n(s) for s in size)}{inset})")
        lines[-1] += f", PartPose.offset({', '.join(n(p) for p in pivot)}));"
    text = "\n".join(lines)
    for name in parents - {None}:
        text = text.replace(f"PartDefinition {name} =", f"PartDefinition {camel(name)} =").replace(f" {name}.addOr", f" {camel(name)}.addOr")
    SHAPE.parent.mkdir(parents=True, exist_ok=True)
    SHAPE.write_text("""package dev.doomforge.rival.client;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** The boxes of the Anvilbreaker. Written by {@code tools/art/gorm.py}: change them there. */
final class GormShape {
    private GormShape() {
    }

    static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
""" + text + f"""
        return LayerDefinition.create(mesh, {WIDE}, {HIGH});
    }}
}}
""", encoding="utf-8", newline="\n")


def camel(name):
    head, *rest = name.split("_")
    return head + "".join(r.title() for r in rest)


if __name__ == "__main__":
    placed = body()
    if len(sys.argv) > 1:
        # For looking at him without the game: the same table as plain text.
        i, rows = 0, []
        for name, parent, pivot, boxes in BODY:
            rows.append(f"part {name} {parent or '-'} {' '.join(map(str, pivot))}")
            for corner, size, _ in boxes:
                rows.append("box " + " ".join(map(str, (*corner, *size, *placed[i]))))
                i += 1
        Path(sys.argv[1]).write_text("\n".join(rows))
