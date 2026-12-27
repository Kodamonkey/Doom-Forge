"""Writes the clips of the twin blades branch: two daggers, each hand with a cut of its own.

    python tools/twin_blades_clips.py [name ...]

Same units as player_clips.py, which writes the files and plants the feet. A cut is an arc about the shoulder, so the keys
say where each hand is as seen from its own shoulder: degrees to the right of straight ahead, degrees up, and how
stretched the arm is, up to 1. The blades are given as how far they point from there, in the same degrees; the forearm turns
and the wrist bends to get as near as they can. In a cut towards the outside the blade lags the other way: "front" at -1, and
after it how much it keeps upwards, if not 0.5. An elbow keeps to
the side given in "elbow", out, down and back: it has to be another one where the hand goes right across the chest. In first person ("eyes") the keys say where the hand is
on the way from the eyes (x right, y up, z towards the player, in blocks) and where the blade points; the forearm comes from
an elbow out of view. The arms of both views are worked out from there every half tick, and every quarter where they are quick.
"""
import math
import sys

from arms_clips import SHOULDER, UPPER, FORE, add, angles, arm, cross, dot, times, turned_back, unit
from player_clips import INWARD, IN_OUT, OUTWARD, apply, matrix, sample, undo, write

CLIPS = {}
STEP = 0.5
# Degrees that a joint may stray from its way between two keys.
STRAY = 3
REACH = UPPER + FORE - 0.1

# First person, as FirstPersonCombat draws it with no clip, in blocks from the eyes: the point that the arm turns about, the
# arm of ItemInHandRenderer.renderPlayerArm, a weapon held as minecraft:item/handheld, and the grip of that weapon. The fist is
# the place on the arm where the grip belongs; without a clip the weapon is held halfway up the forearm.
HAND = (0.56, -0.52, -0.72)
PIXEL = 1 / 16
GRIP = (0.07, -0.14, -0.055)
FIST = (0.16, -0.01, -0.315)
# How far the wrist bends, seen from outside, and how much the front of the forearm keeps to the outside whatever the blade
# does: without that it would roll halfway round in the moment in which the blade passes along the arm.
WRIST = 62
OUTSIDE = 0.8


def ahead(right, up):
    """The way this many degrees to the right and up, in model space."""
    a, b = math.radians(right), math.radians(up)
    return [-math.sin(a) * math.cos(b), -math.sin(b), -math.cos(a) * math.cos(b)]


def shoulder(root, body, side):
    torso = times(matrix(*root[:3]), matrix(*body[:3]))
    at = add(apply(torso, [SHOULDER[0] * side, SHOULDER[1] - 12, 0]), [0, 12, 0])
    return torso, add(at, (list(root[3:]) + [0, 0, 0])[:3])


def body_arm(clip, side, tick, near):
    """Upper arm, forearm and wrist."""
    root, body = sample(clip["root"], tick), sample(clip["body"], tick)
    name = "right" if side < 0 else "left"
    right, up, stretch = sample(clip[name + "_hand"], tick)
    torso, at = shoulder(root, body, side)
    hand = add(at, ahead(right, up), stretch * REACH)
    elbow = sample(clip.get(name + "_elbow", [(0, [1, 0.5, 0.5])]), tick)
    elbow = apply(torso, [elbow[0] * side, elbow[1], elbow[2]])
    aside, over = sample(clip[name + "_blade"], tick)
    blade = ahead(right + aside, up + over)
    aside, *lift = sample(clip.get(name + "_front", [(0, [1])]), tick)
    out = [c * aside for c in ahead(right - 90 * side, 0)]
    out[1] -= lift[0] if lift else 0.5
    upper, fore = arm(root, body, hand, add(blade, out, OUTSIDE), side, elbow, near, True)
    way = unit(undo(times(times(torso, matrix(*upper)), matrix(*fore)), blade))
    return upper, fore, angles(bent(HELD_REST, way), near[2])


# Out of the front of the forearm the weapon already leans this much towards the hand.
LEAN = math.radians(10)
HELD_REST = [0, math.sin(LEAN), -math.cos(LEAN)]


def bent(rest, way):
    """The shortest turn that takes one direction to another, as far as the wrist goes."""
    axis = cross(rest, way)
    long = math.sqrt(dot(axis, axis))
    if long < 1e-6:
        return matrix(0, 0, 0)
    turn = min(math.atan2(long, dot(rest, way)), math.radians(WRIST))
    x, y, z = unit(axis)
    c, s, k = math.cos(turn), math.sin(turn), 1 - math.cos(turn)
    return ((c + x * x * k, x * y * k - z * s, x * z * k + y * s), (y * x * k + z * s, c + y * y * k, y * z * k - x * s),
            (z * x * k - y * s, z * y * k + x * s, c + z * z * k))


def turned(x=0, y=0, z=0):
    return matrix(x, y, z)


ARM_TURN = times(times(times(turned(y=45), turned(z=120)), turned(x=200)), times(turned(y=-135), turned(z=math.degrees(0.1))))
FOREARM_REST = apply(ARM_TURN, [0, 1, 0])
ITEM_TURN = times(turned(y=-90), turned(z=25))
BLADE_REST = apply(ITEM_TURN, unit([1, 1, 0]))
FLAT_REST = apply(ITEM_TURN, [0, 0, 1])


def basis(along, side):
    y = unit(along)
    x = unit(add(side, y, -dot(side, y)))
    return turned_back((x, y, cross(x, y)))


