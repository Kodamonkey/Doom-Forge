"""Writes the body clips in src/main/resources/assets/doomforge/player_animations.

    python tools/player_clips.py [name ...]

The poses below say where the feet are on the ground, down to the lowest edge of the sole; the legs are
worked out from there, so that no foot floats, sinks or slides when the hips move. The head needs no track of
its own, unless the body goes right over: the model keeps it looking where the player does. "blend" is how many
ticks it takes to leave the clip before, 1 if it is not there. "eyes" is the first-person view: x right, y up, z towards
the player, turning the hand with its weapon, and "item" the weapon in the hand, which is the wrist; or with "right", as
eye_hands.py explains, where the fist is and where the blade points, which is how a blow is drawn.

Model space, in pixels and degrees: x to the player's left, y down, z backwards; hips at y 12, ground at
24, thigh and shin 6 each. rotX negative swings a limb forward and folds an elbow; rotX positive folds a
knee and leans the torso forward; rotY positive turns to the right; rotZ positive swings a limb to the
right.
"""
import json
import math
import sys
from pathlib import Path

OUT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/doomforge/player_animations"
HIP, GROUND, HALF, SIDE = 12.0, 24.0, 6.0, 1.9
REACH, SUNK = 11.9, 0.5


def matrix(x, y, z):
    x, y, z = (math.radians(a) for a in (x, y, z))
    sx, cx, sy, cy, sz, cz = math.sin(x), math.cos(x), math.sin(y), math.cos(y), math.sin(z), math.cos(z)
    return ((cy * cz, sx * sy * cz - cx * sz, cx * sy * cz + sx * sz),
            (cy * sz, sx * sy * sz + cx * cz, cx * sy * sz - sx * cz),
            (-sy, sx * cy, cx * cy))


def apply(m, v):
    return [sum(a * b for a, b in zip(row, v)) for row in m]


def undo(m, v):
    return [sum(m[i][j] * v[i] for i in range(3)) for j in range(3)]


EASES = {
    "linear": lambda t: t,
    "ease_in": lambda t: t * t,
    "ease_out": lambda t: 1 - (1 - t) ** 2,
    "ease_in_out": lambda t: 2 * t * t if t < 0.5 else 1 - (2 - 2 * t) ** 2 / 2,
}


def sample(keys, tick):
    """keys: (tick, values[, ease]); holds still before the first and after the last."""
    before = keys[0]
    if tick <= before[0]:
        return list(before[1])
    for key in keys[1:]:
        if tick < key[0]:
            t = EASES[key[2] if len(key) > 2 else "linear"]((tick - before[0]) / (key[0] - before[0]))
            return [a + (b - a) * t for a, b in zip(before[1], key[1])]
        before = key
    return list(before[1])


def leg(root, foot, side):
    """Thigh and shin that put the foot at (x, height, z) with the hips turned and moved by root."""
    lift = 0
    for _ in range(5):
        thigh, shin = reach(root, (foot[0], foot[1] + lift, foot[2]), side)
        # A tilted foot stands on its edge, give or take what cannot be seen.
        corners = [apply(matrix(*root[:3]), apply(matrix(*thigh), apply(matrix(*shin), (x, 0, z))))
                   for x in (-2, 2) for z in (-2, 2)]
        lift = max(0, max(c[1] for c in corners) - SUNK)
    return thigh, shin


def reach(root, foot, side):
    rot, off = root[:3], root[3:]
    m = matrix(*rot)
    hip = apply(m, (SIDE * side, 0, 0))
    hip = [hip[0] + off[0], hip[1] + off[1] + HIP, hip[2] + off[2]]
    x, y, z = undo(m, (foot[0] - hip[0], GROUND - foot[1] - hip[1], foot[2] - hip[2]))
    drop = math.hypot(x, y)
    length = min(math.hypot(drop, z), REACH)
    knee = 2 * math.degrees(math.acos(length / (2 * HALF)))
    return ([-math.degrees(math.atan2(-z, drop)) - knee / 2, 0, -math.degrees(math.atan2(x, y))], [knee, 0, 0])


def times(a, b):
    return [[sum(a[i][k] * b[k][j] for k in range(3)) for j in range(3)] for i in range(3)]


def lowest(clip, tick):
    """How low any corner of the body gets, legs written by hand, with the hips where root says."""
    at = lambda part: matrix(*sample(clip[part], tick)[:3])
    root, low = at("root"), []
    body = times(root, at("body"))

    def box(joint, turn, x, y, z):
        low.extend(joint[1] + apply(turn, (i, j, k))[1] for i in x for j in y for k in (-z, z))

    def limb(joint, turn, lower, down, x):
        box(joint, turn, x, (-2 if down == 4 else 0, down), 2)
        elbow = [a + b for a, b in zip(joint, apply(turn, (sum(x) / 2, down, 0)))]
        box(elbow, times(turn, at(lower)), (-1.9, 1.9), (0, HALF), 1.9)

    box((0, HIP, 0), body, (-4, 4), (-12, 0), 2)
    neck = [a + b for a, b in zip((0, HIP, 0), apply(body, (0, -12, 0)))]
    box(neck, at("head"), (-4, 4), (-8, 0), 4)
    for side, sign in (("right", -1), ("left", 1)):
        shoulder = [a + b for a, b in zip((0, HIP, 0), apply(body, (5 * sign, -10, 0)))]
        limb(shoulder, times(body, at(side + "_arm")), side + "_forearm", 4, (-1 + 2 * min(0, sign), 1 + 2 * max(0, sign)))
        hip = [a + b for a, b in zip((0, HIP, 0), apply(root, (SIDE * sign, 0, 0)))]
        limb(hip, times(root, at(side + "_leg")), side + "_shin", HALF, (-2, 2))
    return max(low)


def grounded(clip):
    """For a body that rolls: the hips as high as they must be for its lowest corner to touch the ground."""
    ticks = sorted({i / 4 for i in range(4 * clip["length"] + 1)} | {key[0] for key in clip["root"]})
    clip["root"] = [(t, sample(clip["root"], t) + [0, GROUND - lowest(clip, t), 0]) for t in ticks]
    return clip


def tidy(values):
    return [int(v) if v == int(v) else v for v in (round(v, 1) for v in values)]


def track(keys):
    out = []
    for key in keys:
        frame = {"tick": int(key[0]) if key[0] == int(key[0]) else round(key[0], 2), "rot": tidy(key[1][:3])}
        if any(tidy(key[1][3:])):
            frame["offset"] = tidy(key[1][3:])
        if len(key) > 2 and key[2] != "linear":
            frame["ease"] = key[2]
        out.append(frame)
    return out


def write(name, clip):
    length = clip["length"]
    parts = {p: track(clip[p]) for p in ("root", "head", "body", "right_arm", "right_forearm", "left_arm",
                                         "left_forearm", "right_item", "left_item") if p in clip}
    if "right_foot" in clip:
        steps = [i / 2 for i in range(2 * length + 1)]
        for side, sign in (("right", -1), ("left", 1)):
            thigh, shin = [], []
            for t in steps:
                a, b = leg(sample(clip["root"], t), sample(clip[side + "_foot"], t), sign)
                thigh.append((t, a))
                shin.append((t, b))
            parts[side + "_leg"], parts[side + "_shin"] = track(thigh), track(shin)
    else:
        parts.update({p: track(clip[p]) for p in ("right_leg", "right_shin", "left_leg", "left_shin") if p in clip})

    for part, keys in clip.get("by_hand", {}).items():
        ticks = {k["tick"] for k in track(keys)}
        parts[part] = sorted([k for k in parts[part] if k["tick"] not in ticks] + track(keys), key=lambda k: k["tick"])

    path = OUT / (name + ".json")
    head = {"length": length}
    if "contact" in clip:
        head["contact"] = clip["contact"]
    head["layer"] = clip["layer"]
    if "blend" in clip:
        head["blend"] = clip["blend"]
    if "loop_from" in clip:
        head["loop"], head["loop_from"] = True, clip["loop_from"]
    eyes = clip.get("eyes", {})
    if "right" in eyes:
        from eye_hands import eye_tracks
        steps = [i / 4 for i in range(4 * length + 1)]
        eyes = dict(zip(("right_arm", "item"), eye_tracks(eyes["right"], steps)))
    lines = ["{"] + ["  %s: %s," % (json.dumps(k), json.dumps(v)) for k, v in head.items()]
    for title, tracks in (("parts", parts), ("first_person", {p: track(k) for p, k in eyes.items()})):
        if not tracks:
            continue
        lines[-1] = lines[-1].rstrip(",") + ","
        lines.append('  "%s": {' % title)
        for i, (part, frames) in enumerate(tracks.items()):
            lines.append('    "%s": {"keyframes": [' % part)
            lines += ["      " + json.dumps(f) + ("," if f is not frames[-1] else "") for f in frames]
            lines.append("    ]}" + ("," if i < len(tracks) - 1 else ""))
        lines.append("  }")
    path.write_text("\n".join(lines) + "\n}\n", "utf-8", newline="\n")


OUTWARD, INWARD, IN_OUT = "ease_out", "ease_in", "ease_in_out"

# First person, as FirstPersonCombat draws it with no clip, in blocks from the point that the arm and the weapon turn about: the
# arm of ItemInHandRenderer.renderPlayerArm, a weapon held as minecraft:item/handheld, and the grip of that weapon. The fist is
# the place on the arm where the grip belongs; without a clip the weapon is held halfway up the forearm.
PIXEL = 1 / 16
GRIP = (0.07, -0.14, -0.055)
FIST = (0.16, -0.01, -0.315)


def gripped(turns, length):
    """
    The "item" track of a weapon that turns so far that its grip would leave the hand. The turns get the offset that keeps
    the grip on the arm: in the fist by the second key, and back where it is held with no clip by the last one.
    """
    in_fist = [(turns[0][0], [0]), (turns[1][0], [1], OUTWARD), (turns[-2][0], [1]), (turns[-1][0], [0], IN_OUT)]
    out = []
    for t in (i / 4 for i in range(4 * length + 1)):
        turn, share = sample(turns, t), sample(in_fist, t)[0]
        grip = apply(matrix(*turn), GRIP)
        out.append((t, turn + [(g + (f - g) * share - r) / PIXEL for g, f, r in zip(GRIP, FIST, grip)]))
    return out

# Feet: x, height over the ground, z.
CLIPS = {}

