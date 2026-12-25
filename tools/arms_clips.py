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


def arm(root, body, hand, blade, side, elbow, near, hinge):
    """
    Upper arm and forearm that put the hand at ``hand`` with the blade along ``blade``. The front of the upper arm looks
    along the blade too, or with ``hinge`` to where the elbow folds, which never leaves it without a front to look to.
    """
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
    first = frame(joint, way if hinge else blade)
    second = frame(add([c * far for c in way], joint, -1), blade)
    return (angles(times(turned_back(torso), first), near[0]), angles(times(turned_back(first), second), near[1]))


def one_arm(clip, side, hand, blade, step=0.5, hinge=False, after=None, rest=None):
    """
    Adds the right arm (``side`` -1) or the left one (1), given where the hand is and where a blade in it points, by tick.
    ``after`` is the clip that this one comes from: its angles go on as that one leaves them. At ``rest`` they are written
    again, the same pose, as near as they can be to an arm that hangs, or it would spin when the clip fades out.
    """
    name = "right" if side < 0 else "left"
    near, upper, fore, t = [[-60, 0, 0], [-20, 0, 0]], [], [], 0
    if after:
        near = [after[name + "_arm"][-1][1], after[name + "_forearm"][-1][1]]
    while t <= clip["length"] + 1e-6:
        at = lambda close: arm(sample(clip["root"], t), sample(clip["body"], t), hand(t), blade(t), side,
                               [1.0 * side, 0.25, 0.5], close, hinge)
        near = at(near)
        upper.append((t, near[0]))
        fore.append((t, near[1]))
        if t == rest:
            near = at([[0, 0, 0], [0, 0, 0]])
            upper.append((t + 0.01, near[0]))
            fore.append((t + 0.01, near[1]))
        t += step
    clip[name + "_arm"], clip[name + "_forearm"] = upper, fore


def armed(clip, hands, blade, spread=1.4, after=None, rest=None):
    """Adds both arms to a clip whose hands go through ``hands`` with the blade along ``blade``."""
    way = lambda t: sample(blade, t)
    one_arm(clip, -1, lambda t: add(sample(hands, t), [-0.9, 0, 0]), way, hinge=True, after=after, rest=rest)
    one_arm(clip, 1, lambda t: add(add(sample(hands, t), unit(way(t)), -spread), [0.9, 0, 0]), way, hinge=True, after=after,
            rest=rest)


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
        "right_arm": [(0, [0, 0, 0, 0, 0, 0]), (2, [-30, 6, 12, -5, 5, -3], OUTWARD), (10, [-28, 6, 12, -5, 5.5, -3], IN_OUT), (18, [-30, 6, 12, -5, 5, -3], IN_OUT)],
        "item": [(0, [0, 0, 0]), (2, [-54, 0, 20], OUTWARD), (18, [-54, 0, 20])],
    },
}
armed(CLIPS["plunge"], [(0, [0, 6, -9]), (2, [0, 5.5, -13.5], OUTWARD), (10, [0, 5, -13.5], IN_OUT), (18, [0, 5.5, -13.5], IN_OUT)],
      [(0, [0, 0.6, -0.8]), (2, [0, 0.96, -0.28], OUTWARD), (18, [0, 0.96, -0.28])])

# The point goes into the ground and the whole body comes down on it; a moment bent over the weapon, and up. It starts in
# the very pose in which the fall leaves the body: the two are blended for a tick, and that is the tick everyone looks at.
CLIPS["plunge_landing"] = {
    "length": 15, "layer": "full",
    "root": [(0, [34, 0, 0, 0, -1, 0]), (1.2, [14, 0, 0, 0, 6.6, -0.6], OUTWARD), (2.6, [12, 0, 0, 0, 5.8, -0.5], IN_OUT), (8, [12, 0, 0, 0, 5.6, -0.5], IN_OUT),
             (12, [4, 0, 0, 0, 1.6, 0], IN_OUT), (15, [0, 0, 0, 0, 0.2, 0], IN_OUT)],
    "body": [(0, [14, 0, 0]), (1.2, [44, 0, 0], OUTWARD), (2.6, [36, 0, 0], IN_OUT), (8, [33, 0, 0], IN_OUT), (12, [10, 0, 0], IN_OUT), (15, [0, 0, 0], IN_OUT)],
    "right_foot": [(0, [-2.6, 0.5, -3]), (1, [-3, 0, -4.4], OUTWARD), (9.4, [-3, 0, -4.4]), (11.4, [-2.4, 0.9, -2]), (13, [-1.9, 0, 0]), (15, [-1.9, 0, 0])],
    "left_foot": [(0, [2.4, 1, 4]), (1, [2.8, 0, 6.4], OUTWARD), (8, [2.8, 0, 6.4]), (10, [2.4, 1, 3]), (12, [1.9, 0, 0]), (15, [1.9, 0, 0])],
    "eyes": {
        "right_arm": [(0, [-30, 6, 12, -5, 5, -3]), (1, [-40, 4, 10, -6, 0.6, -4], OUTWARD), (2.4, [-36, 4, 10, -6, 3, -4], IN_OUT), (8, [-35, 4, 10, -6, 3.2, -4], IN_OUT),
                      (15, [0, 0, 0, 0, 0, 0], IN_OUT)],
        "item": [(0, [-54, 0, 20]), (1, [-64, 0, 18], OUTWARD), (8, [-58, 0, 18], IN_OUT), (15, [0, 0, 0], IN_OUT)],
    },
}
armed(CLIPS["plunge_landing"], [(0, [0, 5.5, -13.5]), (1.2, [0, 13, -14.6], OUTWARD), (2.6, [0, 12.2, -14.2], IN_OUT), (8, [0, 12, -14], IN_OUT),
                                (12, [-3, 9, -8], IN_OUT), (15, [-5, 11, -2], IN_OUT)],
      [(0, [0, 0.96, -0.28]), (8, [0, 0.96, -0.28]), (12, [-0.1, 0.2, -1], IN_OUT), (15, [0, -0.1, -1], IN_OUT)],
      after=CLIPS["plunge"], rest=12)