def eye_hand(keys, tick, near):
    """The arm and the weapon in first person, written for a right hand."""
    x, y, z, right, up, flat = sample(keys, tick)
    fist = [x, y, z]
    elbow = [0.75 + 0.5 * (x - 0.6), -1.15 + 0.3 * (y + 0.5), 0.05]
    turn = times(basis(add(fist, elbow, -1), [0, -1, -0.4]), turned_back(basis(FOREARM_REST, [0.02, -1, 0])))
    way = ahead(right, up)
    blade = unit([-way[0], -way[1], way[2]])
    # The flat side looks at the player, turned about the blade by "flat" degrees.
    side = unit(add([0.12, 0, 1], blade, -dot([0.12, 0, 1], blade)))
    a = math.radians(flat)
    side = add([c * math.cos(a) for c in side], cross(blade, side), math.sin(a))
    held = times(turned_back(turn), times(basis(blade, side), turned_back(basis(BLADE_REST, FLAT_REST))))
    arms = add(add(fist, apply(turn, FIST), -1), HAND, -1)
    item = add(FIST, apply(held, GRIP), -1)
    return (angles(turn, near[0][:3]) + [c / PIXEL for c in arms], angles(held, near[1][:3]) + [c / PIXEL for c in item])


def eye_tracks(keys, ticks):
    """A key with None instead of a place is the hand as it is without a clip."""
    arms, items, near, still = [], [], [[0] * 6, [0] * 6], [0] * 6
    held = [k for k in keys if k[1]]
    for t in ticks:
        if t <= held[-1][0]:
            near = eye_hand(held, t, near)
            shown = near
        else:
            share = sample([(held[-1][0], [1])] + [(k[0], [0], *k[2:]) for k in keys if not k[1]], t)[0]
            shown = [[c * share for c in pose] for pose in near]
        arms.append((t, shown[0]))
        items.append((t, shown[1]))
    return rewritten(arms, [0, 0, 0]), rewritten(items, [0, 0, 0])


def rewritten(track, rest):
    """
    The same turns with angles near those of an arm at rest, wherever following the ones before has wound them up: a clip that
    fades out or is cut lets go of its angles one by one, and the arm would spin. Both ways are written, one right after the other.
    """
    out = []
    for t, pose in track:
        turn = matrix(*pose[:3])
        near = angles(turn, out[-1][1][:3] if out else rest)
        plain = angles(turn, rest)
        if out and max(abs(a - b) for a, b in zip(near, plain)) > 170:
            out.append((t - 0.01, near + list(pose[3:])))
            near = plain
        out.append((t, near + list(pose[3:])))
    return out


def middle(a, b):
    return [(p + q) / 2 for p, q in zip(a, b)]


def apart(a, b):
    """Degrees between two turns."""
    same = sum(a[i][j] * b[i][j] for i in range(3) for j in range(3))
    return math.degrees(math.acos(max(-1, min(1, (same - 1) / 2))))


def solve(clip):
    """Turns the hands of a clip into the tracks that player_clips.py writes."""
    out = {k: v for k, v in clip.items() if not k.endswith(("_hand", "_blade", "_elbow", "_front")) and k != "eyes"}
    ticks = [i * STEP for i in range(int(clip["length"] / STEP) + 1)]
    for side, name in ((-1, "right"), (1, "left")):
        near, tracks = [[-40, 0, 0], [-40, 0, 0], [0, 0, 0]], ([], [], [])
        for t in ticks:
            pose = body_arm(clip, side, t, near)
            # Between two keys the angles go in a straight line: where that is not the way of the hand, a key in the middle.
            half = body_arm(clip, side, t - STEP / 2, near)
            if t and any(apart(matrix(*middle(a, b)), matrix(*c)) > STRAY for a, b, c in zip(near, pose, half)):
                for track, angle in zip(tracks, half):
                    track.append((t - STEP / 2, angle))
                pose = body_arm(clip, side, t, half)
            near = pose
            for track, angle in zip(tracks, pose):
                track.append((t, angle))
        out[name + "_arm"], out[name + "_forearm"] = (rewritten(track, [-40, 0, 0]) for track in tracks[:2])
        out[name + "_item"] = rewritten(tracks[2], [0, 0, 0])
    out["eyes"] = {}
    out["eyes"]["right_arm"], out["eyes"]["item"] = eye_tracks(clip["eyes"]["right"], ticks)
    out["eyes"]["left_arm"], out["eyes"]["left_item"] = eye_tracks(clip["eyes"]["left"], ticks)
    return out


# Where the raised guard with daggers leaves the fists in first person.
GUARD_EYES = [0.34, -0.52, -0.86, -16, 78, 0]