# From high on the right to low on the left. The right foot steps in with the hips; the blade comes last.
CLIPS["sword_slash_1"] = {
    "length": 8, "contact": 3, "layer": "upper",
    "root": [(0, [0, 8, 0, 0, 0.5, 0]), (1.5, [0, 28, 0, 0, 1.4, 1.2], OUTWARD), (3, [3, -14, 0, 0, 1.6, -2.2], INWARD),
             (4.5, [5, -26, 0, 0.3, 2.4, -2.8], OUTWARD), (8, [2, -18, 0, 0, 1.3, -1.2], IN_OUT)],
    "body": [(0, [0, 8, 0]), (1.5, [-7, 26, 5], OUTWARD), (3, [10, -4, -4], INWARD), (4.5, [17, -28, -8], OUTWARD),
             (8, [9, -20, -4], IN_OUT)],
    "right_arm": [(0, [-70, 20, 15]), (1.5, [-126, 50, 34], OUTWARD), (3, [-56, 8, 34], INWARD),
                  (4.2, [-24, -44, 14], OUTWARD), (5.5, [-16, -58, 8], OUTWARD), (8, [-26, -52, 6], IN_OUT)],
    "right_forearm": [(0, [-60, 0, 0]), (1.8, [-98, 0, 0], OUTWARD), (3, [-20, 0, -34], INWARD),
                      (4, [-4, 0, -24], OUTWARD), (5.5, [-14, 0, -10], IN_OUT), (8, [-34, 0, 0], IN_OUT)],
    "left_arm": [(0, [-20, 0, -12]), (1.5, [-66, -18, -14], OUTWARD), (3, [-8, 0, -34], INWARD),
                 (4.5, [38, 0, -40], OUTWARD), (8, [20, 0, -24], IN_OUT)],
    "left_forearm": [(0, [-30, 0, 0]), (1.5, [-62, 0, 0], OUTWARD), (4.5, [-48, 0, 0], IN_OUT), (8, [-40, 0, 0], IN_OUT)],
    "right_foot": [(0, [-2.2, 0, 0.5]), (1, [-2.4, 0, 1]), (2.1, [-2.6, 1.8, -2]), (3, [-2.8, 0, -5.5], INWARD),
                   (5.5, [-2.8, 0, -5.5]), (6.8, [-2.6, 0.7, -4.4], OUTWARD), (8, [-2.4, 0, -3.4], INWARD)],
    "left_foot": [(0, [2.2, 0, 0]), (2, [2.4, 0, 0]), (2.8, [2.5, 0.7, 4]), (3.5, [2.6, 0, 6.8], OUTWARD), (5.5, [2.6, 0, 6.8]),
                  (6.8, [2.5, 0.4, 5]), (8, [2.4, 0, 3])],
    "eyes": {
        # Raised on the right, and down across the whole view to the left.
        "right": [(0, [0.58, -0.42, -0.76, 34, 72, -20]), (1.4, [0.5, -0.24, -0.8, 46, 66, -28], OUTWARD),
                  (1.8, [0.5, -0.24, -0.8, 46, 64, -28]), (3, [0.24, -0.27, -0.82, -44, 46, -4], INWARD),
                  (4.2, [-0.12, -0.38, -0.84, -84, 16, 14], OUTWARD),
                  (5.8, [-0.2, -0.42, -0.82, -88, 12, 16], OUTWARD), (8, [-0.2, -0.4, -0.8, -84, 26, 14], IN_OUT)],
    },
}

# The backhand: across from the left to the right, stepping in with the left foot.
CLIPS["sword_slash_2"] = {
    "length": 8, "contact": 3, "layer": "upper",
    "root": [(0, [2, -18, 0, 0, 1.3, -1.2]), (1.5, [5, -32, 0, 0, 2.6, 0], OUTWARD), (3, [2, 10, 0, 0, 1.5, -2.4], INWARD),
             (4.5, [0, 28, 0, 0, 1.9, -2.8], OUTWARD), (8, [0, 14, 0, 0, 0.9, -0.8], IN_OUT)],
    "body": [(0, [9, -20, -4]), (1.5, [18, -34, -8], OUTWARD), (3, [6, -2, 0], INWARD), (4.5, [-6, 28, 7], OUTWARD),
             (8, [-3, 16, 3], IN_OUT)],
    "right_arm": [(0, [-26, -52, 6]), (1.5, [-34, -74, 0], OUTWARD), (3, [-36, -4, 10], INWARD),
                  (4.3, [-34, 58, 10], OUTWARD), (5.6, [-34, 74, 8], OUTWARD), (8, [-74, 58, 18], IN_OUT)],
    "right_forearm": [(0, [-34, 0, 0]), (1.8, [-62, 0, 0], OUTWARD), (3, [-20, 0, -22], INWARD), (4.3, [-2, 0, -8], OUTWARD),
                      (5.6, [-14, 0, 0], IN_OUT), (8, [-52, 0, 0], IN_OUT)],
    "left_arm": [(0, [20, 0, -24]), (1.5, [26, 0, -16], OUTWARD), (3, [-22, 0, -30], INWARD), (4.5, [-54, 0, -46], OUTWARD),
                 (8, [-40, 0, -22], IN_OUT)],
    "left_forearm": [(0, [-40, 0, 0]), (1.5, [-54, 0, 0], OUTWARD), (4.5, [-26, 0, 0], IN_OUT), (8, [-44, 0, 0], IN_OUT)],
    "right_foot": [(0, [-2.4, 0, -3.4]), (2, [-2.4, 0, -1.6]), (2.8, [-2.5, 0.7, 3.4]), (3.5, [-2.6, 0, 6.8], OUTWARD),
                   (5.5, [-2.6, 0, 6.8]), (6.8, [-2.5, 0.4, 4.8]), (8, [-2.4, 0, 2.6])],
    "left_foot": [(0, [2.4, 0, 3]), (1, [2.4, 0.4, 2.6]), (2.1, [2.6, 1.8, -1]), (3, [2.8, 0, -5.5], INWARD),
                  (5.5, [2.8, 0, -5.5]), (6.8, [2.6, 0.7, -4], OUTWARD), (8, [2.4, 0, -2.6], INWARD)],
    "eyes": {
        # The way back: from low on the left up to the right.
        "right": [(0, [-0.2, -0.4, -0.8, -84, 26, 14]), (1.4, [-0.24, -0.42, -0.8, -90, 12, 16], OUTWARD),
                  (1.8, [-0.24, -0.42, -0.8, -90, 12, 16]), (3, [0.16, -0.35, -0.84, -34, 52, -4], INWARD),
                  (4.2, [0.42, -0.25, -0.84, 64, 40, -26], OUTWARD),
                  (5.8, [0.48, -0.23, -0.82, 72, 42, -26], OUTWARD), (8, [0.5, -0.26, -0.8, 62, 52, -28], IN_OUT)],
    },
}

# Over the head, with the whole weight behind it: rises on the back foot, falls on the front one.
CLIPS["sword_slash_3"] = {
    "length": 12, "contact": 5, "layer": "upper",
    "root": [(0, [0, 14, 0, 0, 0.9, -0.8]), (2.8, [-5, 14, 0, 0, 0.3, 2.4], OUTWARD), (3.5, [-4, 10, 0, 0, 0.3, 1.6]),
             (5, [6, -6, 0, 0, 2, -3.4], INWARD), (6.5, [12, -10, 0, 0, 3.8, -4.2], OUTWARD), (8.5, [10, -8, 0, 0, 3.2, -3.6]),
             (12, [0, 0, 0, 0, 0.3, 0], IN_OUT)],
    "body": [(0, [-3, 16, 3]), (3, [-16, 14, 2], OUTWARD), (5, [14, -6, -2], INWARD), (6.8, [30, -12, -4], OUTWARD),
             (8.5, [25, -10, -3], IN_OUT), (12, [2, 0, 0], IN_OUT)],
    "right_arm": [(0, [-74, 58, 18]), (3, [-176, 10, 14], OUTWARD), (5, [-74, -4, 6], INWARD), (6.4, [-24, -12, 2], OUTWARD),
                  (8.5, [-32, -12, 3], IN_OUT), (12, [-24, 0, 5], IN_OUT)],
    "right_forearm": [(0, [-52, 0, 0]), (3.4, [-86, 0, 0], OUTWARD), (5, [-14, 0, 0], INWARD), (6.2, [0, 0, 0], OUTWARD),
                      (8.5, [-12, 0, 0], IN_OUT), (12, [-14, 0, 0], IN_OUT)],
    "left_arm": [(0, [-40, 0, -22]), (3, [-104, -14, -10], OUTWARD), (5, [-20, 0, -30], INWARD), (6.8, [42, 0, -38], OUTWARD),
                 (8.5, [34, 0, -34], IN_OUT), (12, [2, 0, -5], IN_OUT)],
    "left_forearm": [(0, [-44, 0, 0]), (3, [-30, 0, 0], OUTWARD), (6.8, [-52, 0, 0], IN_OUT), (12, [-12, 0, 0], IN_OUT)],
    "right_foot": [(0, [-2.4, 0, 2.6]), (2.6, [-2.4, 0, 2.6]), (3.9, [-2.5, 2.8, -2.5]), (5, [-2.7, 0, -7], INWARD),
                   (8.5, [-2.7, 0, -7]), (10, [-2.4, 0.9, -3.5]), (11.4, [-1.9, 0, 0]), (12, [-1.9, 0, 0])],
    "left_foot": [(0, [2.4, 0, -2.6]), (1.2, [2.5, 0.8, 0]), (2.4, [2.6, 0, 2.4]), (4, [2.6, 0, 3]), (5, [2.6, 0.4, 5.4]), (6, [2.6, 0, 7.2], OUTWARD),
                  (8.8, [2.6, 0, 7.2]), (10.3, [2.2, 0.8, 3]), (12, [1.9, 0, 0])],
    "eyes": {
        # Up over the head, and down through the middle.
        "right": [(0, [0.5, -0.26, -0.8, 62, 52, -28]), (2.8, [0.36, -0.1, -0.82, 20, 82, -20], OUTWARD),
                  (3.6, [0.36, -0.08, -0.82, 20, 84, -20]), (5, [0.17, -0.21, -0.86, -28, 48, -4], INWARD),
                  (6.4, [-0.08, -0.41, -0.86, -66, 6, 12], OUTWARD),
                  (8.8, [-0.08, -0.4, -0.86, -68, 10, 12], IN_OUT), (12, None, IN_OUT)],
    },
}

# The dashes: thrown at once into the glide, which lasts until the contact; then a foot is planted to brake.
CLIPS["dash_forward"] = {
    "length": 12, "contact": 6, "layer": "full",
    "root": [(0, [4, 0, 0, 0, 1.2, 0]), (1.5, [24, 0, 0, 0, 3.2, -1], OUTWARD), (6, [20, 0, 0, 0, 3, -1]),
             (7.8, [-8, 0, 0, 0, 3.4, 1], OUTWARD), (9, [-5, 0, 0, 0, 2.6, 0.6], IN_OUT), (12, [0, 0, 0, 0, 0.2, 0], IN_OUT)],
    "body": [(0, [4, 0, 0]), (1.5, [20, -10, 0], OUTWARD), (6, [16, -7, 0]), (7.8, [4, 4, 0], IN_OUT),
             (9, [8, 2, 0], IN_OUT), (12, [0, 0, 0], IN_OUT)],
    "right_arm": [(0, [-20, 0, 6]), (1.5, [52, 0, 16], OUTWARD), (6, [44, 0, 20]), (8, [-42, 0, 26], IN_OUT),
                  (12, [-6, 0, 4], IN_OUT)],
    "right_forearm": [(0, [-50, 0, 0]), (1.8, [-18, 0, 0], OUTWARD), (6, [-26, 0, 0]), (8.4, [-46, 0, 0], IN_OUT),
                      (12, [-12, 0, 0], IN_OUT)],
    "left_arm": [(0, [-20, 0, -6]), (1.5, [40, 0, -26], OUTWARD), (6, [34, 0, -30]), (8, [-34, 0, -34], IN_OUT),
                 (12, [-4, 0, -4], IN_OUT)],
    "left_forearm": [(0, [-50, 0, 0]), (2, [-24, 0, 0], OUTWARD), (6, [-30, 0, 0]), (8.4, [-52, 0, 0], IN_OUT),
                     (12, [-12, 0, 0], IN_OUT)],
    "right_foot": [(0, [-1.9, 0, 0]), (1.5, [-2.2, 2.6, -4.5], OUTWARD), (5.4, [-2.2, 1.6, -5.5]), (6.8, [-2.4, 0, -7.5], OUTWARD),
                   (9, [-2.4, 0, -6]), (10.4, [-2, 0.8, -2.4]), (12, [-1.9, 0, 0])],
    "left_foot": [(0, [1.9, 0, 2]), (1.5, [2, 0.3, 9], OUTWARD), (5.6, [2, 0.6, 9.4]), (8, [2.4, 0, 4], IN_OUT), (12, [1.9, 0, 0])],
}

