"""Writes the clips of the plunge and of the Arcane Edge.

    python tools/arms_clips.py [name ...]

Same units as player_clips.py, which writes the files. In the plunge both hands hold the weapon point down, and no
one can guess the angles for that: the keys say where the hands are and where the blade points, and the arms are worked
out from there, as player_clips.py does with the feet.
"""
import math
import sys

from player_clips import INWARD, IN_OUT, OUTWARD, apply, matrix, sample, undo, write

CLIPS = {}
SHOULDER, UPPER, FORE = (5.0, 2.0, 0.0), 4.0, 5.5


def times(a, b):
    return tuple(tuple(sum(a[i][k] * b[k][j] for k in range(3)) for j in range(3)) for i in range(3))


def turned_back(m):
    return tuple(zip(*m))


def add(a, b, k=1.0):
    return [p + q * k for p, q in zip(a, b)]


def dot(a, b):
    return sum(p * q for p, q in zip(a, b))


def unit(v):
    n = math.sqrt(dot(v, v)) or 1
    return [p / n for p in v]


def cross(a, b):
    return [a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]]


def frame(down, front):
    """The turn of a limb that hangs along ``down`` and whose front looks as much as it can towards ``front``."""
    y = unit(down)
    z = unit(add([-c for c in front], y, dot(front, y)))
    return turned_back((cross(y, z), y, z))


def angles(m, near):
    """The angles of a turn; of the ways to write it, the closest to ``near``, so that nothing spins between keys."""
    y = math.asin(max(-1, min(1, -m[2][0])))
    x, z = math.atan2(m[2][1], m[2][2]), math.atan2(m[1][0], m[0][0])
    ways = []
    for way in ((x, y, z), (x + math.pi, math.pi - y, z + math.pi)):
        way = [math.degrees(a) for a in way]
        ways.append([a - 360 * round((a - n) / 360) for a, n in zip(way, near)])
    return min(ways, key=lambda w: sum(abs(a - n) for a, n in zip(w, near)))


def arm(root, body, hand, blade, side, elbow, near):
    """Upper arm and forearm that put the hand at ``hand`` with the blade along ``blade``."""
    torso = times(matrix(*root[:3]), matrix(*body[:3]))
    hip = [0, 12, 0]
    at = add(apply(torso, add([SHOULDER[0] * side, SHOULDER[1], 0], hip, -1)), hip)
    at = add(at, (list(root[3:]) + [0, 0, 0])[:3])
    way = add(hand, at, -1)
    far = min(math.sqrt(dot(way, way)), UPPER + FORE - 0.05)
    way = unit(way)
    along = (UPPER ** 2 - FORE ** 2 + far ** 2) / (2 * far)
    out = unit(add(elbow, way, -dot(elbow, way)))
    joint = add([c * along for c in way], out, math.sqrt(max(0, UPPER ** 2 - along ** 2)))
    first = frame(joint, blade)
    second = frame(add([c * far for c in way], joint, -1), blade)
    return (angles(times(turned_back(torso), first), near[0]), angles(times(turned_back(first), second), near[1]))


def armed(clip, hands, blade, step=0.5, spread=1.4):
    """Adds both arms to a clip whose hands go through ``hands`` with the blade along ``blade``."""
    for side, name in ((-1, "right"), (1, "left")):
        near, upper, fore, t = [[-60, 0, 0], [-20, 0, 0]], [], [], 0
        while t <= clip["length"] + 1e-6:
            root, body = sample(clip["root"], t), sample(clip["body"], t)
            hand = sample(hands, t)
            grip = hand if side < 0 else add(hand, unit(sample(blade, t)), -spread)
            grip = add(grip, [0.9 * side, 0, 0])
            near = arm(root, body, grip, sample(blade, t), side, [1.0 * side, 0.25, 0.5], near)
            upper.append((t, near[0]))
            fore.append((t, near[1]))
            t += step
        clip[name + "_arm"], clip[name + "_forearm"] = upper, fore