# The hand that casts, the right one here, runs two fingers along the blade that the other one holds across the chest,
# from the guard to the point, and goes past it. The view is mirrored for the left hand, which is the one that is free.
CLIPS["arcane_edge_cast"] = {
    "length": 15, "layer": "upper",
    "root": [(0, [0, 0, 0, 0, 0, 0]), (2, [0, -10, 0, 0, 1.0, 0], OUTWARD), (8, [0, 8, 0, 0, 0.8, 0], IN_OUT), (15, [0, 0, 0, 0, 0, 0], IN_OUT)],
    "head": [(0, [4, 0, 0]), (2, [14, -16, 0], OUTWARD), (7, [4, 14, 0], IN_OUT), (10, [0, 10, 0], IN_OUT), (15, [0, 0, 0], IN_OUT)],
    "body": [(0, [2, -6, 0]), (2, [9, -22, 0], OUTWARD), (7.5, [0, 16, 0], IN_OUT), (10, [-2, 14, 0], IN_OUT), (15, [0, 0, 0], IN_OUT)],
    "right_foot": [(0, [-2.0, 0, -0.5]), (2, [-2.6, 0, -2.6], OUTWARD), (10, [-2.6, 0, -2.6]), (12.5, [-2.2, 0.7, -1.2]), (15, [-1.9, 0, 0])],
    "left_foot": [(0, [2.0, 0, 0.5]), (2, [2.6, 0, 2.6], OUTWARD), (15, [1.9, 0, 0.4], IN_OUT)],
    "eyes": {
        # The other hand holds the weapon out, flat to the eyes, and the fingers follow its edge from the guard to the point.
        "item": [(0, [0, 0, 0, 0, 0, 0]), (2.5, [-6, 46, 16, 0, 1.5, -7], OUTWARD), (9, [-6, 46, 16, 0, 1.5, -7]), (15, [0, 0, 0, 0, 0, 0], IN_OUT)],
        "right_arm": [(0, [-20, 14, 50, -5, -9, -4]), (2.5, [-26, 10, 50, -9.2, -2.9, -4], OUTWARD), (5, [-24, 8, 47, -9.1, 0.5, -2.8], INWARD),
                      (7.5, [-22, 5, 46, -8.9, 5.1, -1.6], OUTWARD), (9.5, [-20, 3, 40, -9.7, 7.6, 0.1], OUTWARD), (15, [-10, 0, 8, -2, -7, 0], INWARD)],
        "wrist": [(0, [10, 0, 0]), (2, [14, 0, 0], OUTWARD), (7.5, [2, 0, 0], IN_OUT), (9.5, [-10, 0, 0], OUTWARD), (15, [0, 0, 0], IN_OUT)],
        "thumb": [(0, [40, 0, 0]), (2, [70, 0, -10], OUTWARD), (10, [66, 0, -8]), (15, [26, 0, 0], IN_OUT)],
        "index": [(0, [30, 0, 0]), (2, [5, 0, -1.5], OUTWARD), (10, [2, 0, -1.5]), (15, [18, 0, 0], IN_OUT)],
        "middle": [(0, [34, 0, 0]), (2, [6, 0, 1.5], OUTWARD), (10, [3, 0, 1.5]), (15, [22, 0, 0], IN_OUT)],
        "ring": [(0, [40, 0, 0]), (2, [86, 0, 0], OUTWARD), (10, [84, 0, 0]), (15, [28, 0, 0], IN_OUT)],
        "pinky": [(0, [44, 0, 0]), (2, [88, 0, 0], OUTWARD), (10, [86, 0, 0]), (15, [32, 0, 0], IN_OUT)],
    },
}


def wipe(clip):
    grip = [(0, [5.5, 10, -4]), (2, [3.6, 7.6, -7], OUTWARD), (8, [4.6, 7.2, -7], IN_OUT), (10, [5.4, 7.6, -6.6], IN_OUT), (15, [5.6, 11, -2], IN_OUT)]
    blade = [(0, [-0.2, -0.3, -0.9]), (2, [-0.85, -0.5, -0.36], OUTWARD), (8, [-0.72, -0.68, -0.34], IN_OUT), (10, [-0.5, -0.82, -0.25], IN_OUT),
             (15, [0, -0.1, -1], IN_OUT)]
    # How far along the blade the fingers are, and how much they are on it instead of hanging.
    along = [(0, [3, 0, 0]), (2, [4, 1, 0], OUTWARD), (7.5, [15, 1, 0], IN_OUT), (9.5, [19, 0.8, 0], OUTWARD), (15, [19, 0, 0], IN_OUT)]
    way = lambda t: unit(sample(blade, t))

    def fingers(t):
        d, on, _ = sample(along, t)
        point = add(add(sample(grip, t), way(t), d), [0, 0, -1.2])
        return add([c * on for c in point], [-5.8, 11.2, -1.0], 1 - on)

    one_arm(clip, 1, lambda t: sample(grip, t), way)
    one_arm(clip, -1, fingers, way)


wipe(CLIPS["arcane_edge_cast"])

if __name__ == "__main__":
    for name in sys.argv[1:] or CLIPS:
        write(name, CLIPS[name])