CLIPS["dash_back"] = {
    "length": 12, "contact": 6, "layer": "full",
    "root": [(0, [-3, 0, 0, 0, 1.4, 0]), (1.5, [-20, 0, 0, 0, 2.8, 1], OUTWARD), (6, [-17, 0, 0, 0, 2.6, 1]),
             (7.8, [10, 0, 0, 0, 3.6, -0.6], OUTWARD), (9, [8, 0, 0, 0, 2.8, -0.4], IN_OUT), (12, [0, 0, 0, 0, 0.2, 0], IN_OUT)],
    "body": [(0, [4, 0, 0]), (1.5, [6, 8, 0], OUTWARD), (6, [2, 6, 0]), (7.8, [18, 0, 0], OUTWARD), (9, [14, 0, 0], IN_OUT),
             (12, [0, 0, 0], IN_OUT)],
    "right_arm": [(0, [-10, 0, 6]), (1.5, [-66, 0, 14], OUTWARD), (6, [-54, 0, 18]), (8, [26, 0, 28], IN_OUT),
                  (12, [-6, 0, 4], IN_OUT)],
    "right_forearm": [(0, [-20, 0, 0]), (1.8, [-34, 0, 0], OUTWARD), (6, [-24, 0, 0]), (8.4, [-40, 0, 0], IN_OUT),
                      (12, [-12, 0, 0], IN_OUT)],
    "left_arm": [(0, [-10, 0, -6]), (1.5, [-74, 0, -20], OUTWARD), (6, [-62, 0, -26]), (8, [18, 0, -36], IN_OUT),
                 (12, [-4, 0, -4], IN_OUT)],
    "left_forearm": [(0, [-20, 0, 0]), (2, [-28, 0, 0], OUTWARD), (6, [-20, 0, 0]), (8.4, [-44, 0, 0], IN_OUT),
                     (12, [-12, 0, 0], IN_OUT)],
    "right_foot": [(0, [-1.9, 0, -1]), (1.5, [-2.2, 1.4, -7.5], OUTWARD), (5.6, [-2.2, 1.8, -6.5]), (8, [-2.4, 0, -2.5], IN_OUT),
                   (12, [-1.9, 0, 0])],
    "left_foot": [(0, [1.9, 0, 0]), (1.5, [2.2, 2.8, -1.5], OUTWARD), (5.2, [2.2, 2.2, 1]), (6.8, [2.6, 0, 9], OUTWARD),
                  (9, [2.6, 0, 8]), (10.4, [2.1, 0.8, 2.4]), (12, [1.9, 0, 0])],
}

CLIPS["dash_right"] = {
    "length": 12, "contact": 6, "layer": "full",
    "root": [(0, [2, 0, -3, 0, 1.4, 0]), (1.5, [5, 6, -18, -0.6, 3, 0], OUTWARD), (6, [5, 5, -15, -0.6, 2.8, 0]),
             (7.8, [4, -3, 9, 0.6, 3.4, 0], OUTWARD), (9, [3, -2, 6, 0.4, 2.6, 0], IN_OUT), (12, [0, 0, 0, 0, 0.2, 0], IN_OUT)],
    "body": [(0, [4, 0, -2]), (1.5, [12, 10, -14], OUTWARD), (6, [10, 8, -11]), (7.8, [10, -4, 6], OUTWARD),
             (9, [8, -2, 4], IN_OUT), (12, [0, 0, 0], IN_OUT)],
    "right_arm": [(0, [-20, 0, 8]), (1.5, [-34, 0, 14], OUTWARD), (6, [-28, 0, 18]), (8, [-20, 0, 52], IN_OUT),
                  (12, [-6, 0, 4], IN_OUT)],
    "right_forearm": [(0, [-30, 0, 0]), (1.8, [-74, 0, 0], OUTWARD), (6, [-62, 0, 0]), (8.4, [-26, 0, 0], IN_OUT),
                      (12, [-12, 0, 0], IN_OUT)],
    "left_arm": [(0, [-10, 0, -8]), (1.5, [16, 0, -62], OUTWARD), (6, [14, 0, -52]), (8, [-26, 0, -14], IN_OUT),
                 (12, [-4, 0, -4], IN_OUT)],
    "left_forearm": [(0, [-20, 0, 0]), (2, [-22, 0, 0], OUTWARD), (6, [-30, 0, 0]), (8.4, [-56, 0, 0], IN_OUT),
                     (12, [-12, 0, 0], IN_OUT)],
    "right_foot": [(0, [-1.9, 0, 0]), (1.5, [-6, 2, -1.5], OUTWARD), (5.4, [-6.6, 1.4, -1]), (6.8, [-8, 0, -0.5], OUTWARD),
                   (9, [-7, 0, 0]), (10.4, [-3.6, 0.8, 0]), (12, [-1.9, 0, 0])],
    "left_foot": [(0, [2.4, 0, 0]), (1.5, [7.4, 0.8, 1], OUTWARD), (5.6, [7, 1.4, 1.5]), (8, [2.8, 0, 0.6], IN_OUT),
                  (12, [1.9, 0, 0])],
}


def other_side(clip):
    """The same clip in a mirror."""
    out = {}
    for part, keys in clip.items():
        if not isinstance(keys, list):
            out[part] = keys
            continue
        flip = (-1, 1, 1) if part.endswith("foot") else (1, -1, -1, -1, 1, 1)
        name = part.replace("right", "?").replace("left", "right").replace("?", "left")
        out[name] = [(k[0], [a * b for a, b in zip(k[1], flip)], *k[2:]) for k in keys]
    return out


CLIPS["dash_left"] = other_side(CLIPS["dash_right"])

# Knees to the chest while the arms push the air down, then everything opens at the top.
CLIPS["double_jump"] = {
    "length": 13, "layer": "full",
    "root": [(0, [0, 0, 0, 0, 0, 0]), (2.6, [16, 0, 0, 0, -1, 0], OUTWARD), (4, [14, 0, 0, 0, -1, 0]),
             (7.5, [-8, 0, 0, 0, 0, 0], IN_OUT), (13, [0, 0, 0, 0, 0, 0], IN_OUT)],
    "body": [(0, [0, 0, 0]), (2.4, [22, 0, 0], OUTWARD), (4, [19, 0, 0]), (7.5, [-8, 0, 0], IN_OUT), (13, [2, 0, 0], IN_OUT)],
    "right_arm": [(0, [-70, 0, 34]), (2.2, [30, 0, 24], OUTWARD), (4, [34, 0, 20]), (8, [-14, 0, 74], IN_OUT),
                  (13, [-6, 0, 22], IN_OUT)],
    "right_forearm": [(0, [-70, 0, 0]), (2.4, [-6, 0, 0], OUTWARD), (4.5, [-14, 0, 0]), (8, [-20, 0, 0], IN_OUT),
                      (13, [-34, 0, 0], IN_OUT)],
    "left_arm": [(0, [-70, 0, -34]), (2.2, [30, 0, -24], OUTWARD), (4, [34, 0, -20]), (8, [-14, 0, -74], IN_OUT),
                 (13, [-6, 0, -22], IN_OUT)],
    "left_forearm": [(0, [-70, 0, 0]), (2.4, [-6, 0, 0], OUTWARD), (4.5, [-14, 0, 0]), (8, [-20, 0, 0], IN_OUT),
                     (13, [-34, 0, 0], IN_OUT)],
    "right_leg": [(0, [-20, 0, 3]), (2.6, [-112, 0, 5], OUTWARD), (4, [-108, 0, 5]), (7.5, [-24, 0, 4], IN_OUT),
                  (13, [-26, 0, 3], IN_OUT)],
    "right_shin": [(0, [30, 0, 0]), (2.6, [122, 0, 0], OUTWARD), (4, [116, 0, 0]), (7.8, [18, 0, 0], IN_OUT),
                   (13, [30, 0, 0], IN_OUT)],
    "left_leg": [(0, [0, 0, -3]), (3, [-98, 0, -5], OUTWARD), (4.4, [-94, 0, -5]), (8, [14, 0, -4], IN_OUT),
                 (13, [8, 0, -3], IN_OUT)],
    "left_shin": [(0, [30, 0, 0]), (3, [126, 0, 0], OUTWARD), (4.4, [120, 0, 0]), (8.2, [22, 0, 0], IN_OUT),
                  (13, [44, 0, 0], IN_OUT)],
}

# Off a wall. A foot on it, the leg that kicks stretches, and the body opens up like after a double jump.
# This one with the wall behind.
CLIPS["wall_jump_forward"] = {
    "length": 13, "layer": "full",
    "root": [(0, [8, 0, 0, 0, 0, 0]), (1.8, [34, 0, 0, 0, -1, -1], OUTWARD), (4, [28, 0, 0, 0, -1, -1]),
             (8, [4, 0, 0, 0, 0, 0], IN_OUT), (13, [0, 0, 0, 0, 0, 0], IN_OUT)],
    "body": [(0, [10, 0, 0]), (1.8, [8, 14, 0], OUTWARD), (4, [8, 11, 0]), (8, [-6, 2, 0], IN_OUT), (13, [2, 0, 0], IN_OUT)],
    "right_arm": [(0, [-30, 0, 10]), (2, [58, 0, 30], OUTWARD), (4.5, [50, 0, 34]), (8.5, [-10, 0, 60], IN_OUT),
                  (13, [-6, 0, 22], IN_OUT)],
    "right_forearm": [(0, [-60, 0, 0]), (2, [-30, 0, 0], OUTWARD), (4.5, [-34, 0, 0]), (8.5, [-22, 0, 0], IN_OUT),
                      (13, [-34, 0, 0], IN_OUT)],
    "left_arm": [(0, [20, 0, -14]), (2.2, [-142, 0, -12], OUTWARD), (4.5, [-130, 0, -16]), (8.5, [-34, 0, -58], IN_OUT),
                 (13, [-6, 0, -22], IN_OUT)],
    "left_forearm": [(0, [-50, 0, 0]), (2.2, [-14, 0, 0], OUTWARD), (4.5, [-20, 0, 0]), (8.5, [-26, 0, 0], IN_OUT),
                     (13, [-34, 0, 0], IN_OUT)],
    "right_leg": [(0, [4, 0, 3]), (1.6, [38, 0, 4], OUTWARD), (4, [34, 0, 4]), (8, [-6, 0, 4], IN_OUT), (13, [-26, 0, 3], IN_OUT)],
    "right_shin": [(0, [104, 0, 0]), (1.6, [4, 0, 0], OUTWARD), (4, [14, 0, 0]), (8, [54, 0, 0], IN_OUT), (13, [30, 0, 0], IN_OUT)],
    "left_leg": [(0, [-40, 0, -4]), (2, [-108, 0, -6], OUTWARD), (4.4, [-102, 0, -6]), (8.5, [-20, 0, -4], IN_OUT),
                 (13, [8, 0, -3], IN_OUT)],
    "left_shin": [(0, [70, 0, 0]), (2, [104, 0, 0], OUTWARD), (4.4, [98, 0, 0]), (8.5, [40, 0, 0], IN_OUT), (13, [44, 0, 0], IN_OUT)],
}