# The left blade opens and the right one follows it round from behind the hip: what flies off is the sum of both.
CLIPS["wind_blade"] = {
    "length": 12, "contact": 5, "layer": "full", "blend": 1.5,
    "root": [(0, [6, 6, 0, 0, 2.4, -0.2]), (2.6, [4, 42, 0, -0.6, 5.2, 2.2], OUTWARD), (3.4, [5, 38, 0, -0.5, 5.3, 1.8]),
             (5, [12, -20, 0, 0.2, 5, -3.4], INWARD), (6.6, [10, -44, 0, 0.6, 5.6, -4], OUTWARD), (8.6, [8, -38, 0, 0.5, 4.8, -3.4], IN_OUT),
             (12, [3, -6, 0, 0, 1.6, -0.6], IN_OUT)],
    "body": [(0, [8, 2, 0]), (2.8, [20, 32, 8], OUTWARD), (3.6, [21, 30, 7]), (5.2, [16, -14, -6], INWARD), (6.8, [8, -38, -10], OUTWARD),
             (8.8, [8, -30, -7], IN_OUT), (12, [5, -4, 0], IN_OUT)],
    "right_hand": [(0, [-26, -12, 0.72]), (2.6, [128, -34, 0.86], OUTWARD), (3.6, [138, -30, 0.92]), (5, [8, -2, 1], INWARD),
                   (6.3, [-72, 32, 1], OUTWARD), (8.6, [-80, 36, 0.94], IN_OUT), (12, [-12, -38, 0.74], IN_OUT)],
    "right_blade": [(0, [6, 82]), (2.6, [10, 50], OUTWARD), (3.8, [40, 24]), (5, [44, 10], INWARD), (6.3, [-20, 8], OUTWARD),
                    (8.6, [-30, 10]), (12, [8, 74], IN_OUT)],
    "left_hand": [(0, [26, -12, 0.72]), (2.2, [50, 8, 0.7], OUTWARD), (3, [48, 8, 0.72]), (4.4, [-40, 8, 1], INWARD), (6, [-128, -24, 0.98], OUTWARD),
                  (8.6, [-136, -32, 0.94], IN_OUT), (12, [12, -38, 0.74], IN_OUT)],
    "left_blade": [(0, [-6, 82]), (2.2, [10, 60], OUTWARD), (3, [16, 50]), (4.4, [40, 12], INWARD), (6, [-16, 10], OUTWARD), (8.6, [-24, 14]),
                   (12, [-8, 74], IN_OUT)],
    "left_front": [(0, [1]), (2.2, [-1], IN_OUT)],
    "right_foot": [(0, [-2.8, 0, 3.4]), (2.8, [-2.8, 0, 3.4]), (3.9, [-3, 1.6, -3]), (4.8, [-3.2, 0, -8.4], INWARD), (9, [-3.2, 0, -8.4]),
                   (10.6, [-2.6, 0.9, -3.4], OUTWARD), (12, [-2.4, 0, -1], INWARD)],
    "left_foot": [(0, [2.6, 0, -3.2]), (0.8, [2.8, 0.7, -1], OUTWARD), (1.8, [3, 0, 1.4], INWARD), (3.4, [3, 0, 1.4]), (4.2, [3, 0.8, 5]), (5, [3, 0, 7.8], OUTWARD),
                  (8.6, [3, 0, 7.8]), (10.2, [2.6, 0.8, 3.6]), (11.6, [2.2, 0, 1.2]), (12, [2.2, 0, 1.2])],
    "eyes": {
        "right": [(0, GUARD_EYES), (2.6, [0.86, -0.52, -0.62, 48, 58, 0], OUTWARD), (3.6, [0.88, -0.5, -0.6, 52, 54, 0]),
                  (5, [0.08, -0.36, -1.02, 6, 48, 0], INWARD), (6.2, [-0.56, -0.4, -0.84, -58, 38, 0], OUTWARD), (8.4, [-0.68, -0.58, -0.8, -60, 42, 0]),
                  (12, None, IN_OUT)],
        "left": [(0, GUARD_EYES), (2.4, [0.02, -0.44, -0.84, -46, 58, 0], OUTWARD), (3, [0, -0.44, -0.84, -48, 58, 0]), (4.4, [0.46, -0.36, -0.95, 14, 46, 0], INWARD),
                 (5.8, [0.98, -0.5, -0.66, 60, 40, 0], OUTWARD), (8.4, [1, -0.62, -0.66, 60, 50, 0]), (12, None, IN_OUT)],
    },
}

