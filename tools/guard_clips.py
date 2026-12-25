"""Writes the clips of the guard, the parry, the critical and of a blade that is thrown back.

    python tools/guard_clips.py [name ...]

Same poses, same units and same way of planting the feet as player_clips.py, which writes the files. A raised guard is
a loop with a short entry; so are the moments when it stops or turns a blow, whose entry is that moment and whose loop
is the same guard, so that one follows the other without a seam.
"""
import math
import sys

from player_clips import INWARD, IN_OUT, OUTWARD, write

CLIPS = {}
FEET = {"right_foot": [-2.8, 0, 3.4], "left_foot": [2.6, 0, -3.2]}
BREATH = 40

# How each kind of weapon is held up: R is the right arm, L the left one, F their forearms. In "eyes" the flat of the
# blade faces the player and stays under the crosshair, so that the next blow is seen coming.
GUARDS = {
    # The blade across the chest, its point high on the left.
    "normal": {
        "root": [3, 14, 0, 0, 1.7, -0.4], "body": [6, -10, 0],
        "R": [-42, -25, 32], "RF": [-58, -3, 0], "L": [6, 28, -10], "LF": [-103, 0, 0],
        "eyes": [-4, 8, 14, -4, 1, -1], "item": [-6, 65, 50],
    },
    # A wall: the wide blade lies flat before the face and the left palm holds it from behind.
    "heavy": {
        "root": [3, 14, 0, 0, 2, -0.4], "body": [6, -10, 0],
        "R": [-36, 14, 60], "RF": [-66, -17, 0], "L": [-58, -24, -45], "LF": [-63, 0, 0],
        "eyes": [-4, 8, 10, -1.5, 0, -1.5], "item": [-6, 70, 73],
    },
    # Both daggers crossed.
    "light": {
        "root": [7, 0, 0, 0, 2.2, -0.4], "body": [8, 0, 0],
        "R": [-34, -26, 40], "RF": [-66, -4, 0], "L": [-34, 26, -40], "LF": [-66, 4, 0],
        "eyes": [-4, 12, 14, -4, 2.2, -1], "item": [-4, 55, 20],
    },
}
PARTS = {"root": "root", "body": "body", "right_arm": "R", "right_forearm": "RF", "left_arm": "L", "left_forearm": "LF"}


def moved(pose, by):
    """The pose with the changes of ``by`` added."""
    out = {}
    for name, values in pose.items():
        more = by.get(name, [])
        size = max(len(values), len(more))
        out[name] = [a + b for a, b in zip(values + [0] * (size - len(values)), list(more) + [0] * (size - len(more)))]
    return out