# The wall in front: thrown back with the chest open and the arms still reaching for it.
CLIPS["wall_jump_back"] = {
    "length": 13, "layer": "full",
    "root": [(0, [6, 0, 0, 0, 0, 0]), (1.8, [-30, 0, 0, 0, -1, 1], OUTWARD), (4, [-26, 0, 0, 0, -1, 1]),
             (8, [4, 0, 0, 0, 0, 0], IN_OUT), (13, [0, 0, 0, 0, 0, 0], IN_OUT)],
    "body": [(0, [16, 0, 0]), (1.8, [14, -10, 0], OUTWARD), (4, [12, -8, 0]), (8, [2, 0, 0], IN_OUT), (13, [2, 0, 0], IN_OUT)],
    "right_arm": [(0, [-86, 0, 10]), (2, [-66, 0, 34], OUTWARD), (4.5, [-58, 0, 40]), (8.5, [-10, 0, 66], IN_OUT),
                  (13, [-6, 0, 22], IN_OUT)],
    "right_forearm": [(0, [-70, 0, 0]), (2, [-8, 0, 0], OUTWARD), (4.5, [-14, 0, 0]), (8.5, [-22, 0, 0], IN_OUT),
                      (13, [-34, 0, 0], IN_OUT)],
    "left_arm": [(0, [-86, 0, -10]), (2.2, [-84, 0, -30], OUTWARD), (4.5, [-74, 0, -36]), (8.5, [-14, 0, -66], IN_OUT),
                 (13, [-6, 0, -22], IN_OUT)],
    "left_forearm": [(0, [-70, 0, 0]), (2.2, [-12, 0, 0], OUTWARD), (4.5, [-16, 0, 0]), (8.5, [-22, 0, 0], IN_OUT),
                     (13, [-34, 0, 0], IN_OUT)],
    "right_leg": [(0, [-96, 0, 3]), (1.6, [-74, 0, 4], OUTWARD), (4, [-66, 0, 4]), (8, [-28, 0, 4], IN_OUT), (13, [-26, 0, 3], IN_OUT)],
    "right_shin": [(0, [100, 0, 0]), (1.6, [6, 0, 0], OUTWARD), (4, [14, 0, 0]), (8, [34, 0, 0], IN_OUT), (13, [30, 0, 0], IN_OUT)],
    "left_leg": [(0, [-50, 0, -4]), (2, [-42, 0, -6], OUTWARD), (4.4, [-34, 0, -6]), (8.5, [4, 0, -4], IN_OUT),
                 (13, [8, 0, -3], IN_OUT)],
    "left_shin": [(0, [80, 0, 0]), (2, [92, 0, 0], OUTWARD), (4.4, [84, 0, 0]), (8.5, [46, 0, 0], IN_OUT), (13, [44, 0, 0], IN_OUT)],
}

# The wall on the left, and off to the right.
CLIPS["wall_jump_right"] = {
    "length": 13, "layer": "full",
    "root": [(0, [6, 0, 6, 0, 0, 0]), (1.8, [8, 0, -32, 0, -1, 0], OUTWARD), (4, [8, 0, -27, 0, -1, 0]),
             (8, [4, 0, -4, 0, 0, 0], IN_OUT), (13, [0, 0, 0, 0, 0, 0], IN_OUT)],
    "body": [(0, [10, 0, 4]), (1.8, [6, 8, -8], OUTWARD), (4, [6, 7, -7]), (8, [-4, 0, 0], IN_OUT), (13, [2, 0, 0], IN_OUT)],
    "right_arm": [(0, [-20, 0, 10]), (2, [-30, 0, 118], OUTWARD), (4.5, [-28, 0, 108]), (8.5, [-12, 0, 70], IN_OUT),
                  (13, [-6, 0, 22], IN_OUT)],
    "right_forearm": [(0, [-60, 0, 0]), (2, [-16, 0, 0], OUTWARD), (4.5, [-20, 0, 0]), (8.5, [-22, 0, 0], IN_OUT),
                      (13, [-34, 0, 0], IN_OUT)],
    "left_arm": [(0, [-20, 0, -60]), (2.2, [10, 0, -44], OUTWARD), (4.5, [8, 0, -48]), (8.5, [-10, 0, -66], IN_OUT),
                 (13, [-6, 0, -22], IN_OUT)],
    "left_forearm": [(0, [-60, 0, 0]), (2.2, [-12, 0, 0], OUTWARD), (4.5, [-16, 0, 0]), (8.5, [-22, 0, 0], IN_OUT),
                     (13, [-34, 0, 0], IN_OUT)],
    "right_leg": [(0, [-50, 0, 6]), (2, [-84, 0, 12], OUTWARD), (4.4, [-78, 0, 11]), (8.5, [-28, 0, 5], IN_OUT),
                  (13, [-26, 0, 3], IN_OUT)],
    "right_shin": [(0, [80, 0, 0]), (2, [104, 0, 0], OUTWARD), (4.4, [98, 0, 0]), (8.5, [36, 0, 0], IN_OUT), (13, [30, 0, 0], IN_OUT)],
    "left_leg": [(0, [-60, 0, -40]), (1.6, [4, 0, -40], OUTWARD), (4, [4, 0, -34]), (8, [6, 0, -8], IN_OUT), (13, [8, 0, -3], IN_OUT)],
    "left_shin": [(0, [100, 0, 0]), (1.6, [4, 0, 0], OUTWARD), (4, [10, 0, 0]), (8, [36, 0, 0], IN_OUT), (13, [44, 0, 0], IN_OUT)],
}
CLIPS["wall_jump_left"] = other_side(CLIPS["wall_jump_right"])

# Out of a dash: one long stride through the air.
CLIPS["dash_jump"] = {
    "length": 14, "layer": "full",
    "root": [(0, [14, 0, 0, 0, 1, 0]), (2.4, [16, 0, 0, 0, -1, 0], OUTWARD), (7, [12, 0, 0, 0, -1, 0]), (14, [0, 0, 0, 0, 0, 0], IN_OUT)],
    "body": [(0, [12, 0, 0]), (2.4, [8, -16, 0], OUTWARD), (7, [8, -13, 0]), (14, [2, 0, 0], IN_OUT)],
    "right_arm": [(0, [30, 0, 10]), (2.6, [62, 0, 22], OUTWARD), (7, [54, 0, 26]), (14, [-6, 0, 22], IN_OUT)],
    "right_forearm": [(0, [-30, 0, 0]), (2.6, [-26, 0, 0], OUTWARD), (7, [-30, 0, 0]), (14, [-34, 0, 0], IN_OUT)],
    "left_arm": [(0, [0, 0, -10]), (2.6, [-104, 0, -8], OUTWARD), (7, [-94, 0, -12]), (14, [-6, 0, -22], IN_OUT)],
    "left_forearm": [(0, [-50, 0, 0]), (2.6, [-24, 0, 0], OUTWARD), (7, [-28, 0, 0]), (14, [-34, 0, 0], IN_OUT)],
    "right_leg": [(0, [-40, 0, 3]), (2.6, [-92, 0, 3], OUTWARD), (7, [-86, 0, 3]), (14, [-26, 0, 3], IN_OUT)],
    "right_shin": [(0, [70, 0, 0]), (2.6, [34, 0, 0], OUTWARD), (7, [24, 0, 0]), (14, [30, 0, 0], IN_OUT)],
    "left_leg": [(0, [20, 0, -3]), (2.6, [44, 0, -3], OUTWARD), (7, [40, 0, -3]), (14, [8, 0, -3], IN_OUT)],
    "left_shin": [(0, [20, 0, 0]), (2.6, [30, 0, 0], OUTWARD), (7, [46, 0, 0]), (14, [44, 0, 0], IN_OUT)],
}

# Hanging from the wings: chest to the ground ahead, arms back and out, legs trailing. The wings are drawn apart.
CLIPS["glide"] = {
    "length": 48, "loop_from": 8, "layer": "full",
    "root": [(0, [6, 0, 0, 0, -1, 0]), (3, [18, 0, 0, 0, -2, 0], OUTWARD), (8, [40, 0, 0, 0, 0, 0], IN_OUT),
             (28, [43, 0, 0, 0, 0.8, 0], IN_OUT), (48, [40, 0, 0, 0, 0, 0], IN_OUT)],
    "body": [(0, [2, 0, 0]), (3, [-10, 0, 0], OUTWARD), (8, [6, 0, 0], IN_OUT), (28, [4, 0, 0], IN_OUT), (48, [6, 0, 0], IN_OUT)],
    "right_arm": [(0, [-10, 0, 30]), (3, [-20, 0, 96], OUTWARD), (8, [34, 0, 46], IN_OUT), (28, [37, 0, 49], IN_OUT),
                  (48, [34, 0, 46], IN_OUT)],
    "right_forearm": [(0, [-30, 0, 0]), (3, [-10, 0, 0], OUTWARD), (8, [-18, 0, 0], IN_OUT), (28, [-14, 0, 0], IN_OUT),
                      (48, [-18, 0, 0], IN_OUT)],
    "left_arm": [(0, [-10, 0, -30]), (3, [-20, 0, -96], OUTWARD), (8, [34, 0, -46], IN_OUT), (28, [37, 0, -49], IN_OUT),
                 (48, [34, 0, -46], IN_OUT)],
    "left_forearm": [(0, [-30, 0, 0]), (3, [-10, 0, 0], OUTWARD), (8, [-18, 0, 0], IN_OUT), (28, [-14, 0, 0], IN_OUT),
                     (48, [-18, 0, 0], IN_OUT)],
    "right_leg": [(0, [-20, 0, 3]), (3, [-40, 0, 4], OUTWARD), (8, [16, 0, 5], IN_OUT), (28, [12, 0, 5], IN_OUT), (48, [16, 0, 5], IN_OUT)],
    "right_shin": [(0, [30, 0, 0]), (3, [60, 0, 0], OUTWARD), (8, [16, 0, 0], IN_OUT), (28, [22, 0, 0], IN_OUT), (48, [16, 0, 0], IN_OUT)],
    "left_leg": [(0, [4, 0, -3]), (3, [-20, 0, -4], OUTWARD), (8, [2, 0, -5], IN_OUT), (28, [6, 0, -5], IN_OUT), (48, [2, 0, -5], IN_OUT)],
    "left_shin": [(0, [40, 0, 0]), (3, [66, 0, 0], OUTWARD), (8, [44, 0, 0], IN_OUT), (28, [38, 0, 0], IN_OUT), (48, [44, 0, 0], IN_OUT)],
}