# Thrown open above the head and brought together with all the weight: the blades meet in front of the chest.
CLIPS["steel_cross"] = {
    "length": 14, "contact": 5, "layer": "full", "blend": 1.5,
    "root": [(0, [6, 0, 0, 0, 2.4, -0.2]), (1.2, [8, 0, 0, 0, 3.6, 0.4], OUTWARD), (3, [-6, 6, 0, 0, 1.2, 2], OUTWARD), (3.6, [-5, 5, 0, 0, 1.3, 1.6]),
             (5, [10, -3, 0, 0, 4.4, -3.4], INWARD), (6.4, [16, -5, 0, 0, 6, -4.4], OUTWARD), (8.8, [14, -4, 0, 0, 5.4, -4], IN_OUT),
             (14, [3, 0, 0, 0, 1.4, -0.4], IN_OUT)],
    "body": [(0, [8, 0, 0]), (1.2, [16, 0, 0], OUTWARD), (3.2, [-18, 4, 0], OUTWARD), (3.7, [-17, 4, 0]), (5, [16, -2, 0], INWARD), (6.6, [34, -4, 0], OUTWARD),
             (9, [30, -3, 0], IN_OUT), (14, [5, 0, 0], IN_OUT)],
    "right_hand": [(0, [-26, -12, 0.72]), (1.2, [-10, -30, 0.7], OUTWARD), (3, [58, 62, 0.96], OUTWARD), (3.6, [62, 66, 0.98]), (4.9, [6, 6, 1], INWARD),
                   (6.2, [-46, -26, 1], OUTWARD), (8.6, [-50, -28, 0.96], IN_OUT), (10.4, [-8, -32, 0.84], IN_OUT), (14, [-12, -38, 0.74], IN_OUT)],
    "right_blade": [(0, [6, 82]), (1.2, [10, 70], OUTWARD), (3, [18, 34], OUTWARD), (3.6, [26, 40]), (4.9, [16, 40], INWARD), (6.2, [-20, 2], OUTWARD),
                    (8.6, [-24, 10]), (10.4, [0, 60], IN_OUT), (14, [8, 74], IN_OUT)],
    "left_hand": [(0, [26, -12, 0.72]), (1.2, [10, -30, 0.7], OUTWARD), (3.2, [-58, 58, 0.96], OUTWARD), (3.9, [-62, 62, 0.98]), (5.2, [-6, -4, 1], INWARD),
                  (6.6, [46, -43, 1], OUTWARD), (9.2, [50, -45, 0.96], IN_OUT), (11.4, [8, -38, 0.8], IN_OUT), (14, [12, -38, 0.74], IN_OUT)],
    "left_blade": [(0, [-6, 82]), (1.2, [-10, 70], OUTWARD), (3.2, [-18, 34], OUTWARD), (3.9, [-26, 40]), (5.2, [-16, 40], INWARD), (6.6, [20, 6], OUTWARD),
                   (9.2, [24, 14]), (11.4, [0, 60], IN_OUT), (14, [-8, 74], IN_OUT)],
    "right_foot": [(0, [-2.8, 0, 3.4]), (2.8, [-2.8, 0, 3.4]), (3.8, [-3.2, 2.6, -2.6]), (4.9, [-3.6, 0, -8.8], INWARD), (9.6, [-3.6, 0, -8.8]),
                   (11.6, [-2.8, 0.9, -3.6], OUTWARD), (13.2, [-2.4, 0, -1], INWARD), (14, [-2.4, 0, -1])],
    "left_foot": [(0, [2.6, 0, -3.2]), (0.8, [2.8, 0.7, -0.6], OUTWARD), (1.8, [3, 0, 2.6], INWARD), (3.8, [3, 0, 2.6]), (4.5, [3.2, 0.7, 5]), (5.2, [3.4, 0, 7.6], OUTWARD),
                  (9.2, [3.4, 0, 7.6]), (11, [2.8, 0.8, 3.6]), (12.6, [2.2, 0, 1.2]), (14, [2.2, 0, 1.2])],
    "eyes": {
        "right": [(0, GUARD_EYES), (3, [0.74, -0.06, -0.72, 26, 76, 0], OUTWARD), (3.6, [0.78, -0.02, -0.7, 30, 80, 0]), (4.9, [0.1, -0.3, -1, -26, 52, 0], INWARD),
                  (6.2, [-0.34, -0.6, -0.86, -52, 26, 0], OUTWARD), (8.6, [-0.32, -0.62, -0.86, -50, 30, 0]), (11.4, [0.4, -0.62, -0.8, -10, 70, 0], IN_OUT), (14, None, IN_OUT)],
        "left": [(0, GUARD_EYES), (3.2, [0.74, -0.08, -0.72, 26, 76, 0], OUTWARD), (3.9, [0.78, -0.04, -0.7, 30, 80, 0]), (5.2, [0.1, -0.38, -1.12, -26, 50, 0], INWARD),
                 (6.6, [-0.3, -0.7, -1, -50, 24, 0], OUTWARD), (8.6, [-0.28, -0.72, -1, -48, 28, 0]), (11, [0.42, -0.62, -0.8, -10, 70, 0], IN_OUT), (14, None, IN_OUT)],
    },
}