# Thrown down on the point of the weapon: one knee up, the other leg trailing. A loop, for as long as the fall lasts.
CLIPS["plunge"] = {
    "length": 18, "loop_from": 2, "layer": "full",
    "root": [(0, [10, 0, 0, 0, 0, 0]), (2, [34, 0, 0, 0, -1, 0], OUTWARD), (10, [36, 0, 0, 0, -0.6, 0], IN_OUT), (18, [34, 0, 0, 0, -1, 0], IN_OUT)],
    "body": [(0, [6, 0, 0]), (2, [14, 0, 0], OUTWARD), (10, [12, 0, 0], IN_OUT), (18, [14, 0, 0], IN_OUT)],
    "right_leg": [(0, [-10, 0, 3]), (2, [-96, 0, 5], OUTWARD), (10, [-92, 0, 5], IN_OUT), (18, [-96, 0, 5], IN_OUT)],
    "right_shin": [(0, [30, 0, 0]), (2, [104, 0, 0], OUTWARD), (10, [98, 0, 0], IN_OUT), (18, [104, 0, 0], IN_OUT)],
    "left_leg": [(0, [0, 0, -3]), (2, [22, 0, -4], OUTWARD), (10, [17, 0, -4], IN_OUT), (18, [22, 0, -4], IN_OUT)],
    "left_shin": [(0, [30, 0, 0]), (2, [34, 0, 0], OUTWARD), (10, [42, 0, 0], IN_OUT), (18, [34, 0, 0], IN_OUT)],
    "eyes": {
        "right_arm": [(0, [0, 0, 0, 0, 0, 0]), (2, [-30, 6, 12, -5, 3, -3], OUTWARD), (10, [-28, 6, 12, -5, 3.4, -3], IN_OUT), (18, [-30, 6, 12, -5, 3, -3], IN_OUT)],
        "item": [(0, [0, 0, 0]), (2, [-84, 0, 20], OUTWARD), (18, [-84, 0, 20])],
    },
}
armed(CLIPS["plunge"], [(0, [0, 6, -9]), (2, [0, 5.5, -13.5], OUTWARD), (10, [0, 5, -13.5], IN_OUT), (18, [0, 5.5, -13.5], IN_OUT)],
      [(0, [0, 0.6, -0.8]), (2, [0, 0.96, -0.28], OUTWARD), (18, [0, 0.96, -0.28])])

# The point goes into the ground and the whole body comes down on it; a moment bent over the weapon, and up.
CLIPS["plunge_landing"] = {
    "length": 15, "layer": "full",
    "root": [(0, [26, 0, 0, 0, 2, 0]), (1.2, [14, 0, 0, 0, 6.6, -0.6], OUTWARD), (2.6, [12, 0, 0, 0, 5.8, -0.5], IN_OUT), (8, [12, 0, 0, 0, 5.6, -0.5], IN_OUT),
             (12, [4, 0, 0, 0, 1.6, 0], IN_OUT), (15, [0, 0, 0, 0, 0.2, 0], IN_OUT)],
    "body": [(0, [20, 0, 0]), (1.2, [44, 0, 0], OUTWARD), (2.6, [36, 0, 0], IN_OUT), (8, [33, 0, 0], IN_OUT), (12, [10, 0, 0], IN_OUT), (15, [0, 0, 0], IN_OUT)],
    "right_foot": [(0, [-2.6, 0.5, -3]), (1, [-3, 0, -4.4], OUTWARD), (9.4, [-3, 0, -4.4]), (11.4, [-2.4, 0.9, -2]), (13, [-1.9, 0, 0]), (15, [-1.9, 0, 0])],
    "left_foot": [(0, [2.4, 1, 4]), (1, [2.8, 0, 6.4], OUTWARD), (8, [2.8, 0, 6.4]), (10, [2.4, 1, 3]), (12, [1.9, 0, 0]), (15, [1.9, 0, 0])],
    "eyes": {
        "right_arm": [(0, [-30, 6, 12, -5, 3, -3]), (1, [-40, 4, 10, -6, -2.6, -4], OUTWARD), (2.4, [-36, 4, 10, -6, -1.6, -4], IN_OUT), (8, [-35, 4, 10, -6, -1.4, -4], IN_OUT),
                      (15, [0, 0, 0, 0, 0, 0], IN_OUT)],
        "item": [(0, [-84, 0, 20]), (1, [-92, 0, 18], OUTWARD), (8, [-88, 0, 18], IN_OUT), (15, [0, 0, 0], IN_OUT)],
    },
}
armed(CLIPS["plunge_landing"], [(0, [0, 7, -10]), (1.2, [0, 13.5, -11], OUTWARD), (2.6, [0, 12.5, -11], IN_OUT), (8, [0, 12.2, -11], IN_OUT),
                                (12, [-3, 9, -7], IN_OUT), (15, [-5, 11, -2], IN_OUT)],
      [(0, [0, 0.96, -0.28]), (8, [0, 0.96, -0.28]), (12, [-0.1, 0.2, -1], IN_OUT), (15, [0, -0.1, -1], IN_OUT)])

if __name__ == "__main__":
    for name in sys.argv[1:] or CLIPS:
        write(name, CLIPS[name])