# Hanging by the left hand, with the weapon in the other. The feet are 1.58 blocks under the edge and the body 0.32 from
# the wall: that is where the hand has to be. It sways a little.
CLIPS["ledge"] = {
    "length": 44, "loop_from": 4, "layer": "full",
    "root": [(0, [-2, 4, 2, 0, 1.5, 0]), (4, [-4, 8, 2, 0, 0, 0], IN_OUT), (24, [-4, 10, -2, 0, 0.4, 0], IN_OUT), (44, [-4, 8, 2, 0, 0, 0], IN_OUT)],
    "body": [(0, [6, 2, 0]), (4, [2, 6, 0], IN_OUT), (24, [3, 8, 1], IN_OUT), (44, [2, 6, 0], IN_OUT)],
    "left_arm": [(0, [-110, 0, -4]), (4, [-89, -10, -2], IN_OUT), (24, [-88, -14, 2], IN_OUT), (44, [-89, -10, -2], IN_OUT)],
    "left_forearm": [(0, [-20, 0, 0]), (4, [-60, 0, 0], IN_OUT), (24, [-63, 0, 0], IN_OUT), (44, [-60, 0, 0], IN_OUT)],
    "right_arm": [(0, [-30, 0, 24]), (4, [10, 0, 16], IN_OUT), (24, [6, 0, 19], IN_OUT), (44, [10, 0, 16], IN_OUT)],
    "right_forearm": [(0, [-50, 0, 0]), (4, [-26, 0, 0], IN_OUT), (24, [-30, 0, 0], IN_OUT), (44, [-26, 0, 0], IN_OUT)],
    "right_leg": [(0, [-34, 0, 3]), (4, [6, 0, 3], IN_OUT), (24, [10, 0, 5], IN_OUT), (44, [6, 0, 3], IN_OUT)],
    "right_shin": [(0, [50, 0, 0]), (4, [20, 0, 0], IN_OUT), (24, [16, 0, 0], IN_OUT), (44, [20, 0, 0], IN_OUT)],
    "left_leg": [(0, [-20, 0, -3]), (4, [-6, 0, -3], IN_OUT), (24, [-2, 0, -1], IN_OUT), (44, [-6, 0, -3], IN_OUT)],
    "left_shin": [(0, [44, 0, 0]), (4, [36, 0, 0], IN_OUT), (24, [40, 0, 0], IN_OUT), (44, [36, 0, 0], IN_OUT)],
}

# Up in five ticks, pushing with both arms, and ahead in three: the right foot is on the stone at the seventh.
CLIPS["climb_up"] = {
    "length": 12, "layer": "full",
    "root": [(0, [-4, 6, 0]), (2.5, [10, 0, 0], IN_OUT), (5, [26, -4, 0], IN_OUT), (7, [18, -4, 0, 0, 2, 0], IN_OUT), (9.5, [6, 0, 0, 0, 0.6, 0], IN_OUT),
             (12, [0, 0, 0], IN_OUT)],
    "body": [(0, [2, 4, 0]), (2.5, [10, 0, 0], IN_OUT), (5, [18, 0, 0], IN_OUT), (8, [12, 0, 0], IN_OUT), (12, [0, 0, 0], IN_OUT)],
    "left_arm": [(0, [-89, -6, -2]), (2.5, [-62, 0, -10], IN_OUT), (5, [-34, 0, -10], IN_OUT), (7.5, [10, 0, -16], IN_OUT), (12, [-4, 0, -4], IN_OUT)],
    "left_forearm": [(0, [-60, 0, 0]), (2.5, [-60, 0, 0]), (5, [-8, 0, 0], IN_OUT), (7.5, [-20, 0, 0], IN_OUT), (12, [-10, 0, 0], IN_OUT)],
    "right_arm": [(0, [-70, 4, 8]), (2.5, [-58, 0, 12], IN_OUT), (5, [-32, 0, 14], IN_OUT), (7.5, [14, 0, 20], IN_OUT), (12, [-4, 0, 4], IN_OUT)],
    "right_forearm": [(0, [-50, 0, 0]), (2.5, [-72, 0, 0], IN_OUT), (5, [-10, 0, 0], IN_OUT), (7.5, [-26, 0, 0], IN_OUT), (12, [-10, 0, 0], IN_OUT)],
    "right_leg": [(0, [6, 0, 3]), (2.5, [-60, 0, 4], IN_OUT), (4.8, [-118, 0, 5], OUTWARD), (7, [-78, 0, 4], IN_OUT), (9.5, [-22, 0, 2], IN_OUT), (12, [0, 0, 0], IN_OUT)],
    "right_shin": [(0, [20, 0, 0]), (2.5, [84, 0, 0], IN_OUT), (4.8, [104, 0, 0], OUTWARD), (7, [72, 0, 0], IN_OUT), (9.5, [22, 0, 0], IN_OUT), (12, [0, 0, 0], IN_OUT)],
    "left_leg": [(0, [-6, 0, -3]), (3, [2, 0, -3], IN_OUT), (5.5, [6, 0, -3], IN_OUT), (7.5, [12, 0, -3], IN_OUT), (9.5, [-14, 0, -2], IN_OUT), (12, [0, 0, 0], IN_OUT)],
    "left_shin": [(0, [36, 0, 0]), (3, [22, 0, 0], IN_OUT), (5.5, [26, 0, 0], IN_OUT), (7.5, [44, 0, 0], IN_OUT), (9.5, [36, 0, 0], IN_OUT), (12, [0, 0, 0], IN_OUT)],
}

# Over something low without stopping: the left hand on it from the second tick to the fifth, the legs together to the
# other side.
CLIPS["vault"] = {
    "length": 11, "layer": "full", "blend": 1.5,
    "root": [(0, [10, 0, 0]), (2, [12, 0, 20, 0, -1, 0], OUTWARD), (4, [8, -6, 25, 0, -2, 0], IN_OUT), (6, [4, -4, 14, 0, -1, 0], IN_OUT), (8.5, [8, 0, 0, 0, 0.8, 0], IN_OUT),
             (11, [2, 0, 0], IN_OUT)],
    "body": [(0, [10, 0, 0]), (2, [18, -10, 6], OUTWARD), (4, [14, -14, 10], IN_OUT), (6, [6, -4, 4], IN_OUT), (8.5, [10, 0, 0], IN_OUT), (11, [2, 0, 0], IN_OUT)],
    "left_arm": [(0, [-40, 0, -16]), (2, [-46, 0, -34], OUTWARD), (5, [4, 0, -38], IN_OUT), (7, [30, 0, -34], IN_OUT), (11, [-4, 0, -6], IN_OUT)],
    "left_forearm": [(0, [-40, 0, 0]), (2, [-8, 0, 0], OUTWARD), (5, [-6, 0, 0]), (7, [-30, 0, 0], IN_OUT), (11, [-14, 0, 0], IN_OUT)],
    "right_arm": [(0, [-20, 0, 16]), (2.5, [-34, 0, 56], OUTWARD), (5, [-20, 0, 66], IN_OUT), (8, [4, 0, 30], IN_OUT), (11, [-4, 0, 6], IN_OUT)],
    "right_forearm": [(0, [-40, 0, 0]), (2.5, [-34, 0, 0], OUTWARD), (8, [-40, 0, 0], IN_OUT), (11, [-14, 0, 0], IN_OUT)],
    "right_leg": [(0, [-30, 0, 4]), (2, [-74, 0, 18], OUTWARD), (4, [-66, 0, 26], IN_OUT), (6, [-58, 0, 12], IN_OUT), (8.5, [-30, 0, 3], IN_OUT), (11, [-4, 0, 0], IN_OUT)],
    "right_shin": [(0, [40, 0, 0]), (2, [84, 0, 0], OUTWARD), (4, [64, 0, 0], IN_OUT), (6, [44, 0, 0], IN_OUT), (8.5, [36, 0, 0], IN_OUT), (11, [6, 0, 0], IN_OUT)],
    "left_leg": [(0, [10, 0, -2]), (2, [-58, 0, 14], OUTWARD), (4, [-62, 0, 24], IN_OUT), (6, [-40, 0, 10], IN_OUT), (8.5, [4, 0, -2], IN_OUT), (11, [0, 0, 0], IN_OUT)],
    "left_shin": [(0, [50, 0, 0]), (2, [90, 0, 0], OUTWARD), (4, [70, 0, 0], IN_OUT), (6, [60, 0, 0], IN_OUT), (8.5, [34, 0, 0], IN_OUT), (11, [4, 0, 0], IN_OUT)],
}

# The knees give, one hand looks for the ground and the other arm flies up; then a slower rise.
CLIPS["hard_landing"] = {
    "length": 15, "contact": 6, "layer": "full",
    "root": [(0, [0, 0, 0, 0, 1.5, 0]), (2, [20, -8, 0, 0, 5, -0.8], OUTWARD), (3.2, [23, -9, 0, 0, 5.4, -1], OUTWARD),
             (6, [19, -8, 0, 0, 4.8, -0.8], IN_OUT), (11, [3, -2, 0, 0, 1.3, -0.4], IN_OUT), (15, [0, 0, 0, 0, 0.2, 0], IN_OUT)],
    "body": [(0, [6, 0, 0]), (2.4, [46, -8, 0], OUTWARD), (3.6, [50, -10, 0], OUTWARD), (6.5, [43, -8, 0], IN_OUT),
             (11.5, [6, -1, 0], IN_OUT), (15, [0, 0, 0], IN_OUT)],
    "right_arm": [(0, [-10, 0, 40]), (2.4, [-56, 0, 8], OUTWARD), (6, [-52, 0, 8]), (11, [-22, 0, 10], IN_OUT),
                  (15, [-6, 0, 4], IN_OUT)],
    "right_forearm": [(0, [-20, 0, 0]), (2.4, [-8, 0, 0], OUTWARD), (3.6, [-18, 0, 0], OUTWARD), (6, [-16, 0, 0]),
                      (10, [-40, 0, 0], IN_OUT), (15, [-12, 0, 0], IN_OUT)],
    "left_arm": [(0, [-10, 0, -50]), (2.6, [46, 0, -58], OUTWARD), (4, [40, 0, -50], IN_OUT), (6.5, [30, 0, -44]),
                 (11.5, [2, 0, -14], IN_OUT), (15, [-4, 0, -4], IN_OUT)],
    "left_forearm": [(0, [-20, 0, 0]), (3, [-30, 0, 0], OUTWARD), (10, [-36, 0, 0], IN_OUT), (15, [-12, 0, 0], IN_OUT)],
    "right_foot": [(0, [-2.2, 0, 1]), (1.6, [-2.8, 0, 1.5], OUTWARD), (8, [-2.8, 0, 1.5]), (10.2, [-2.3, 0.8, 1]),
                   (12, [-1.9, 0, 0]), (15, [-1.9, 0, 0])],
    "left_foot": [(0, [2.2, 0, -1]), (1.4, [2.8, 0, -4], OUTWARD), (10.5, [2.8, 0, -4]), (12.4, [2.3, 0.7, -1.8]),
                  (14, [1.9, 0, 0]), (15, [1.9, 0, 0])],
}