# Past the enemy, all but on the ground. The view turns half round to the left between ticks 1 and 3.6 (TwinBladesBody does it) and
# carries the body with it: here is only what the hips lag behind it, and then the cut that comes out of the spin.
CLIPS["back_edge"] = {
    "length": 14, "contact": 4, "layer": "full",
    "root": [(0, [12, 4, 0, 0, 3, -0.6]), (1, [32, 8, 0, 0, 5.4, -2], OUTWARD), (2.2, [28, 34, 0, 0, 5.8, -1.4]), (3, [18, 44, 0, 0, 6, 0]), (4, [12, 4, 0, 0, 6, -1.6], INWARD),
             (5.4, [10, -38, 0, 0.4, 6.2, -2.4], OUTWARD), (8, [8, -32, 0, 0.3, 5.2, -2.2], IN_OUT), (14, [3, -4, 0, 0, 1.4, -0.4], IN_OUT)],
    "body": [(0, [14, 0, 0]), (1, [30, 12, 0], OUTWARD), (3, [26, 34, 8]), (4, [24, -4, -4], INWARD), (5.4, [18, -36, -9], OUTWARD), (8, [14, -30, -6], IN_OUT),
             (14, [5, -2, 0], IN_OUT)],
    "right_hand": [(0, [-10, -20, 0.74]), (1.2, [140, -26, 0.98], OUTWARD), (3, [140, -22, 1]), (4, [16, -8, 1], INWARD), (5.2, [-74, 16, 1], OUTWARD),
                   (8, [-84, 20, 0.94], IN_OUT), (14, [-12, -38, 0.74], IN_OUT)],
    "right_blade": [(0, [6, 80]), (1.2, [30, 20], OUTWARD), (3, [40, 14]), (4, [42, 6], INWARD), (5.2, [-22, 4], OUTWARD), (8, [-30, 10]), (14, [8, 74], IN_OUT)],
    "left_hand": [(0, [26, -12, 0.72]), (1.2, [40, -10, 0.72], OUTWARD), (3, [50, -14, 0.82]), (4.2, [40, -18, 0.98]), (5.4, [-46, -4, 1], INWARD), (6.8, [-120, -14, 0.98], OUTWARD),
                  (9, [-126, -24, 0.92], IN_OUT), (14, [12, -38, 0.74], IN_OUT)],
    "left_blade": [(0, [-6, 82]), (1.2, [20, 14], OUTWARD), (3, [24, 4]), (4.2, [30, 4]), (5.4, [40, 8], INWARD), (6.8, [-18, 6], OUTWARD), (9, [-20, 14]), (14, [-8, 74], IN_OUT)],
    "left_elbow": [(0, [1, 0.5, 0.5]), (1.2, [0.4, 1, 0.3], IN_OUT)],
    "left_front": [(0, [1]), (1.2, [-1], IN_OUT)],
    "right_foot": [(0, [-2.8, 0, 3]), (1, [-2.8, 0.5, 8.4], OUTWARD), (2.2, [-3, 1.8, 6]), (3, [-3.4, 1.6, -2]), (3.8, [-3.6, 0, -8], INWARD), (8.8, [-3.6, 0, -8]),
                   (11, [-2.8, 0.9, -3.4], OUTWARD), (12.8, [-2.4, 0, -1], INWARD), (14, [-2.4, 0, -1])],
    "left_foot": [(0, [2.6, 0.4, -3]), (1, [2.8, 0.6, -7.6], OUTWARD), (2.2, [3, 0.5, -3.4]), (3, [3.4, 0.4, 4]), (3.6, [3.6, 0, 8]), (8.4, [3.6, 0, 8]),
                  (10.4, [2.8, 0.8, 3.6]), (12, [2.2, 0, 1.2]), (14, [2.2, 0, 1.2])],
    "eyes": {
        "right": [(0, GUARD_EYES), (1.2, [0.92, -0.56, -0.56, 62, 40, 0], OUTWARD), (3, [0.94, -0.5, -0.56, 66, 38, 0]), (4, [0.12, -0.4, -1.02, 14, 34, 0], INWARD),
                  (5.2, [-0.58, -0.42, -0.84, -60, 34, 0], OUTWARD), (8, [-0.7, -0.6, -0.8, -62, 40, 0]), (14, None, IN_OUT)],
        "left": [(0, GUARD_EYES), (1.2, [0.02, -0.46, -0.82, -52, 34, 0], OUTWARD), (4, [0, -0.46, -0.84, -54, 36, 0]), (5.4, [0.44, -0.36, -0.98, 10, 36, 0], INWARD),
                 (6.8, [0.98, -0.5, -0.66, 60, 40, 0], OUTWARD), (9, [1, -0.6, -0.66, 60, 50, 0]), (14, None, IN_OUT)],
    },
}