def held(pose, entry, start):
    """A clip that goes through ``entry`` (tick, pose, ease) and then breathes in ``pose``."""
    breath = moved(pose, {"root": [0, 0, 0, 0, 0.25, 0], "body": [1.5, 0, 0], "R": [-2, 0, 1], "RF": [2, 0, 0],
                          "L": [-2, 0, -1], "LF": [2, 0, 0], "eyes": [0, 0, 0, 0, -0.25, 0], "item": [0, 0, 1]})
    keys = entry + [(start, pose, IN_OUT), (start + BREATH // 2, breath, IN_OUT), (start + BREATH, pose, IN_OUT)]
    clip = {part: [(t, p[key], ease) for t, p, ease in keys] for part, key in PARTS.items()}
    clip.update({foot: [(0, at)] for foot, at in FEET.items()})
    clip["eyes"] = {"right_arm": [(t, p["eyes"], ease) for t, p, ease in keys],
                    "item": [(t, p["item"], ease) for t, p, ease in keys]}
    clip.update({"length": start + BREATH, "loop_from": start, "layer": "upper"})
    return clip


for kind, guard in GUARDS.items():
    # Up in two ticks, a little too far, and it settles.
    low = moved(guard, {"root": [0, -4, 0, 0, -0.9, 0.3], "body": [-3, 6, 0], "R": [26, 6, -14], "RF": [18, 0, 0],
                        "L": [26, -6, 14], "LF": [28, 0, 0], "eyes": [-10, -6, -10, 3, -3.5, 1], "item": [8, 0, -24]})
    over = moved(guard, {"body": [-3, 0, 0], "R": [-7, 0, 0], "L": [-7, 0, 0], "eyes": [3, 0, 2, 0, 0.7, -0.3], "item": [0, 0, 4]})
    CLIPS["guard_" + kind] = held(guard, [(0, low, "linear"), (2, over, OUTWARD)], 5)

    # The blow drives the weapon and the shoulders back; the feet hold.
    struck = moved(guard, {"root": [-11, 4, 0, 0, 0.5, 2.4], "body": [-13, 5, 0], "R": [24, 0, 0], "RF": [-12, 0, 0],
                           "L": [24, 0, 0], "LF": [-12, 0, 0], "eyes": [9, -3, -6, 1.2, -1.2, 2.2], "item": [10, 0, -6]})
    if kind == "heavy":
        # So wide a blade would hide the next blow if it rose.
        struck.update({"eyes": moved(guard, {"eyes": [4, -2, 1, 0.8, -1.6, 1.8]})["eyes"], "item": moved(guard, {"item": [5, 0, 0]})["item"]})
    CLIPS["guard_%s_block" % kind] = held(guard, [(0, guard, "linear"), (1.3, struck, OUTWARD),
                                                  (3, moved(struck, {"body": [1, 0, 0]}), "linear")], 7)

    # Into the blow and out with it: the weapon sweeps from the chest to the side and the body goes along.
    if kind == "normal":
        meet = {"root": [3, -6, 0, 0, 0.2, -1.4], "body": [4, -10, 0], "R": [-18, -8, 0], "RF": [24, 0, 0], "eyes": [-8, 8, 6, -2, 0.6, -3], "item": [-6, 0, 12]}
        turned = {"root": [1, 24, 0, 0, 0.4, -1.2], "body": [-2, 34, 4], "R": [-34, 58, -38], "RF": [26, 0, 0], "L": [30, -10, -18], "LF": [30, 0, 0],
                  "eyes": [2, -22, -26, 7, 1.6, -2], "item": [-10, 0, -78]}
    elif kind == "heavy":
        meet = {"root": [3, -6, 0, 0, 0.2, -1.4], "body": [4, -10, 0], "R": [-14, -4, 0], "RF": [20, 0, 0], "L": [-14, 0, 0], "LF": [20, 0, 0],
                "eyes": [-8, 6, 4, -1.5, 0.6, -3], "item": [-6, 0, 10]}
        turned = {"root": [1, 24, 0, 0, 0.4, -1.2], "body": [-4, 34, 4], "R": [-62, 28, -44], "RF": [24, 14, 0], "L": [-40, -20, 14], "LF": [6, 0, 0],
                  "eyes": [6, -18, -18, 5, 2.6, -2], "item": [-6, 0, -84]}
    else:
        meet = {"root": [3, 0, 0, 0, 0.2, -1.4], "body": [6, 0, 0], "R": [-22, -6, 0], "RF": [24, 0, 0], "L": [-22, 6, 0], "LF": [24, 0, 0],
                "eyes": [-8, 4, 4, -1, 0.6, -3], "item": [-6, 0, 8]}
        turned = {"root": [2, 0, 0, 0, 0.6, -1.4], "body": [-14, 0, 0], "R": [-44, 66, -10], "RF": [54, 0, 0], "L": [-44, -66, 10], "LF": [54, 0, 0],
                  "eyes": [2, -20, -24, 6, 1.4, -2], "item": [-10, 0, -76]}
    turned = moved(guard, turned)
    CLIPS["guard_%s_parry" % kind] = held(guard, [(0, guard, "linear"), (0.8, moved(guard, meet), OUTWARD), (2.6, turned, OUTWARD),
                                                  (5.5, moved(turned, {"body": [0, 2, 0]}), "linear")], 10)

# Thrown open: the arms fly apart, a step back to stay up, and slowly together again.
CLIPS["guard_break"] = {
    "length": 20, "layer": "upper",
    "root": [(0, [2, 10, 0, 0, 1.4, 0]), (2, [-16, 8, 3, 0, 1.6, 3.6], OUTWARD), (6, [-12, 6, 2, 0, 2.2, 3.2]),
             (12, [8, 2, 0, 0, 2.6, 0.6], IN_OUT), (20, [0, 0, 0, 0, 0.2, 0], IN_OUT)],
    "body": [(0, [4, -6, 0]), (2, [-20, 14, 5], OUTWARD), (6, [-15, 12, 4]), (12, [22, 4, 0], IN_OUT), (20, [0, 0, 0], IN_OUT)],
    "right_arm": [(0, [-50, -20, 30]), (2.2, [-104, 74, -14], OUTWARD), (6, [-92, 66, -6]), (12, [-14, 10, 22], IN_OUT), (20, [-6, 0, 4], IN_OUT)],
    "right_forearm": [(0, [-58, 0, 0]), (2.2, [-16, 0, 0], OUTWARD), (6, [-24, 0, 0]), (12, [-16, 0, 0], IN_OUT), (20, [-12, 0, 0], IN_OUT)],
    "left_arm": [(0, [-30, 20, -20]), (2, [-86, -72, 8], OUTWARD), (6, [-72, -62, 0]), (12, [-10, 0, -24], IN_OUT), (20, [-4, 0, -4], IN_OUT)],
    "left_forearm": [(0, [-80, 0, 0]), (2, [-18, 0, 0], OUTWARD), (6, [-30, 0, 0]), (12, [-18, 0, 0], IN_OUT), (20, [-12, 0, 0], IN_OUT)],
    "right_foot": [(0, [-2.8, 0, 3.4]), (1, [-2.9, 1.8, 5]), (2.4, [-3, 0, 7.4], INWARD), (12, [-3, 0, 7.4]), (14, [-2.6, 1, 4]),
                   (16, [-1.9, 0, 0.6]), (20, [-1.9, 0, 0])],
    "left_foot": [(0, [2.6, 0, -3.2]), (7, [2.6, 0, -3.2]), (9, [2.5, 0.8, -1.6]), (11, [2.3, 0, 0]), (20, [1.9, 0, 0])],
    "eyes": {
        "right_arm": [(0, [-4, 8, 14, -4, 2.4, -1]), (2, [10, -14, -20, 3, 3.6, 0], OUTWARD), (6, [7, -12, -18, 3, 2.8, 0]),
                      (12, [-8, -4, -6, 2, -3.4, 0], IN_OUT), (20, [0, 0, 0, 0, 0, 0], IN_OUT)],
        "item": [(0, [-6, 65, 28]), (2.2, [14, 50, -46], OUTWARD), (6, [10, 46, -40]), (12, [-18, 0, -6], IN_OUT), (20, [0, 0, 0], IN_OUT)],
    },
}

# The slash meets a wall: the blade jumps back over the shoulder and drags the arm along.
CLIPS["sword_bounce"] = {
    "length": 12, "layer": "upper",
    "root": [(0, [4, -14, 0, 0, 1.6, -2.4]), (1.6, [-8, 22, 2, 0, 1.4, 1.8], OUTWARD), (4, [-6, 20, 2, 0, 1.6, 1.6]), (12, [0, 0, 0, 0, 0.2, 0], IN_OUT)],
    "body": [(0, [10, -8, -4]), (1.6, [-12, 24, 5], OUTWARD), (4, [-9, 22, 4]), (12, [0, 0, 0], IN_OUT)],
    "right_arm": [(0, [-60, 0, 20]), (1.6, [-118, 66, -10], OUTWARD), (4, [-110, 62, -6]), (12, [-10, 0, 5], IN_OUT)],
    "right_forearm": [(0, [-14, 0, -20]), (1.8, [-34, 0, 0], OUTWARD), (4, [-42, 0, 0]), (12, [-12, 0, 0], IN_OUT)],
    "left_arm": [(0, [0, 0, -30]), (1.6, [-52, -16, -40], OUTWARD), (4, [-46, -14, -36]), (12, [-4, 0, -4], IN_OUT)],
    "left_forearm": [(0, [-40, 0, 0]), (1.6, [-30, 0, 0], OUTWARD), (12, [-12, 0, 0], IN_OUT)],
    "right_foot": [(0, [-2.8, 0, -4]), (1.2, [-2.8, 1.6, 0]), (2.6, [-2.8, 0, 3.6], INWARD), (8, [-2.8, 0, 3.6]), (9.6, [-2.4, 0.8, 1.8]), (11, [-1.9, 0, 0]),
                   (12, [-1.9, 0, 0])],
    "left_foot": [(0, [2.6, 0, 3]), (1.6, [2.6, 0, -1.6], OUTWARD), (12, [1.9, 0, 0], IN_OUT)],
    "eyes": {
        "right_arm": [(0, [-14, 8, 8, -3, 2, -4]), (1.6, [12, -8, -10, 1, 3.6, 0], OUTWARD), (4, [10, -7, -9, 1, 3, 0]), (12, [0, 0, 0, 0, 0, 0], IN_OUT)],
        "item": [(0, [-24, 0, 10]), (1.6, [18, 45, -34], OUTWARD), (4, [14, 42, -30]), (12, [0, 0, 0], IN_OUT)],
    },
}

# The finisher: a coil, then a whole turn to the left with the blade at arm's length, which arrives as the chest faces
# the enemy again, and a deep brake. -360 and 0 are the same pose: the count starts over unseen before the clip fades.
TURN = [(0, 6), (2, 44, OUTWARD), (3.2, -40), (4.4, -190), (6, -352), (7.6, -408, OUTWARD), (10, -396, IN_OUT), (10.01, -36), (16, 0, IN_OUT)]
CLIPS["sword_critical"] = {
    "length": 16, "contact": 6, "layer": "upper",
    "root": [(t, [x, yaw, 0, 0, y, z], *ease) for (t, yaw, *ease), (x, y, z) in zip(TURN, [
        (0, 0.8, 0), (-4, 3, 1.4), (2, 2, 0.4), (4, 1, -0.4), (8, 2.4, -2.4), (12, 4, -3), (10, 3.6, -2.6), (10, 3.6, -2.6), (0, 0.2, 0)])],
    # It looks at the enemy, lets go of it in the turn and finds it again.
    "head": [(0, [0, 0, 0]), (2.8, [0, 0, 0]), (4.4, [0, -190, 0]), (5.4, [0, -360, 0]), (10, [0, -360, 0]), (10.01, [0, 0, 0]), (16, [0, 0, 0])],
    "body": [(0, [4, 6, 0]), (2, [6, 30, 4], OUTWARD), (4.4, [6, 10, 0]), (6, [10, -10, -4]), (7.6, [16, -30, -6], OUTWARD), (10, [14, -26, -5], IN_OUT),
             (16, [0, 0, 0], IN_OUT)],
    "right_arm": [(0, [-50, 10, 20]), (2, [-56, 62, 56], OUTWARD), (3.2, [-33, 74, 63]), (4.4, [-30, 58, 62]), (6, [-33, 75, 65]),
                  (7.6, [-52, 100, 61], OUTWARD), (10, [-48, 92, 58], IN_OUT), (16, [-8, 0, 5], IN_OUT)],
    "right_forearm": [(0, [-50, 0, 0]), (2, [-56, -30, 0], OUTWARD), (3.2, [-8, -48, 0]), (4.4, [-11, -44, 0]), (6, [-34, -54, 0]), (7.6, [-66, -56, 0], OUTWARD),
                      (10, [-62, -48, 0], IN_OUT), (16, [-12, 0, 0], IN_OUT)],
    "left_arm": [(0, [-30, 0, -14]), (2, [-70, -20, -14], OUTWARD), (4.4, [-20, 0, -70]), (6, [24, 0, -62], OUTWARD), (7.6, [48, 0, -48], OUTWARD),
                 (10, [40, 0, -40], IN_OUT), (16, [-4, 0, -4], IN_OUT)],
    "left_forearm": [(0, [-40, 0, 0]), (2, [-60, 0, 0], OUTWARD), (4.4, [-20, 0, 0]), (7.6, [-40, 0, 0], IN_OUT), (16, [-12, 0, 0], IN_OUT)],
    "eyes": {
        "right_arm": [(0, [0, 0, 0, 0, 0, 0]), (2, [4, -14, -12, 2, 3, 0], OUTWARD), (4.6, [-6, -34, -16, 8, 2.6, -1], IN_OUT),
                      (6, [-16, 4, 4, -4, 2.4, -6]), (7.4, [-16, 30, 14, -12, 2.4, -5], OUTWARD), (10, [-14, 28, 14, -11.5, 1.8, -4], IN_OUT),
                      (16, [0, 0, 0, 0, 0, 0], IN_OUT)],
        "item": [(0, [0, 0, 0]), (2, [0, 45, -48], OUTWARD), (4.6, [-20, 0, -72], IN_OUT), (6, [-50, 0, 10]), (7.4, [-46, 0, 78], OUTWARD), (10, [-38, 0, 70], IN_OUT),
                 (16, [0, 0, 0], IN_OUT)],
    },
}


def pivoting(clip, right, left):
    """Feet that go round with the hips: each key of ``right`` and ``left`` is where the foot is seen from them."""
    from player_clips import sample
    turns = [(k[0], [k[1][1]], *k[2:]) for k in clip["root"]]
    for name, keys in (("right_foot", right), ("left_foot", left)):
        out = []
        for i in range(2 * clip["length"] + 1):
            x, y, z = sample(keys, i / 2)
            a = math.radians(sample(turns, i / 2)[0])
            out.append((i / 2, [x * math.cos(a) + z * math.sin(a), y, -x * math.sin(a) + z * math.cos(a)]))
        clip[name] = out


pivoting(CLIPS["sword_critical"],
         [(0, [-2.4, 0, 1]), (2, [-2.8, 0, 3]), (3, [-2.6, 1.6, 1.4]), (4.4, [-2.4, 0.2, 0]), (6, [-3, 0, -4]), (10, [-3, 0, -4.6]), (12, [-2.6, 0.8, -2.4]),
          (14, [-1.9, 0, 0]), (16, [-1.9, 0, 0])],
         [(0, [2.2, 0, -1]), (2, [2.6, 0, -2]), (4.4, [2, 0, 0]), (5.2, [2.4, 0.9, 2]), (6.2, [2.8, 0, 4.6]), (10, [2.8, 0, 5]), (12.5, [2.4, 0.4, 2.4]),
          (15, [1.9, 0, 0]), (16, [1.9, 0, 0])])

if __name__ == "__main__":
    for name in sys.argv[1:] or CLIPS:
        write(name, CLIPS[name])