# Over the shoulder, like a ball: the right elbow turns the blade across, or it would go into the ground. By the contact
# the feet are down, and there the turns that are all but complete are written as what is left of them.
def roll(heading):
    back, side = heading == "back", {"right": 90, "left": -90}.get(heading, 0)
    over = [(0, 14), (1, 62), (2, 126), (3, 186), (4, 246), (5, 304), (6, 338), (6.01, -22), (7, -4), (8, 6), (10, 0)]
    chin = [(0, 0), (1, 26), (2, 40), (3, 44), (4, 42), (5, 32), (6, 16), (6.01, 16), (7, 4), (8, -6), (10, 0)]
    tilt = {} if side else {1: 30, 2: 44, 3: 44, 4: 24, 5: 6}
    # Where the right arm keeps the blade off the ground.
    tucked, rolling = ([-96, -28, 9], [-76, -28, 9]) if side else ([-96, 14, 12], [-88, 14, 12])
    root, head = [], []
    for (t, turn), (_, tuck) in zip(over, chin):
        # Getting up backwards the weight comes forward all the same.
        turn = (max(-turn, 0) if t > 6 else -turn) if back else turn
        yaw = side * (min(1, t / 1.5) if t <= 6.01 else (10 - t) / 4)
        root.append((t, [turn, yaw, tilt.get(t, 0)]))
        head.append((t, [turn + tuck, yaw, tilt.get(t, 0)]))
    return grounded({
        "length": 10, "contact": 6, "layer": "full",
        "root": root, "head": head,
        "body": [(0, [24, 0, 0]), (1.2, [50, 0, 0], OUTWARD), (4.6, [52, 0, 0]), (6, [36, 0, 0], IN_OUT), (8, [14, 0, 0], IN_OUT),
                 (10, [3, 0, 0], IN_OUT)],
        "right_arm": [(0, [-50, 0, 10]), (1.2, tucked, OUTWARD), (4.8, rolling), (6.4, [-52, 18, 26], IN_OUT),
                      (8, [-36, 10, 20], IN_OUT), (10, [-20, 0, 8], IN_OUT)],
        "right_forearm": [(0, [-50, 0, 0]), (1.2, [-96, 70, 0], OUTWARD), (4.4, [-100, 70, 0]), (6.4, [-64, 0, 0], IN_OUT),
                          (8, [-44, 0, 0], IN_OUT), (10, [-24, 0, 0], IN_OUT)],
        "left_arm": [(0, [-70, 0, -10]), (1.2, [-98, -14, -12], OUTWARD), (4.8, [-88, -14, -12]), (6.2, [-20, 0, -34], IN_OUT),
                     (8, [-6, 0, -22], IN_OUT), (10, [-8, 0, -6], IN_OUT)],
        "left_forearm": [(0, [-40, 0, 0]), (1.2, [-96, 0, 0], OUTWARD), (4.8, [-100, 0, 0]), (6.4, [-40, 0, 0], IN_OUT),
                         (10, [-20, 0, 0], IN_OUT)],
        "right_leg": [(0, [-60, 0, 3]), (1.2, [-118, 0, 3], OUTWARD), (4.4, [-116, 0, 3]), (5.6, [-104, 0, 4], IN_OUT),
                      (6.6, [-92, 0, 4], IN_OUT), (8, [-56, 0, 4], IN_OUT), (10, [-20, 0, 2], IN_OUT)],
        "right_shin": [(0, [74, 0, 0]), (1.2, [128, 0, 0], OUTWARD), (4.4, [126, 0, 0]), (5.6, [104, 0, 0], IN_OUT),
                       (6.6, [92, 0, 0], IN_OUT), (8, [78, 0, 0], IN_OUT), (10, [34, 0, 0], IN_OUT)],
        "left_leg": [(0, [-34, 0, -3]), (1.2, [-108, 0, -3], OUTWARD), (4.4, [-108, 0, -3]), (5.6, [-70, 0, -4], IN_OUT),
                     (6.6, [-24, 0, -4], IN_OUT), (8, [-10, 0, -3], IN_OUT), (10, [-10, 0, -2], IN_OUT)],
        "left_shin": [(0, [80, 0, 0]), (1.2, [124, 0, 0], OUTWARD), (4.4, [122, 0, 0]), (5.6, [116, 0, 0], IN_OUT),
                      (6.6, [92, 0, 0], IN_OUT), (8, [60, 0, 0], IN_OUT), (10, [24, 0, 0], IN_OUT)],
        # The view never turns: the forearm crosses it, with the weapon out by the side.
        "eyes": {
            "right_arm": [(0, [0, 0, 0, 0, 0, 0]), (1.2, [16, 6, 58, -4, 1, -1], OUTWARD), (4.4, [8, 14, 70, -7, -1, -1]),
                          (6.6, [-4, 4, 10, -1, -3, 0], IN_OUT), (10, [0, 0, 0, 0, 0, 0], IN_OUT)],
            "item": gripped([(0, [0, 0, 0]), (1.2, [0, 0, -125], OUTWARD), (4.4, [0, 0, -140]), (6.6, [-6, 0, -30], IN_OUT),
                             (10, [0, 0, 0], IN_OUT)], 10),
        },
    })


for heading in ("forward", "back", "right", "left"):
    CLIPS["roll_" + heading] = roll(heading)

# Out of the dash, with the hips already low: level, from behind the right hip to past the left one.
CLIPS["dash_hit"] = {
    "length": 11, "contact": 3, "layer": "full", "blend": 1.5,
    "root": [(0, [20, 8, 0, 0, 3, -1]), (1.4, [14, 34, 0, 0, 3.8, -0.6], OUTWARD), (3, [14, -16, 0, 0, 4, -2.8], INWARD),
             (4.6, [12, -38, 0, 0.4, 4, -3.2], OUTWARD), (6.5, [8, -30, 0, 0.2, 3, -2.4]), (11, [0, -8, 0, 0, 0.6, -0.4], IN_OUT)],
    "body": [(0, [16, 0, 0]), (1.4, [14, 30, 4], OUTWARD), (3, [18, -10, -4], INWARD), (4.6, [16, -34, -6], OUTWARD),
             (6.5, [12, -28, -4]), (11, [4, -8, -1], IN_OUT)],
    "right_arm": [(0, [40, 10, 24]), (1.4, [30, 40, 62], OUTWARD), (3, [-58, 24, 40], INWARD), (4.4, [-50, -50, 10], OUTWARD),
                  (6, [-40, -60, 8]), (11, [-24, -20, 8], IN_OUT)],
    "right_forearm": [(0, [-30, 0, 0]), (1.6, [-58, 0, 0], OUTWARD), (3, [-10, 0, -60], INWARD), (4.2, [-4, 0, -40], OUTWARD),
                      (6, [-18, 0, -12], IN_OUT), (11, [-28, 0, 0], IN_OUT)],
    "left_arm": [(0, [34, 0, -30]), (1.4, [-52, -10, -20], OUTWARD), (3, [-10, 0, -46], INWARD), (4.6, [44, 0, -52], OUTWARD),
                 (6.5, [34, 0, -40]), (11, [4, 0, -10], IN_OUT)],
    "left_forearm": [(0, [-30, 0, 0]), (1.4, [-60, 0, 0], OUTWARD), (4.6, [-34, 0, 0], IN_OUT), (11, [-24, 0, 0], IN_OUT)],
    "right_foot": [(0, [-2.2, 1.6, -5.5]), (1.4, [-2.6, 1.4, -3]), (3, [-2.8, 0, -8], INWARD), (6.5, [-2.8, 0, -8]),
                   (8.6, [-2.5, 0.9, -4], OUTWARD), (11, [-2.1, 0, -0.6], INWARD)],
    "left_foot": [(0, [2, 0.6, 9.4]), (1.6, [2.2, 0.3, 8.4]), (3, [2.6, 0.3, 8.6]), (6.8, [2.6, 0, 8]), (9, [2.3, 0.8, 3.4], OUTWARD),
                  (11, [2, 0, 0.8], INWARD)],
    "eyes": {
        # Level: held out to the right, and across to the left at the height of the chest.
        "right": [(0, [0.58, -0.42, -0.76, 34, 72, -20]), (1.4, [0.5, -0.38, -0.78, 80, 30, -26], OUTWARD),
                  (3, [0.2, -0.3, -0.84, -46, 42, -4], INWARD), (4.4, [-0.2, -0.31, -0.84, -90, 20, 14], OUTWARD),
                  (6.5, [-0.18, -0.34, -0.84, -88, 20, 14]), (11, None, IN_OUT)],
    },
}

# Out of the ball, with the left knee all but on the ground: the point goes up and forward from the hip.
CLIPS["roll_hit"] = {
    "length": 10, "contact": 3, "layer": "full", "blend": 2.5,
    "root": [(0, [4, 22, 0, 0, 4.6, 1]), (1.6, [6, 30, 0, 0, 4.6, 0.4], OUTWARD), (3, [12, -20, 0, 0, 5, -3.4], INWARD),
             (4.4, [14, -26, 0, 0, 4.6, -3.8], OUTWARD), (6, [8, -18, 0, 0, 3.2, -2.4], IN_OUT), (10, [0, -6, 0, 0, 0.5, -0.4], IN_OUT)],
    "body": [(0, [34, 18, 0]), (1.6, [28, 26, 2], OUTWARD), (3, [14, -16, -2], INWARD), (4.4, [12, -22, -3], OUTWARD),
             (6, [8, -14, -2], IN_OUT), (10, [3, -4, 0], IN_OUT)],
    "right_arm": [(0, [-20, 10, 20]), (1.6, [34, 6, 18], OUTWARD), (3, [-50, 40, 4], INWARD), (4.4, [-58, 44, 4], OUTWARD),
                  (6, [-46, 8, 6], IN_OUT), (10, [-22, 0, 6], IN_OUT)],
    "right_forearm": [(0, [-90, 0, 0]), (1.8, [-84, 0, 0], OUTWARD), (3, [-6, 0, 0], INWARD), (4.4, [0, 0, 0], OUTWARD),
                      (6, [-22, 0, 0], IN_OUT), (10, [-26, 0, 0], IN_OUT)],
    "left_arm": [(0, [-60, -8, -14]), (1.6, [-64, -10, -18], OUTWARD), (3, [24, 0, -44], INWARD), (4.6, [34, 0, -48], OUTWARD),
                 (10, [2, 0, -8], IN_OUT)],
    "left_forearm": [(0, [-70, 0, 0]), (1.6, [-50, 0, 0], OUTWARD), (4.6, [-34, 0, 0], IN_OUT), (10, [-20, 0, 0], IN_OUT)],
    "right_foot": [(0, [-2.4, 0, -4]), (1.6, [-2.5, 0.8, -5.6]), (3, [-2.7, 0, -8.4], INWARD), (6, [-2.7, 0, -8.4]),
                   (8, [-2.4, 0.8, -4], OUTWARD), (10, [-2, 0, -0.6], INWARD)],
    "left_foot": [(0, [2.4, 0, 6.4]), (2, [2.4, 0, 6.8]), (3, [2.6, 0.3, 7.4], OUTWARD), (6.4, [2.6, 0, 7.4]), (8.4, [2.2, 0.8, 3], OUTWARD),
                  (10, [1.9, 0, 0.6], INWARD)],
    # As it goes on from any roll, the leg behind comes round over the floor.
    "by_hand": {"root": [(1.6, [6, 30, 0, 0, 3.7, 0.4], OUTWARD)], "left_shin": [(2, [108, 0, 0]), (2.25, [95.4, 0, 0])]},
    "eyes": {
        # From the hip up and forward, with the point ahead.
        "right": [(0, [0.56, -0.54, -0.66, 30, 58, -10]), (1.6, [0.6, -0.5, -0.62, 44, 56, -20], OUTWARD),
                  (3, [0.2, -0.32, -0.96, -30, 42, -4], INWARD), (4.4, [0.16, -0.25, -1.02, -30, 44, -4], OUTWARD),
                  (6, [0.26, -0.36, -0.9, -14, 54, -4], IN_OUT), (10, None, IN_OUT)],
    },
}