def storm():
    """Nine cuts, each hand from its own side across the body, and a last one of both from the inside out."""
    # Per cut: how high the hand starts, meets and ends, in degrees; how far the torso leans; how low the hips go.
    cuts = [(48, 8, -34, 16, 4.6), (4, 2, -6, 14, 4.4), (-52, 0, 44, 8, 3.8), (58, 12, -38, 20, 5), (-34, -30, -26, 32, 6.4),
            (-54, 0, 48, 8, 3.8), (10, 4, -4, 16, 4.6), (-30, -32, -28, 32, 6.4), (74, 14, -46, 24, 5.6)]
    root, body = [(0, [6, 4, 0, 0, 2.4, -0.2]), (2.4, [5, 22, 0, 0, 4.2, 0.6], OUTWARD)], [(0, [8, 2, 0]), (2.4, [8, 28, 4], OUTWARD)]
    hands = {-1: [(0, [-26, -12, 0.72])], 1: [(0, [26, -12, 0.72])]}
    blades = {-1: [(0, [6, 82])], 1: [(0, [-6, 82])]}
    eyes = {-1: [(0, GUARD_EYES)], 1: [(0, GUARD_EYES)]}
    seen = lambda up: -0.42 + 0.42 * math.sin(math.radians(up))
    for i, (start, meet, end, lean, drop) in enumerate(cuts):
        t, side = 4 + 3 * i, -1 if i % 2 == 0 else 1
        way = -side  # To the right is above 0, which is the outside for the right hand.
        # The hips lead, the torso follows and the hand comes last.
        root += [(t - 0.2, [6 + lean * 0.2, -4 * way, 0, 0.3 * side, drop, -2.6], INWARD), (t + 1, [6 + lean * 0.2, -22 * way, 0, 0.4 * side, drop + 0.4, -2.8], OUTWARD)]
        body += [(t, [lean, -2 * way, -3 * way], INWARD), (t + 1.2, [lean + 3, -30 * way, -7 * way], OUTWARD)]
        hands[side] += [(t - 1.5, [102 * way, start, 0.84], IN_OUT), (t, [6 * way, meet, 1], INWARD), (t + 1.1, [-66 * way, end, 0.98], OUTWARD)]
        blades[side] += [(t - 1.5, [26 * way, 26], IN_OUT), (t, [40 * way, 8], INWARD), (t + 1.1, [-24 * way, 6], OUTWARD)]
        eyes[side] += [(t - 1.5, [0.86, seen(start), -0.62, 44, 40 + start * 0.4, 0], IN_OUT), (t, [0.12, seen(meet), -1.02, 6, 38 + meet * 0.3, 0], INWARD),
                       (t + 1.1, [-0.46, seen(end * 0.6), -0.84, -56, 32 + end * 0.3, 0], OUTWARD), (t + 2, [-0.5, seen(end * 0.6) - 0.14, -0.8, -56, 40, 0])]
        if i < 8:
            # From high up the way back is a long one, and begins sooner.
            still = t + (1.6 if end > 40 else 2)
            hands[side].append((still, [-66 * way, end * 0.9, 0.98]))
            blades[side].append((still, [-24 * way, 12]))
        if i < 7:
            # Back to its side past the hip, with the elbow in, under the other arm.
            hands[side].append((t + 3.2, [30 * way, -34, 0.62], IN_OUT))
            blades[side].append((t + 3.2, [10 * way, 60], IN_OUT))
            eyes[side].append((t + 3.2, [0.5, -0.86, -0.66, 0, 60, 0], IN_OUT))
    root += [(30.4, [4, 0, 0, 0, 4.6, 0.6], IN_OUT), (32, [14, 0, 0, 0, 5.4, -4], INWARD), (33.6, [10, 0, 0, 0, 6.2, -4.8], OUTWARD), (36, [9, 0, 0, 0, 5.6, -4.4], IN_OUT),
             (40, [3, 0, 0, 0, 1.6, -0.6], IN_OUT)]
    body += [(30.6, [30, 0, 0], IN_OUT), (32, [14, 0, 0], INWARD), (33.6, [-4, 0, 0], OUTWARD), (36, [0, 0, 0], IN_OUT), (40, [5, 0, 0], IN_OUT)]
    # Wound up for the last one, the right arm goes across under the left, which has room for half of that: until then the torso
    # is turned away from it, and the left hand waits on its own side, bent, or its blade would come out through the right shoulder.
    wound = {-1: [(29.2, [-50, -24, 1], IN_OUT), (30.4, [-46, -20, 0.94], IN_OUT), (30.9, [-48, -20, 0.94])],
             1: [(28.2, [0, -8, 0.74], IN_OUT), (29.2, [-18, 0, 0.74], IN_OUT), (30.4, [22, 12, 0.8], IN_OUT), (30.9, [24, 12, 0.8])]}
    for side in (-1, 1):
        way, over = -side, -12 if side < 0 else 6
        hands[side] += wound[side] + [(32, [2 * way, over * 0.4, 1], INWARD),
                        (33.2, [98 * way, -4, 1], OUTWARD), (36, [106 * way, -12, 0.98], IN_OUT), (40, [-12 * way, -38, 0.74], IN_OUT)]
        blades[side] += [(29.2, [2 * way, 18 + over], IN_OUT), (30.4, [4 * way, 22 + over], IN_OUT), (30.9, [0, 22 + over]), (32, [-42 * way, 8], INWARD), (33.2, [22 * way, 6], OUTWARD), (36, [22 * way, 14]),
                         (40, [8 * way, 74], IN_OUT)]
        eyes[side] += [(30.6, [-0.02, -0.46 + 0.01 * over, -0.84, -46, 56, 0], IN_OUT), (30.9, [-0.04, -0.46 + 0.01 * over, -0.84, -48, 56, 0]),
                       (32, [0.36, -0.34, -1, 12, 44, 0], INWARD), (33.2, [0.98, -0.36, -0.7, 58, 36, 0], OUTWARD), (36, [1, -0.46, -0.7, 58, 42, 0]), (40, None, IN_OUT)]
    # The forearms roll over for it, with the front well up half way: with nothing to look to there, they would do it all at once.
    front = [(28.8, [1, 0.5]), (30, [0, 2.5], INWARD), (31.2, [-1, 0.5], OUTWARD)]
    return {
        "length": 40, "contact": 4, "layer": "full", "blend": 1.5, "root": root, "body": body,
        "right_hand": hands[-1], "right_blade": blades[-1], "left_hand": hands[1], "left_blade": blades[1],
        "right_elbow": [(26, [1, 0.5, 0.5]), (28, [0.5, 1, 0.3], IN_OUT)],
        "left_elbow": [(26, [1, 0.5, 0.5]), (28, [1, 0.6, 0.2], IN_OUT), (29.4, [1, 0.8, 0.2]), (30.4, [0.5, 1, 0.3], IN_OUT)],
        "right_front": front, "left_front": front,
        # In with the right foot, the left one passes it, and in again: a foot is always down.
        "right_foot": [(0, [-2.8, 0, 3.4]), (2.2, [-2.8, 0, 3.4]), (3, [-3, 1.4, -2]), (3.9, [-3.2, 0, -7.2], INWARD), (12.4, [-3.2, 0, -7.2]), (13.4, [-3.2, 1, 0]),
                       (14.4, [-3.2, 0, 6], INWARD), (21, [-3.2, 0, 6]), (22, [-3.2, 1.4, -1]), (22.9, [-3.2, 0, -7.2], INWARD), (30.2, [-3.2, 0, -7.2]),
                       (31.1, [-3.4, 1.8, -6]), (31.9, [-3.8, 0, -9.6], INWARD), (36.4, [-3.8, 0, -9.6]), (38.2, [-2.8, 0.9, -4], OUTWARD), (39.6, [-2.4, 0, -1], INWARD), (40, [-2.4, 0, -1])],
        "left_foot": [(0, [2.6, 0, -3.2]), (0.8, [2.8, 0.7, -1], OUTWARD), (1.8, [3, 0, 1.6], INWARD), (3.9, [3, 0, 1.6]), (4.6, [3, 0.7, 4]), (5.4, [3.2, 0, 6.4], OUTWARD),
                      (10.6, [3.2, 0, 6.4]), (11.6, [3.2, 1.4, -1]), (12.4, [3.2, 0, -7.2], INWARD), (23.2, [3.2, 0, -7.2]), (24.2, [3.2, 1, 0]), (25.2, [3.2, 0, 6.4], INWARD),
                      (32, [3.2, 0, 6.4]), (32.6, [3.4, 0.6, 7.2]), (33.2, [3.6, 0, 8], OUTWARD), (36, [3.6, 0, 8]), (37.8, [2.8, 0.8, 3.6]), (39.4, [2.2, 0, 1.2]), (40, [2.2, 0, 1.2])],
        "eyes": {"right": eyes[-1], "left": eyes[1]},
    }


CLIPS["blade_storm"] = storm()

# The chain of a light weapon when its second blade cuts too: both hands go round the same way, the left one two ticks later,
# and end where the next hit wants them. To the left, to the right, and down. Drawn at the pace of that weapon.
CLIPS["twin_slash_1"] = {
    "length": 5, "contact": 2, "layer": "upper",
    "root": [(0, [4, 18, 0, 0, 2.4, 0]), (0.8, [4, 30, 0, 0, 3, 0.6], OUTWARD), (2, [8, -6, 0, 0, 3.2, -2.2], INWARD), (3.2, [8, -22, 0, 0.3, 3.6, -2.6], OUTWARD),
             (5, [6, -32, 0, 0.4, 3.2, -2.2], IN_OUT)],
    "body": [(0, [6, 16, 0]), (0.8, [6, 28, 4], OUTWARD), (2, [12, 0, -3], INWARD), (4, [14, -22, -6]), (5, [12, -30, -6], OUTWARD)],
    "right_hand": [(0, [80, 10, 0.86]), (0.8, [104, 30, 0.88], OUTWARD), (2, [6, 4, 1], INWARD), (3, [-60, -22, 1], OUTWARD), (5, [-66, -28, 0.9], IN_OUT)],
    "right_blade": [(0, [20, 40]), (0.8, [28, 34], OUTWARD), (2, [40, 10], INWARD), (3, [-24, 6], OUTWARD), (5, [-20, 20], IN_OUT)],
    "left_hand": [(0, [44, -16, 0.8]), (1.4, [54, -18, 0.88], OUTWARD), (2.6, [48, -14, 0.92]), (4, [-10, 2, 1], INWARD), (5, [-78, 14, 1], OUTWARD)],
    "left_blade": [(0, [10, 24]), (1.4, [10, 4], OUTWARD), (2.6, [22, 6]), (4, [40, 10], INWARD), (5, [-16, 8], OUTWARD)],
    "left_front": [(0, [-1])],
    "right_foot": [(0, [-2.6, 0, 2]), (0.6, [-2.6, 0, 2]), (1.3, [-2.8, 1.4, -2]), (2, [-3, 0, -5.6], INWARD), (5, [-3, 0, -5.6])],
    "left_foot": [(0, [2.6, 0, 1]), (1.6, [2.6, 0, 1]), (2.2, [2.8, 0.6, 3.4]), (2.8, [3, 0, 5.6], OUTWARD), (5, [3, 0, 5.6])],
    "eyes": {
        "right": [(0, [0.76, -0.5, -0.7, 34, 66, 0]), (0.8, [0.86, -0.28, -0.62, 44, 58, 0], OUTWARD), (2, [0.12, -0.38, -1, 6, 42, 0], INWARD), (3, [-0.44, -0.56, -0.86, -56, 28, 0], OUTWARD),
                  (5, [-0.46, -0.66, -0.82, -54, 36, 0], IN_OUT)],
        "left": [(0, [0.1, -0.52, -0.82, -44, 50, 0]), (2.6, [0, -0.46, -0.84, -50, 50, 0], IN_OUT), (4, [0.34, -0.36, -1, 4, 42, 0], INWARD), (5, [0.9, -0.38, -0.72, 54, 40, 0], OUTWARD)],
    },
}
CLIPS["twin_slash_2"] = {
    "length": 5, "contact": 2, "layer": "upper",
    "root": [(0, [6, -32, 0, 0.4, 3.2, -2.2]), (0.8, [5, -36, 0, 0.2, 3.4, -0.4], OUTWARD), (2, [8, 4, 0, 0, 3.4, -2.2], INWARD), (3.2, [8, 22, 0, -0.3, 3.6, -2.6], OUTWARD),
             (5, [6, 32, 0, -0.4, 3.2, -2.2], IN_OUT)],
    "body": [(0, [12, -30, -6]), (0.8, [12, -34, -5], OUTWARD), (2, [12, 0, 2], INWARD), (4, [14, 22, 6]), (5, [12, 30, 6], OUTWARD)],
    "right_hand": [(0, [-66, -28, 0.9]), (0.8, [-74, -20, 0.84], OUTWARD), (2, [2, 4, 1], INWARD), (3, [70, 18, 1], OUTWARD), (5, [84, 16, 0.92], IN_OUT)],
    "right_blade": [(0, [-20, 20]), (0.8, [-20, 26], OUTWARD), (2, [-40, 10], INWARD), (3, [20, 6], OUTWARD), (5, [18, 24], IN_OUT)],
    "left_hand": [(0, [-78, 14, 1]), (1.4, [-104, 22, 0.86], OUTWARD), (2.6, [-98, 18, 0.88]), (4, [-4, 0, 1], INWARD), (5, [58, -22, 0.98], OUTWARD)],
    "left_blade": [(0, [-16, 8]), (1.4, [-28, 32], OUTWARD), (2.6, [-34, 26]), (4, [-40, 8], INWARD), (5, [22, 8], OUTWARD)],
    "right_front": [(0, [1]), (0.8, [-1], IN_OUT)], "left_front": [(0, [-1]), (1.4, [1], IN_OUT)],
    "right_foot": [(0, [-3, 0, -5.6]), (1.4, [-3, 0, -5.6]), (2.1, [-3, 0.7, 0]), (2.8, [-3, 0, 5.6], OUTWARD), (5, [-3, 0, 5.6])],
    "left_foot": [(0, [3, 0, 5.6]), (0.5, [3, 0, 5.6]), (1.2, [3, 1.4, -0.6]), (2, [3, 0, -5.6], INWARD), (5, [3, 0, -5.6])],
    "eyes": {
        "right": [(0, [-0.46, -0.66, -0.82, -54, 36, 0]), (0.8, [-0.4, -0.54, -0.8, -58, 44, 0], OUTWARD), (2, [0.2, -0.38, -1, 0, 42, 0], INWARD), (3, [0.84, -0.34, -0.72, 54, 40, 0], OUTWARD),
                  (5, [0.82, -0.44, -0.7, 46, 54, 0], IN_OUT)],
        "left": [(0, [0.9, -0.38, -0.72, 54, 40, 0]), (1.4, [0.86, -0.32, -0.64, 46, 58, 0], IN_OUT), (2.6, [0.86, -0.32, -0.64, 46, 56, 0]), (4, [0.12, -0.38, -1, 6, 40, 0], INWARD),
                 (5, [-0.4, -0.54, -0.86, -54, 30, 0], OUTWARD)],
    },
}
CLIPS["twin_slash_3"] = {
    "length": 8, "contact": 3, "layer": "upper",
    "root": [(0, [6, 32, 0, -0.4, 3.2, -2.2]), (1.6, [-4, 12, 0, 0, 1.4, 1.4], OUTWARD), (3, [8, -10, 0, 0, 4, -2.8], INWARD), (5, [12, 8, 0, 0, 5, -3.6], IN_OUT),
             (6, [12, 10, 0, 0, 5.2, -3.6], OUTWARD), (8, [6, 6, 0, 0, 2.4, -1.4], IN_OUT)],
    "body": [(0, [12, 30, 6]), (1.6, [-14, 12, 0], OUTWARD), (3, [14, -10, -3], INWARD), (4, [18, -2, 0], OUTWARD), (5, [22, 10, 3], INWARD), (6, [28, 14, 4], OUTWARD), (8, [10, 8, 0], IN_OUT)],
    "right_hand": [(0, [84, 16, 0.92]), (1.6, [40, 94, 0.98], OUTWARD), (3, [2, 8, 1], INWARD), (4.2, [-24, -46, 0.98], OUTWARD), (6, [-26, -46, 0.86], IN_OUT), (8, [20, -30, 0.76], IN_OUT)],
    "right_blade": [(0, [18, 24]), (1.6, [0, 60], OUTWARD), (3, [4, 42], INWARD), (4.2, [-6, -4], OUTWARD), (6, [-6, 20], IN_OUT), (8, [8, 66], IN_OUT)],
    "left_hand": [(0, [58, -22, 0.98]), (1.8, [-44, 34, 0.84], IN_OUT), (3.4, [-36, 96, 0.96], OUTWARD), (5, [-2, 6, 1], INWARD), (6.2, [22, -46, 0.98], OUTWARD), (8, [34, -30, 0.76], IN_OUT)],
    "left_blade": [(0, [22, 8]), (1.8, [0, 60], IN_OUT), (3.4, [0, 60], OUTWARD), (5, [-4, 42], INWARD), (6.2, [6, -4], OUTWARD), (8, [-8, 60], IN_OUT)],
    "right_front": [(0, [-1]), (1.6, [1], IN_OUT)],
    "right_foot": [(0, [-3, 0, 5.6]), (1.4, [-3, 0, 5.6]), (2.3, [-3, 1.8, -1]), (3, [-3.2, 0, -6.6], INWARD), (6, [-3.2, 0, -6.6]), (7.2, [-2.8, 0.8, -3]), (8, [-2.6, 0, -0.8])],
    "left_foot": [(0, [3, 0, -5.6]), (0.8, [3, 1, 0], OUTWARD), (1.4, [3, 0, 4.4], INWARD), (3, [3, 0, 4.4]), (3.8, [3, 0.6, 6]), (4.4, [3, 0, 7]), (6, [3, 0, 7]), (7.2, [2.8, 0.8, 3.6]), (8, [2.6, 0, 1.4])],
    "eyes": {
        "right": [(0, [0.82, -0.44, -0.7, 46, 54, 0]), (1.6, [0.52, 0, -0.66, 6, 96, 0], OUTWARD), (3, [0.18, -0.3, -1, -4, 48, 0], INWARD), (4.2, [0.06, -0.72, -0.92, -14, 14, 0], OUTWARD),
                  (6, [0.1, -0.78, -0.86, -12, 26, 0], IN_OUT), (8, None, IN_OUT)],
        "left": [(0, [-0.4, -0.54, -0.86, -54, 30, 0]), (1.8, [0.42, -0.44, -0.74, 0, 72, 0], IN_OUT), (3.4, [0.54, 0, -0.66, 6, 96, 0], OUTWARD), (5, [0.18, -0.3, -1, -4, 48, 0], INWARD),
                 (6.2, [0.06, -0.72, -0.92, -14, 14, 0], OUTWARD), (8, None, IN_OUT)],
    },
}


if __name__ == "__main__":
    for name in sys.argv[1:] or CLIPS:
        write(name, solve(CLIPS[name]))