# Down on the floor behind the front foot, leaning back on the free hand. It lasts for as long as the feet say.
CLIPS["slide"] = {
    "length": 12, "loop_from": 4, "layer": "full",
    "root": [(0, [-22, 8, 0, 0, -0.3, 0]), (4, [-52, 14, 0, 0, 8.3, 0], IN_OUT),
             (8, [-51, 13, 0, 0, 8.3, 0], IN_OUT), (12, [-52, 14, 0, 0, 8.3, 0], IN_OUT)],
    "body": [(0, [6, -10, 0]), (3, [4, -24, 0], OUTWARD), (4, [4, -24, 0]), (8, [6, -23, 0], IN_OUT), (12, [4, -24, 0], IN_OUT)],
    "right_arm": [(0, [-20, 0, 10]), (3, [-14, 6, 16], OUTWARD), (4, [-14, 6, 16]), (8, [-11, 6, 17], IN_OUT), (12, [-14, 6, 16], IN_OUT)],
    "right_forearm": [(0, [-30, 0, 0]), (3, [-46, 0, 0], OUTWARD), (12, [-46, 0, 0])],
    "left_arm": [(0, [20, 0, -20]), (3, [81, 0, -30], OUTWARD), (4, [81, 0, -30]), (8, [79, 0, -31], IN_OUT), (12, [81, 0, -30], IN_OUT)],
    "left_forearm": [(0, [-30, 0, 0]), (3, [-28, 0, 0], OUTWARD), (12, [-28, 0, 0])],
    "right_leg": [(0, [-76, 0, 3]), (2, [-82, 0, 4]), (4, [-42, 0, 4], IN_OUT), (8, [-43, 0, 4], IN_OUT), (12, [-42, 0, 4], IN_OUT)],
    "right_shin": [(0, [90, 0, 0]), (2, [104, 0, 0]), (4, [32, 0, 0], IN_OUT), (12, [32, 0, 0])],
    "left_leg": [(0, [-88, 0, -4]), (2, [-85, 0, -6]), (4, [-60, 0, -8], IN_OUT), (12, [-60, 0, -8])],
    "left_shin": [(0, [128, 0, 0]), (2, [128, 0, 0]), (4, [104, 0, 0], IN_OUT), (12, [104, 0, 0])],
    # The weapon low, out of the way of what comes.
    "right_item": [(0, [0, 0, 0]), (3, [84, -24, 0], OUTWARD), (12, [84, -24, 0])],
    "eyes": {
        "right_arm": [(0, [0, 0, 0, 0, 0, 0]), (3, [4, 0, 6, 0.6, -1.6, 0], OUTWARD), (12, [4, 0, 6, 0.6, -1.6, 0])],
        "item": [(0, [0, 0, 0]), (3, [-8, 0, 0], OUTWARD), (12, [-8, 0, 0])],
    },
}

# The hips come up over the feet before the legs straighten.
CLIPS["slide_up"] = {
    "length": 5, "layer": "full",
    "root": [(0, [-50, 14, 0, 0, 7.8, 0]), (2, [-26, 8, 0, 0, 3.8, 0]), (3.5, [-10, 3, 0, 0, 1.4, 0]), (5, [-2, 0, 0, 0, 0.3, 0], IN_OUT)],
    "body": [(0, [4, -24, 0]), (2, [12, -12, 0], IN_OUT), (5, [3, 0, 0], IN_OUT)],
    "right_arm": [(0, [-14, 6, 16]), (5, [-8, 0, 4], IN_OUT)],
    "right_forearm": [(0, [-46, 0, 0]), (5, [-14, 0, 0], IN_OUT)],
    "left_arm": [(0, [81, 0, -30]), (2, [44, 0, -22], IN_OUT), (5, [4, 0, -5], IN_OUT)],
    "left_forearm": [(0, [-28, 0, 0]), (5, [-14, 0, 0], IN_OUT)],
    "right_leg": [(0, [-42, 0, 4]), (2, [-58, 0, 3], OUTWARD), (5, [-12, 0, 1], IN_OUT)],
    "right_shin": [(0, [32, 0, 0]), (2, [92, 0, 0], OUTWARD), (5, [20, 0, 0], IN_OUT)],
    "left_leg": [(0, [-60, 0, -8]), (2, [-40, 0, -5], IN_OUT), (3.5, [-30, 0, -3]), (5, [-10, 0, -1], IN_OUT)],
    "left_shin": [(0, [104, 0, 0]), (2, [108, 0, 0], IN_OUT), (3.5, [76, 0, 0]), (5, [22, 0, 0], IN_OUT)],
    "right_item": [(0, [84, -24, 0]), (5, [0, 0, 0], IN_OUT)],
}

# Flat on the back, for what is not even a block high.
CLIPS["slide_low"] = {
    "length": 12, "loop_from": 4, "layer": "full",
    "root": [(0, [-80, 6, 0, 0, 9.6, 0]), (8, [-79, 6, 0, 0, 9.6, 0], IN_OUT), (12, [-80, 6, 0, 0, 9.6, 0], IN_OUT)],
    "body": [(0, [6, -6, 0]), (12, [6, -6, 0])],
    "head": [(0, [-12, 0, 0]), (12, [-12, 0, 0])],
    "right_arm": [(0, [8, 0, 10]), (12, [8, 0, 10])],
    "right_forearm": [(0, [-18, 0, 0]), (12, [-18, 0, 0])],
    "left_arm": [(0, [16, 0, -24]), (12, [16, 0, -24])],
    "left_forearm": [(0, [-14, 0, 0]), (12, [-14, 0, 0])],
    "right_leg": [(0, [-10, 0, 4]), (12, [-10, 0, 4])],
    "right_shin": [(0, [8, 0, 0]), (12, [8, 0, 0])],
    "left_leg": [(0, [-22, 0, -4]), (12, [-22, 0, -4])],
    "left_shin": [(0, [40, 0, 0]), (12, [40, 0, 0])],
    "right_item": [(0, [70, -10, 0]), (12, [70, -10, 0])],
    "eyes": {
        "right_arm": [(0, [4, 0, 6, 0.6, -1.6, 0]), (12, [4, 0, 6, 0.6, -1.6, 0])],
        "item": [(0, [-8, 0, 0]), (12, [-8, 0, 0])],
    },
}


def sooner(value):
    """The strike of the dash a tick before: from down on the floor there is less of it to gather."""
    at = lambda t: t * 2 / 3 if t <= 3 else t - 1
    if isinstance(value, dict):
        return {k: sooner(v) if k == "eyes" else [(at(key[0]), *key[1:]) for key in v] if isinstance(v, list) else v
                for k, v in value.items()}
    return value


# Sitting up out of the slide, level and all the way round.
CLIPS["slide_hit"] = dict(sooner(CLIPS["dash_hit"]), length=10, contact=2, blend=1)
# With less time to fold the knees, the hips go less far down.
CLIPS["slide_hit"]["root"] = [(k[0], [*k[1][:4], k[1][4] - 1 * (k[0] <= 2), k[1][5]], *k[2:]) for k in CLIPS["slide_hit"]["root"]]

# From low behind the right hip and up through the middle: the knees give first, and the whole body goes up with the blade.
CLIPS["launch"] = {
    "length": 13, "contact": 4, "layer": "full",
    "root": [(0, [4, 10, 0, 0, 1.6, 0]), (2, [14, 30, 0, 0, 4.6, 0.6], OUTWARD), (4, [2, -8, 0, 0, 1.6, -2.6], INWARD),
             (5.6, [-8, -20, 0, 0, 0.6, -2.8], OUTWARD), (8, [-5, -14, 0, 0, 0.8, -2.2]), (13, [0, -4, 0, 0, 0.3, -0.2], IN_OUT)],
    "body": [(0, [6, 8, 0]), (2, [26, 26, 6], OUTWARD), (4, [2, -8, -2], INWARD), (5.6, [-16, -20, -6], OUTWARD),
             (8, [-11, -15, -4]), (13, [0, -3, 0], IN_OUT)],
    "right_arm": [(0, [-30, 20, 14]), (2, [34, 24, 30], OUTWARD), (4, [-84, 6, 12], INWARD), (5.4, [-158, -14, 6], OUTWARD),
                  (8, [-150, -16, 6]), (13, [-28, -4, 6], IN_OUT)],
    "right_forearm": [(0, [-50, 0, 0]), (2, [-22, 0, 0], OUTWARD), (4, [-14, 0, -10], INWARD), (5.4, [-6, 0, 0], OUTWARD),
                      (8, [-20, 0, 0], IN_OUT), (13, [-26, 0, 0], IN_OUT)],
    "left_arm": [(0, [-20, 0, -12]), (2, [-56, -10, -16], OUTWARD), (4, [14, 0, -36], INWARD), (5.8, [40, 0, -46], OUTWARD),
                 (8, [32, 0, -38]), (13, [2, 0, -8], IN_OUT)],
    "left_forearm": [(0, [-30, 0, 0]), (2, [-60, 0, 0], OUTWARD), (5.8, [-30, 0, 0], IN_OUT), (13, [-18, 0, 0], IN_OUT)],
    "right_foot": [(0, [-2.2, 0, 1]), (1.4, [-2.6, 0, 2.4]), (2.8, [-2.7, 1.4, -1.5]), (4, [-2.8, 0, -5.4], INWARD), (8.5, [-2.8, 0, -5.4]),
                   (10.6, [-2.4, 0.8, -2.6], OUTWARD), (13, [-2, 0, -0.4], INWARD)],
    "left_foot": [(0, [2.2, 0, 0]), (2, [2.5, 0, 0]), (4, [2.6, 0.2, 4.6]), (5, [2.6, 0, 5.2], OUTWARD), (9, [2.6, 0, 5.2]),
                  (11, [2.2, 0.7, 2.4], OUTWARD), (13, [1.9, 0, 0.4], INWARD)],
    "eyes": {
        # From low on the right, up across the middle and over the head.
        "right": [(0, [0.58, -0.44, -0.74, 34, 60, -20]), (1.8, [0.56, -0.6, -0.72, 40, -8, -40], OUTWARD),
                  (2.2, [0.55, -0.6, -0.74, 38, -6, -40]), (4, [0.26, -0.36, -0.9, -16, 40, -24], INWARD),
                  (5.4, [0.14, -0.08, -0.86, -40, 86, -30], OUTWARD), (8, [0.16, -0.1, -0.84, -36, 84, -30]), (13, None, IN_OUT)],
    },
}

# In the air the knees are up and the hips turn alone: from right to left, level, and the legs go the other way.
CLIPS["air_slash_1"] = {
    "length": 7, "contact": 3, "layer": "full",
    "root": [(0, [6, 12, 0, 0, 0, 0]), (1.4, [4, 34, 0, 0, -0.6, 0], OUTWARD), (3, [12, -14, 0, 0, -0.6, 0], INWARD),
             (4.4, [12, -34, 0, 0, -0.4, 0], OUTWARD), (7, [6, -26, 0, 0, 0, 0], IN_OUT)],
    "body": [(0, [6, 6, 0]), (1.4, [0, 26, 5], OUTWARD), (3, [16, -8, -4], INWARD), (4.4, [20, -28, -7], OUTWARD),
             (7, [10, -20, -4], IN_OUT)],
    "right_arm": [(0, [-60, 20, 20]), (1.4, [-88, 50, 52], OUTWARD), (3, [-66, 12, 34], INWARD), (4.2, [-44, -46, 12], OUTWARD),
                  (5.4, [-38, -58, 8]), (7, [-34, -52, 6], IN_OUT)],
    "right_forearm": [(0, [-60, 0, 0]), (1.6, [-84, 0, 0], OUTWARD), (3, [-14, 0, -40], INWARD), (4.2, [-4, 0, -26], OUTWARD),
                      (7, [-32, 0, 0], IN_OUT)],
    "left_arm": [(0, [-30, 0, -20]), (1.4, [-66, -14, -24], OUTWARD), (3, [-4, 0, -52], INWARD), (4.4, [40, 0, -58], OUTWARD),
                 (7, [24, 0, -36], IN_OUT)],
    "left_forearm": [(0, [-30, 0, 0]), (1.4, [-56, 0, 0], OUTWARD), (4.4, [-34, 0, 0], IN_OUT), (7, [-36, 0, 0], IN_OUT)],
    "right_leg": [(0, [-30, 0, 3]), (1.6, [-74, 0, 6], OUTWARD), (3, [-46, 0, 6], INWARD), (4.6, [-22, 0, 6], OUTWARD), (7, [-34, 0, 4], IN_OUT)],
    "right_shin": [(0, [44, 0, 0]), (1.6, [92, 0, 0], OUTWARD), (3, [66, 0, 0], INWARD), (4.6, [48, 0, 0], OUTWARD), (7, [54, 0, 0], IN_OUT)],
    "left_leg": [(0, [0, 0, -3]), (1.6, [14, 0, -6], OUTWARD), (3, [-20, 0, -8], INWARD), (4.6, [-50, 0, -8], OUTWARD), (7, [-34, 0, -5], IN_OUT)],
    "left_shin": [(0, [40, 0, 0]), (1.6, [62, 0, 0], OUTWARD), (4.6, [78, 0, 0], IN_OUT), (7, [62, 0, 0], IN_OUT)],
    "eyes": {
        # Level, a little downwards, to the left.
        "right": [(0, [0.58, -0.42, -0.76, 34, 72, -20]), (1.4, [0.52, -0.3, -0.78, 62, 48, -28], OUTWARD),
                  (1.7, [0.52, -0.3, -0.78, 62, 48, -28]), (3, [0.22, -0.29, -0.84, -44, 44, -4], INWARD),
                  (4.2, [-0.16, -0.36, -0.84, -86, 18, 14], OUTWARD), (5.4, [-0.2, -0.4, -0.82, -88, 14, 16]),
                  (7, [-0.2, -0.4, -0.8, -84, 26, 14], IN_OUT)],
    },
}

# From an edge, with one hand: wide and flat, from the wall outwards. The other hand is the feet's and stays on the edge.
CLIPS["wall_hit"] = {
    "length": 9, "contact": 3, "layer": "full",
    "root": [(0, [-4, 6, 2]), (1.4, [-4, -10, 2], OUTWARD), (3, [-6, 16, 3, 0, -1, 0], INWARD), (4.6, [-6, 26, 3, 0, -1, 0], OUTWARD), (9, [-4, 8, 2], IN_OUT)],
    "body": [(0, [2, 6, 0]), (1.4, [4, -20, 2], OUTWARD), (3, [2, 26, -2], INWARD), (4.6, [0, 40, -4], OUTWARD), (9, [2, 6, 0], IN_OUT)],
    "right_arm": [(0, [-20, 0, 18]), (1.4, [-52, -58, 0], OUTWARD), (3, [-46, 30, 52], INWARD), (4.4, [-40, 60, 74], OUTWARD), (6, [-30, 50, 60]), (9, [8, 0, 18], IN_OUT)],
    "right_forearm": [(0, [-40, 0, 0]), (1.6, [-74, 0, 0], OUTWARD), (3, [-36, 0, -11], INWARD), (4.4, [-12, 0, 0], OUTWARD), (9, [-26, 0, 0], IN_OUT)],
    "left_arm": [(0, [-89, -10, -2]), (9, [-89, -10, -2])],
    "left_forearm": [(0, [-60, 0, 0]), (9, [-60, 0, 0])],
    "right_leg": [(0, [6, 0, 3]), (3, [8, 0, 6], IN_OUT), (9, [6, 0, 3], IN_OUT)],
    "right_shin": [(0, [20, 0, 0]), (9, [20, 0, 0])],
    "left_leg": [(0, [-6, 0, -3]), (3, [-10, 0, -6], IN_OUT), (9, [-6, 0, -3], IN_OUT)],
    "left_shin": [(0, [36, 0, 0]), (3, [44, 0, 0], IN_OUT), (9, [36, 0, 0], IN_OUT)],
    "eyes": {
        # From the left to the right, level.
        "right": [(0, [-0.1, -0.42, -0.8, -70, 26, 10]), (1.4, [-0.24, -0.36, -0.8, -90, 14, 10], OUTWARD), (1.7, [-0.24, -0.36, -0.8, -90, 14, 10]),
                  (3, [0.16, -0.3, -0.84, -30, 44, -4], INWARD), (4.2, [0.44, -0.3, -0.84, 58, 40, -20], OUTWARD),
                  (5.6, [0.5, -0.3, -0.82, 66, 42, -20]), (9, [0.56, -0.42, -0.76, 40, 66, -20], IN_OUT)],
    },
}

# And back, rising to the right.
CLIPS["air_slash_2"] = {
    "length": 8, "contact": 3, "layer": "full",
    "root": [(0, [6, -26, 0, 0, 0, 0]), (1.4, [10, -38, 0, 0, -0.4, 0], OUTWARD), (3, [6, 10, 0, 0, -0.8, 0], INWARD),
             (4.4, [0, 34, 0, 0, -1, 0], OUTWARD), (8, [2, 16, 0, 0, 0, 0], IN_OUT)],
    "body": [(0, [10, -20, -4]), (1.4, [20, -32, -8], OUTWARD), (3, [6, 0, 0], INWARD), (4.4, [-8, 28, 8], OUTWARD),
             (8, [-2, 14, 3], IN_OUT)],
    "right_arm": [(0, [-34, -52, 6]), (1.4, [-34, -76, 0], OUTWARD), (3, [-48, -2, 14], INWARD), (4.2, [-62, 58, 18], OUTWARD),
                  (5.6, [-66, 72, 18]), (8, [-60, 46, 16], IN_OUT)],
    "right_forearm": [(0, [-32, 0, 0]), (1.6, [-62, 0, 0], OUTWARD), (3, [-18, 0, -22], INWARD), (4.2, [-2, 0, -8], OUTWARD),
                      (8, [-48, 0, 0], IN_OUT)],
    "left_arm": [(0, [24, 0, -36]), (1.4, [30, 0, -22], OUTWARD), (3, [-30, 0, -46], INWARD), (4.4, [-58, 0, -60], OUTWARD),
                 (8, [-34, 0, -30], IN_OUT)],
    "left_forearm": [(0, [-36, 0, 0]), (1.4, [-54, 0, 0], OUTWARD), (4.4, [-26, 0, 0], IN_OUT), (8, [-40, 0, 0], IN_OUT)],
    "right_leg": [(0, [-34, 0, 4]), (1.6, [-16, 0, 6], OUTWARD), (3, [-52, 0, 7], INWARD), (4.6, [-84, 0, 7], OUTWARD), (8, [-40, 0, 4], IN_OUT)],
    "right_shin": [(0, [54, 0, 0]), (1.6, [50, 0, 0], OUTWARD), (4.6, [98, 0, 0], IN_OUT), (8, [50, 0, 0], IN_OUT)],
    "left_leg": [(0, [-34, 0, -5]), (1.6, [-58, 0, -7], OUTWARD), (3, [-22, 0, -7], INWARD), (4.6, [12, 0, -6], OUTWARD), (8, [2, 0, -4], IN_OUT)],
    "left_shin": [(0, [62, 0, 0]), (1.6, [84, 0, 0], OUTWARD), (4.6, [44, 0, 0], IN_OUT), (8, [44, 0, 0], IN_OUT)],
    "eyes": {
        "right": [(0, [-0.2, -0.4, -0.8, -84, 26, 14]), (1.4, [-0.24, -0.42, -0.8, -90, 12, 16], OUTWARD),
                  (1.7, [-0.24, -0.42, -0.8, -90, 12, 16]), (3, [0.16, -0.34, -0.84, -36, 50, -4], INWARD),
                  (4.2, [0.42, -0.22, -0.84, 58, 48, -26], OUTWARD), (5.6, [0.48, -0.2, -0.82, 66, 50, -26]),
                  (8, [0.5, -0.28, -0.8, 58, 58, -28], IN_OUT)],
    },
}

# The blade over the head and the heels behind, and everything comes down at once.
CLIPS["slam"] = {
    "length": 12, "contact": 4, "layer": "full",
    "root": [(0, [0, 8, 0, 0, 0, 0]), (2.2, [-14, 6, 0, 0, -1, 0], OUTWARD), (4, [20, -4, 0, 0, 0, 0], INWARD),
             (5.4, [28, -6, 0, 0, 0.6, 0], OUTWARD), (8, [20, -4, 0, 0, 0.6, 0]), (12, [2, 0, 0, 0, 0.2, 0], IN_OUT)],
    "body": [(0, [-4, 10, 2]), (2.2, [-24, 8, 2], OUTWARD), (4, [22, -4, -2], INWARD), (5.6, [34, -8, -3], OUTWARD),
             (8, [27, -6, -2]), (12, [3, 0, 0], IN_OUT)],
    "right_arm": [(0, [-88, 36, 18]), (2.4, [-168, 8, 12], IN_OUT), (4, [-78, -4, 6], INWARD), (5.4, [-30, -10, 2], OUTWARD),
                  (8, [-36, -10, 3]), (12, [-24, 0, 5], IN_OUT)],
    "right_forearm": [(0, [-52, 0, 0]), (2.6, [-80, 0, 0], OUTWARD), (4, [-12, 0, 0], INWARD), (5.4, [0, 0, 0], OUTWARD),
                      (12, [-14, 0, 0], IN_OUT)],
    "left_arm": [(0, [-50, 0, -22]), (2.2, [-108, -10, -14], OUTWARD), (4, [-40, 0, -34], INWARD), (5.6, [40, 0, -46], OUTWARD),
                 (8, [30, 0, -38]), (12, [2, 0, -6], IN_OUT)],
    "left_forearm": [(0, [-44, 0, 0]), (2.2, [-40, 0, 0], OUTWARD), (5.6, [-40, 0, 0]), (12, [-14, 0, 0], IN_OUT)],
    "right_leg": [(0, [-20, 0, 3]), (2.2, [26, 0, 4], OUTWARD), (4, [-54, 0, 4], INWARD), (5.4, [-66, 0, 4], OUTWARD), (8, [-52, 0, 4]),
                  (12, [-6, 0, 2], IN_OUT)],
    "right_shin": [(0, [50, 0, 0]), (2.2, [96, 0, 0], OUTWARD), (4, [56, 0, 0], INWARD), (5.4, [54, 0, 0]), (8, [52, 0, 0]), (12, [8, 0, 0], IN_OUT)],
    "left_leg": [(0, [-10, 0, -3]), (2.2, [34, 0, -5], OUTWARD), (4, [-16, 0, -5], INWARD), (5.4, [-6, 0, -5], OUTWARD), (8, [-6, 0, -5]),
                 (12, [-2, 0, -2], IN_OUT)],
    "left_shin": [(0, [50, 0, 0]), (2.2, [88, 0, 0], OUTWARD), (4, [30, 0, 0], INWARD), (5.4, [38, 0, 0]), (8, [34, 0, 0]), (12, [6, 0, 0], IN_OUT)],
    "eyes": {
        # Over the head, and down through the middle.
        "right": [(0, [0.5, -0.26, -0.8, 58, 56, -28]), (2.2, [0.34, -0.08, -0.82, 18, 84, -20], OUTWARD),
                  (2.7, [0.34, -0.07, -0.82, 18, 84, -20]), (4, [0.17, -0.21, -0.86, -28, 48, -4], INWARD),
                  (5.4, [-0.08, -0.41, -0.86, -66, 6, 12], OUTWARD), (8, [-0.08, -0.4, -0.86, -68, 10, 12], IN_OUT), (12, None, IN_OUT)],
    },
}

if __name__ == "__main__":
    for clip in sys.argv[1:] or CLIPS:
        write(clip, CLIPS[clip])
