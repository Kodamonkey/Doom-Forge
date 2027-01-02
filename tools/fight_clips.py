"""Writes the clips of the sword with the new core, and those of a hand that holds on to something.

    python tools/fight_clips.py [name ...]

Same units as player_clips.py, which writes the files. A key here is a whole pose: how the hips and the chest are turned,
where the fist is and where the blade points, from the eyes: degrees to the right of straight ahead, and up. "edge" is the
way the edge goes, said alike. Arm, elbow and wrist are worked out from there, with a shoulder that gives as Joint.shoulder
does in the game.

Between two poses every joint goes on its own: the hips first and the wrist last, each as fast as the whip of a strike
wants it, and all of them exactly where the pose says at the contact. The chest hardly turns on the hips, or the waist
would open: they turn together. A foot is where it is put down until it is lifted.
"""
import math
import sys

from arms_clips import add, angles, cross, dot, times, turned_back, unit
from player_clips import CLIPS as OLD, GROUND, IN_OUT, INWARD, OUTWARD, apply, matrix, sample, undo, write

CLIPS = {}
STEP = 0.25
UPPER, FORE, SHOULDER = 4.0, 4.5, (5.0, 2.0, 0.0)
WAIST = [0, 12, 0]

# How Minecraft holds a weapon, in the forearm: along the blade, and across its flat side. As BladeReach has it.
_HELD = times(times(times(matrix(-90, 0, 0), matrix(0, 180, 0)), matrix(0, -90, 0)), matrix(0, 0, 55))
BLADE, FLAT = unit(apply(_HELD, [1, 1, 0])), unit(apply(_HELD, [0, 0, 1]))

# What the wrist gives, and what it costs to ask for it.
BACK, AHEAD, ASIDE = -35, 95, 35


def to(right, up):
    a, b = math.radians(right), math.radians(up)
    return [-math.sin(a) * math.cos(b), -math.sin(b), -math.cos(a) * math.cos(b)]


def shoulder(way):
    """Where a shoulder goes with an upper arm along ``way``: up with a raised arm, ahead or back with it."""
    return [0, -1.2 * max(0, -way[1]), way[2]]


def minus(a, b):
    return add(a, b, -1)


def torso(hips, chest):
    return times(matrix(*hips[:3]), matrix(*chest[:3]))


def socket(hips, chest, side):
    """Of the shoulder at rest, seen from the chest as it is turned."""
    hung = [SHOULDER[0] * side, SHOULDER[1] - WAIST[1], 0]
    return minus(apply(turned_back(torso(hips, chest)), minus(WAIST, [-c for c in list(hips[3:]) + [0] * (6 - len(hips))])), [-c for c in hung])


def reach(hips, chest, side, fist, elbow, fold=None):
    """
    Upper arm and forearm with the fist there, both as turns, seen from the chest. ``elbow`` is the way it goes, and with
    ``fold`` the fist is only the way to go, as far as an elbow bent so much lets it.
    """
    body = torso(hips, chest)
    hip = add(WAIST, (list(hips[3:]) + [0, 0, 0])[:3])
    goal = add(undo(body, minus(fist, hip)), [SHOULDER[0] * side, SHOULDER[1] - 12, 0], -1)
    bend = undo(body, elbow)
    give = [0, 0, 0]
    for _ in range(12):
        way = minus(goal, give)
        far = max(1.5, min(math.sqrt(dot(way, way)), UPPER + FORE - 0.06))
        if fold is not None:
            far = math.sqrt(UPPER ** 2 + FORE ** 2 + 2 * UPPER * FORE * math.cos(math.radians(fold)))
        way = unit(way)
        along = (UPPER ** 2 - FORE ** 2 + far ** 2) / (2 * far)
        out = unit(add(bend, way, -dot(bend, way)))
        upper = unit(add([c * along for c in way], out, math.sqrt(max(0, UPPER ** 2 - along ** 2))))
        give = [(a + b) / 2 for a, b in zip(give, shoulder(upper))]
    fore = unit(minus([c * far for c in way], [c * UPPER for c in upper]))
    # The elbow folds ahead: the forearm is always in front of the upper arm.
    front = unit(add(fore, upper, -dot(fore, upper)))
    back = [-c for c in front]
    first = turned_back((cross(upper, back), upper, back))
    second = times(first, matrix(-math.degrees(math.acos(max(-1, min(1, dot(upper, fore))))), 0, 0))
    return first, second


def wrists(fore, blade, edge, lean=0.5):
    """
    The ways of putting the blade there, in the chest's view: [cost, how far the forearm is twisted, the turn of the wrist].
    The flat side is across the way the edge goes, unless the hand would have to break for it: ``lean`` is what that costs.
    """
    flat = unit(cross(blade, add(edge, blade, -dot(edge, blade))))
    best = {}
    for face in (1, -1):
        n = [c * face for c in flat]
        item = times(turned_back((blade, n, cross(blade, n))), (BLADE, FLAT, cross(BLADE, FLAT)))
        here = times(turned_back(fore), item)
        for roll in range(-60, 61, 8):
            # About the blade itself.
            rolled = times(here, about(BLADE, roll))
            for twist in range(-110, 111, 5):
                x, y, z = angles(times(matrix(0, -twist, 0), rolled), [40, 0, 0])
                over = max(0, x - AHEAD, BACK - x) + max(0, abs(y) - ASIDE) + max(0, abs(z) - ASIDE)
                cost = y * y + 1.5 * z * z + 0.12 * twist * twist + lean * roll * roll + 900 * over
                near = round(twist / 20)
                if near not in best or cost < best[near][0]:
                    best[near] = (cost, twist, [x, y, z], over)
    return list(best.values())


def smoothest(keys, uppers, ways):
    """One way of each, so that from one to the next the hand does not go round for nothing and the blade sweeps straight across."""
    bodies = [torso(k["hips"], k["chest"]) for k in keys]
    paths = [(w[0], [w]) for w in ways[0]]
    for n in range(1, len(ways)):
        # The path of the blade half way, which is all that the joints do by themselves.
        body = halfway(bodies[n - 1], bodies[n])
        arm = times(body, halfway(uppers[n - 1], uppers[n]))
        a, b = to(*keys[n - 1]["blade"]), to(*keys[n]["blade"])
        straight = unit(add(a, b)) if dot(a, b) > -0.9 else None
        next_paths = []
        for w in ways[n]:
            best = None
            for cost, path in paths:
                last = path[-1]
                cost += w[0] + 0.5 * off(last[4], w[4]) ** 2 + 0.2 * off(last[5], w[5]) ** 2
                if straight and (best is None or cost < best[0]):
                    blade = apply(times(arm, times(halfway(last[4], w[4]), halfway(last[5], w[5]))), BLADE)
                    cost += 4 * math.degrees(math.acos(max(-1, min(1, dot(blade, straight))))) ** 2
                if best is None or cost < best[0]:
                    best = (cost, path + [w])
            next_paths.append(best)
        paths = next_paths
    path = min(paths, key=lambda p: p[0])[1]
    for n, w in enumerate(path):
        if w[3] > 1:
            print("  pose %d: a wrist that breaks: %s" % (n, [round(c) for c in w[2]]))
    return path


def halfway(a, b):
    turn = times(turned_back(a), b)
    if off(a, b) > 178:
        return a
    return times(a, turned([c / 2 for c in spin(turn)]))


def off(a, b):
    """Degrees between two turns."""
    return math.degrees(math.acos(max(-1, min(1, (sum(a[i][k] * b[i][k] for i in range(3) for k in range(3)) - 1) / 2))))


def about(axis, degrees):
    a = math.radians(degrees)
    x, y, z = unit(axis)
    c, s, k = math.cos(a), math.sin(a), 1 - math.cos(a)
    return ((c + x * x * k, x * y * k - z * s, x * z * k + y * s), (y * x * k + z * s, c + y * y * k, y * z * k - x * s),
            (z * x * k - y * s, z * y * k + x * s, c + z * z * k))


def solved(keys):
    """The turns of an arm with a weapon at each pose: the upper arm, the forearm and the wrist."""
    uppers, ways = [], []
    for key in keys:
        hips, chest = key["hips"], key["chest"]
        first, second = reach(hips, chest, -1, key["hand"], key.get("elbow", [-0.7, 0.6, 0.5]), key.get("fold"))
        back = turned_back(torso(hips, chest))
        uppers.append(first)
        ways.append([(*w, times(times(turned_back(first), second), matrix(0, w[1], 0)), matrix(*w[2]))
                     for w in wrists(second, apply(back, to(*key["blade"])), apply(back, to(*key["edge"])), key.get("lean", 0.5))])
    return [(first, way[4], way[5]) for first, way in zip(uppers, smoothest(keys, uppers, ways))]


# --- From pose to pose. Everything keeps its speed through a key, and nothing goes past one that it turns back at.

def spin(m):
    """A turn as its axis, as long as its degrees."""
    c = max(-1, min(1, (m[0][0] + m[1][1] + m[2][2] - 1) / 2))
    angle = math.degrees(math.acos(c))
    axis = [m[2][1] - m[1][2], m[0][2] - m[2][0], m[1][0] - m[0][1]]
    if angle > 179:
        raise ValueError("half a turn in one go: put a key between")
    return [0, 0, 0] if angle < 1e-6 else [a * angle for a in unit(axis)]


def turned(v):
    n = math.sqrt(dot(v, v))
    return matrix(0, 0, 0) if n < 1e-9 else about(v, n)


def slopes(ticks, steps):
    """The speed at each key, given what there is from each one to the next."""
    out = [[0] * len(steps[0])]
    for i in range(1, len(steps)):
        a, b = [c / (ticks[i] - ticks[i - 1]) for c in steps[i - 1]], [c / (ticks[i + 1] - ticks[i]) for c in steps[i]]
        na, nb = math.sqrt(dot(a, a)), math.sqrt(dot(b, b))
        same = dot(a, b) / (na * nb) if na > 1e-6 and nb > 1e-6 else 0
        fast = 0 if same <= 0 else same * 2 * na * nb / (na + nb)
        out.append([c * fast for c in unit(add([c / max(na, 1e-6) for c in a], [c / max(nb, 1e-6) for c in b]))] if fast else [0] * len(a))
    return out + [[0] * len(steps[0])]


def between(ticks, steps, speeds, tick):
    """Which stretch this tick is in, and how much of it is done."""
    i = max(0, min(len(steps) - 1, sum(1 for t in ticks if t <= tick) - 1))
    wide = ticks[i + 1] - ticks[i]
    s = max(0, min(1, (tick - ticks[i]) / wide))
    h1, h2, h3 = s * (1 - s) ** 2 * wide, s * s * (3 - 2 * s), s * s * (s - 1) * wide
    return i, [a * h1 + p * h2 + b * h3 for a, p, b in zip(speeds[i], steps[i], speeds[i + 1])]


def smooth(keys, ticks):
    """Numbers."""
    at = [k[0] for k in keys]
    steps = [minus(b[1], a[1]) for a, b in zip(keys, keys[1:])]
    speeds = [[0] * len(steps[0]) for _ in keys]
    for c in range(len(steps[0])):
        for k, s in enumerate(slopes(at, [[step[c]] for step in steps])):
            speeds[k][c] = s[0]
    out = []
    for t in ticks:
        i, done = between(at, steps, speeds, t)
        out.append((t, add(keys[i][1], done)))
    return out


def smooth_turns(keys, ticks, near):
    """Turns, written as angles that go on from ``near``."""
    at = [k[0] for k in keys]
    steps = [spin(times(turned_back(a[1]), b[1])) for a, b in zip(keys, keys[1:])]
    speeds = slopes(at, steps)
    out = []
    for t in ticks:
        i, done = between(at, steps, speeds, t)
        near = angles(times(keys[i][1], turned(done)), near)
        out.append((t, near))
    return out


# How much before or after the pose each joint gets there, in ticks: gathering, and following through.
WHIP = {"hips": (-0.5, -0.2), "chest": (-0.25, 0), "arm": (0, 0), "fore": (0.12, 0.15), "wrist": (0.25, 0.3), "free": (-0.1, 0.9)}
# HalfMix: what the torso takes of the hips that it does not follow.
HIPS_IN_TORSO = 0.5


def left_arm(key):
    """The turns of the arm without a weapon: to a place, or as its angles say."""
    if "left" in key:
        return bare(key["hips"], key["chest"], *key["left"])
    return matrix(*key["free"][0]), matrix(key["free"][1], 0, 0)


def bare(hips, chest, fist, elbow=(0.7, 0.6, 0.5)):
    first, second = reach(hips, chest, 1, fist, elbow)
    return first, times(turned_back(first), second)


def gesture(*poses, **rest):
    """Worked out when it is written: it takes a while."""
    return lambda: drawn(*poses, **rest)


def lent(pose, within):
    """What the clip has to say of the chest for it to be seen like that: HalfMix gives it that share, and half of its hips."""
    _, base, share = within
    half = [HIPS_IN_TORSO * math.degrees(math.sin(math.radians(a))) for a in pose["hips"][:3]]
    return [(c - (1 - share) * b) / share - h for c, b, h in zip(pose["chest"], base, half)] + [0, 0, 0]


def drawn(length, contact, keys, feet=None, whip=1, hold=(), within=None, step=STEP, **rest):
    """
    A clip from its poses by tick. A pose has hips, chest, hand, blade and edge; the other arm is ``free``, its angles and how
    much its elbow folds, or ``left``, where its fist is and the way its elbow goes; and ``legs``, if the feet are on nothing:
    for the right one and for the left one how far the thigh swings, to the side too, and how the knee folds.

    hold: (from, to, where) for the left fist, which does not move from there whatever the rest does: where it is and the way
    its elbow goes, or what says it for a tick.
    within: (hips, chest, share): the feet are in something that holds the body like this and gives this share of the torso to
    the hands. The chest of a pose is then the one that is seen on those hips, and its own hips only what comes after; not in
    one that says ``out``, when the feet have let go.
    """
    ticks = [i * step for i in range(int(length / step) + 1)]
    last = len(keys) - 1

    def when(i, part):
        t = keys[i][0]
        if i in (0, last) or t == contact or keys[i][1].get("still"):
            return t
        late = t + whip * WHIP[part][0 if contact < 0 or t < contact else 1]
        return min(late, length - 0.3) if t > contact else late

    def track(part, value):
        return [(when(i, part), value(k[1])) for i, k in enumerate(keys)]

    seen = [{**k[1], "hips": within[0]} if within and not k[1].get("out") else k[1] for k in keys]
    arms, lefts = solved(seen), [left_arm(k) for k in seen]
    held = lambda part, n, of=arms: [(when(i, part), a[n]) for i, a in enumerate(of)]
    full = lambda v: list(v) + [0] * (6 - len(v))
    clip = {
        "length": length, "layer": "full",
        "root": smooth(track("hips", lambda p: full(p["hips"])), ticks),
        "body": smooth(track("chest", lambda p: full(p["chest"]) if not within or p.get("out") else lent(p, within)), ticks),
        "right_arm": smooth_turns(held("arm", 0), ticks, [-40, 0, 0]),
        "right_forearm": smooth_turns(held("fore", 1), ticks, [-40, 0, 0]),
        "right_item": smooth_turns(held("wrist", 2), ticks, [40, 0, 0]),
        "left_arm": smooth_turns(held("free", 0, lefts), ticks, [-20, 0, 0]),
        "left_forearm": smooth_turns(held("free", 1, lefts), ticks, [-40, 0, 0]),
    }
    for start, end, where in hold:
        near = [None, None]
        for i, t in enumerate(ticks):
            if start <= t <= end:
                hips = clip["root"][i][1]
                place = where(t) if callable(where) else where
                for n, (part, turn) in enumerate(zip(("left_arm", "left_forearm"), bare(hips, clip["body"][i][1], *place))):
                    near[n] = angles(turn, near[n] or clip[part][i][1])
                    clip[part][i] = (t, near[n])
    if "legs" in keys[0][1]:
        for side, n in (("right", 0), ("left", 3)):
            clip[side + "_leg"] = smooth(track("hips", lambda p: [p["legs"][n], 0, p["legs"][n + 1]]), ticks)
            clip[side + "_shin"] = smooth(track("chest", lambda p: [p["legs"][n + 2], 0, 0]), ticks)
    if contact >= 0:
        clip["contact"] = contact
    if feet:
        clip["right_foot"], clip["left_foot"] = (f if len(f[0]) == 2 else standing(f, length) for f in feet)
        clip["step"] = min(step, STEP / 2)
    clip.update(rest)
    return clip


def standing(places, length, lift=1.8):
    """
    A foot by where it is put down: (from, to, x, z), and in between it goes through the air. It is up before it goes ahead and
    there before it comes down, so that it never slides. ``from`` above 0 or ``to`` under the length is a foot in the air there.
    """
    out = []
    for (_, off, x, z, *h), (on, _, x2, z2, *_) in zip(places, places[1:]):
        off, on = round(off / STEP) * STEP, round(on / STEP) * STEP
        high, edge = h[0] if h else lift, STEP / (on - off)
        for i in range(round(1 / edge) + 1):
            u = i * edge
            way = 0 if u <= edge else 1 if u >= 1 - edge else (lambda s: s * s * (3 - 2 * s))((u - edge) / (1 - 2 * edge))
            out.append((off + (on - off) * u, [x + (x2 - x) * way, high * math.sin(math.pi * u) ** 0.55 if 0 < u < 1 - 1e-9 else 0, z + (z2 - z) * way]))
    return out or [(0, [places[0][2], 0, places[0][3]])]


# --- In first person, as eye_hands.py explains: (tick, [x, y, z, right, up, flat], ease). At the contact the blade crosses the
# middle of the view.

def sooner(keys):
    """A tick before: from down on the floor there is less of it to gather."""
    return [(t * 2 / 3 if t <= 3 else t - 1, *key) for t, *key in keys]


LOW = {"right_arm": [4, 0, 6, 0.6, -1.6, 0], "item": [-8, 0, 0]}
EYES = {
    # Raised on the right and down across the whole view; the way back; and over the head.
    "sword_cut_1": OLD["sword_slash_1"]["eyes"], "sword_cut_2": OLD["sword_slash_2"]["eyes"], "sword_cut_3": OLD["sword_slash_3"]["eyes"],
    # Round over the left shoulder, and back at the height of the neck.
    "sword_answer": {"right": [
        (0, [0.16, -0.24, -0.82, -50, 62, 8]), (1, [-0.16, -0.24, -0.8, -96, 34, 14], OUTWARD), (2, [0.16, -0.35, -0.84, -34, 52, -4], INWARD),
        (3.2, [0.42, -0.25, -0.84, 64, 40, -26], OUTWARD), (4.6, [0.48, -0.23, -0.82, 72, 42, -26], OUTWARD), (9, None, IN_OUT)]},
    # Level: held out to the right, and across to the left at the height of the chest.
    "dash_hit": {"right": [
        (0, [0.58, -0.42, -0.76, 34, 72, -20]), (1.4, [0.5, -0.38, -0.78, 80, 30, -26], OUTWARD), (3, [0.2, -0.3, -0.84, -46, 42, -4], INWARD),
        (4.4, [-0.2, -0.31, -0.84, -90, 20, 14], OUTWARD), (6.5, [-0.18, -0.34, -0.84, -88, 20, 14]), (11, None, IN_OUT)]},
    # From the hip up and forward, with the point ahead.
    "roll_hit": {"right": [
        (0, [0.56, -0.54, -0.66, 30, 58, -10]), (1.6, [0.6, -0.5, -0.62, 44, 56, -20], OUTWARD), (3, [0.2, -0.32, -0.96, -30, 42, -4], INWARD),
        (4.4, [0.16, -0.25, -1.02, -30, 44, -4], OUTWARD), (6, [0.26, -0.36, -0.9, -14, 54, -4], IN_OUT), (10, None, IN_OUT)]},
    # From low on the right, up across the middle and over the head.
    "launch": {"right": [
        (0, [0.58, -0.44, -0.74, 34, 60, -20]), (1.8, [0.56, -0.6, -0.72, 40, -8, -40], OUTWARD), (2.2, [0.55, -0.6, -0.74, 38, -6, -40]),
        (4, [0.26, -0.36, -0.9, -16, 40, -24], INWARD), (5.4, [0.14, -0.08, -0.86, -40, 86, -30], OUTWARD), (8, [0.16, -0.1, -0.84, -36, 84, -30]),
        (13, None, IN_OUT)]},
    # Level, a little downwards, to the left; and back, rising to the right.
    "air_slash_1": {"right": [
        (0, [0.58, -0.42, -0.76, 34, 72, -20]), (1.4, [0.52, -0.3, -0.78, 62, 48, -28], OUTWARD), (1.7, [0.52, -0.3, -0.78, 62, 48, -28]),
        (3, [0.22, -0.29, -0.84, -44, 44, -4], INWARD), (4.2, [-0.16, -0.36, -0.84, -86, 18, 14], OUTWARD), (5.4, [-0.2, -0.4, -0.82, -88, 14, 16]),
        (7, [-0.2, -0.4, -0.8, -84, 26, 14], IN_OUT)]},
    "air_slash_2": {"right": [
        (0, [-0.2, -0.4, -0.8, -84, 26, 14]), (1.4, [-0.24, -0.42, -0.8, -90, 12, 16], OUTWARD), (1.7, [-0.24, -0.42, -0.8, -90, 12, 16]),
        (3, [0.16, -0.34, -0.84, -36, 50, -4], INWARD), (4.2, [0.42, -0.22, -0.84, 58, 48, -26], OUTWARD), (5.6, [0.48, -0.2, -0.82, 66, 50, -26]),
        (8, [0.5, -0.28, -0.8, 58, 58, -28], IN_OUT)]},
    # Over the head, and down through the middle.
    "slam": {"right": [
        (0, [0.5, -0.26, -0.8, 58, 56, -28]), (2.2, [0.34, -0.08, -0.82, 18, 84, -20], OUTWARD), (2.7, [0.34, -0.07, -0.82, 18, 84, -20]),
        (4, [0.17, -0.21, -0.86, -28, 48, -4], INWARD), (5.4, [-0.08, -0.41, -0.86, -66, 6, 12], OUTWARD), (8, [-0.08, -0.4, -0.86, -68, 10, 12], IN_OUT),
        (12, None, IN_OUT)]},
    # From the left to the right, level.
    "wall_hit": {"right": [
        (0, [-0.1, -0.42, -0.8, -70, 26, 10]), (1.4, [-0.24, -0.36, -0.8, -90, 14, 10], OUTWARD), (1.7, [-0.24, -0.36, -0.8, -90, 14, 10]),
        (3, [0.16, -0.3, -0.84, -30, 44, -4], INWARD), (4.2, [0.44, -0.3, -0.84, 58, 40, -20], OUTWARD), (5.6, [0.5, -0.3, -0.82, 66, 42, -20]),
        (9, [0.56, -0.42, -0.76, 40, 66, -20], IN_OUT)]},
    # The point first, from the hip, and it stays in while they go down.
    "silent_behind": {"right": [
        (0, [0.56, -0.5, -0.66, 10, 40, -10]), (2.4, [0.58, -0.52, -0.56, 8, 34, -14], OUTWARD), (4, [0.2, -0.32, -1, -28, 34, -4], INWARD),
        (5.8, [0.2, -0.42, -0.94, -26, 40, -4], OUTWARD), (7.2, [0.44, -0.46, -0.72, 4, 50, -10], IN_OUT), (9, None, IN_OUT)]},
    # Held high with the point down, and straight into them.
    "silent_above": {"right": [
        (0, [0.46, -0.02, -0.8, -46, 0, -8]), (2.3, [0.38, 0.26, -0.58, -44, -18, -6], OUTWARD), (4, [0.27, 0.1, -0.78, -52, -36, -6], INWARD),
        (5.6, [0.26, 0.01, -0.8, -52, -40, -6], OUTWARD), (7.2, [0.4, -0.16, -0.84, -40, 8, -10], IN_OUT), (9, None, IN_OUT)]},
    # Up over the edge, and back out with whoever was there.
    "silent_ledge": {"right": [
        (0, [0.56, -0.54, -0.7, 30, 20, -20]), (2, [0.56, -0.6, -0.64, 20, 30, -20], OUTWARD), (4, [0.2, -0.35, -0.94, -18, 57, -4], INWARD),
        (5.8, [0.6, -0.34, -0.74, 84, 20, -30], OUTWARD), (9, [0.56, -0.42, -0.76, 40, 66, -20], IN_OUT)]},
    # The blade comes from behind, out of view, and goes across.
    "silent_trail": {"right": [
        (0, [0.6, -0.46, -0.7, 50, 40, -20]), (2.4, [0.66, -0.42, -0.6, 100, 14, -26], OUTWARD), (4, [0.2, -0.28, -0.88, -46, 34, -4], INWARD),
        (5.4, [-0.2, -0.3, -0.84, -90, 18, 14], OUTWARD), (6.4, [-0.18, -0.34, -0.84, -88, 20, 14]), (9, None, IN_OUT)]},
    # Out of the way while the other hand holds on.
    "ledge": {part: [(0, [0] * len(to_)), (4, to_, "ease_out"), (44, to_)] for part, to_ in LOW.items()},
}
EYES["slide_hit"] = {"right": sooner(EYES["dash_hit"]["right"])}


# --- The chain. From high on the right, back from the left, and down through the middle.

GUARD = {"hips": [3, 18, 0, 0, 0.8, 0], "chest": [5, 4, 0], "hand": [-6.2, 9, -3.6], "blade": [-22, 28], "edge": [0, -90],
         "free": ([13, 3, -19], -70)}
LOW_LEFT = {"hips": [5, -24, 0, 0, 1.6, -1.6], "chest": [7, -3, -1], "hand": [3.6, 10.4, -5.6], "blade": [-78, 14], "edge": [-170, 0],
            "elbow": [-0.5, 0.8, -0.1], "free": ([24, 0, -26], -48)}
HIGH_RIGHT = {"hips": [0, 20, 0, 0, 1.2, -1.4], "chest": [-2, 4, 1], "hand": [-9, 2.6, -1.6], "blade": [118, 48], "edge": [30, 20],
              "elbow": [-0.9, 0.5, 0.3], "free": ([-34, 6, -24], -52)}

CLIPS["sword_cut_1"] = gesture(8, 3, [
    (0, {**GUARD, "edge": [0, -90]}),
    (1.6, {"hips": [-3, 36, 0, 0, 1.4, 1], "chest": [-7, 4, 1], "hand": [-7.6, -1.6, 4.8], "blade": [152, 42], "edge": [60, 40],
           "elbow": [-1, 0.1, 0.4], "free": ([-22, -6, -44], -66)}),
    (3, {"hips": [10, -20, 0, 0, 2.5, -3.2], "chest": [7, -4, -1], "hand": [-2, 7, -16], "fold": 36, "blade": [-4, 2], "edge": [-90, -34],
         "elbow": [-0.8, 0.7, 0.2], "free": ([6, 4, -42], -56)}),
    (4.3, {"hips": [13, -36, 0, 0, 3.1, -3.4], "chest": [7, -4, -1], "hand": [5.6, 12, -9], "fold": 30, "blade": [-92, -26], "edge": [-150, -30],
           "elbow": [-0.5, 0.8, -0.1], "free": ([34, 2, -44], -42)}),
    (8, LOW_LEFT)],
    feet=([(0, 1.15, -2.4, 2.4), (2.6, 8, -2.8, -6.6)], [(0, 8, 2.4, 3)]), layer="upper", eyes=EYES["sword_cut_1"])

CLIPS["sword_cut_2"] = gesture(8, 3, [
    (0, LOW_LEFT),
    (1.6, {"hips": [8, -38, 0, 0, 2.6, -0.6], "chest": [7, -4, -1], "hand": [6.6, 7.4, -2.2], "blade": [-146, 4], "edge": [-60, 0],
           "elbow": [-0.4, 0.5, -0.9], "free": ([30, 4, -14], -62)}),
    (3, {"hips": [7, 2, 0, 0, 2.2, -3], "chest": [5, 3, 0], "hand": [-3, 6.6, -16], "fold": 36, "blade": [-2, 6], "edge": [90, 14],
         "elbow": [-0.7, 0.8, -0.1], "free": ([0, 0, -36], -50)}),
    (4.3, {"hips": [3, 30, 0, 0, 2.2, -3], "chest": [-1, 4, 1], "hand": [-11, 5, -7], "fold": 30, "blade": [96, 16], "edge": [150, 30],
           "elbow": [-0.8, 0.7, 0.3], "free": ([-40, 0, -50], -34)}),
    (8, HIGH_RIGHT)],
    feet=([(0, 1.2, -2.8, -6.6), (2.6, 6, -2.8, -8), (7.4, 8, -2.6, -4.4)], [(0, 8, 2.4, 3)]), layer="upper", eyes=EYES["sword_cut_2"])

CLIPS["sword_cut_3"] = gesture(12, 5, [
    (0, HIGH_RIGHT),
    (3.2, {"hips": [-9, 16, 0, 0, 0.6, 2], "chest": [-8, 3, 0], "hand": [-3.6, -6.6, 2.4], "blade": [172, 26], "edge": [180, 64],
           "elbow": [-0.9, -0.3, -0.5], "free": ([-96, -10, -26], -36)}),
    (5, {"hips": [14, -10, 0, 0, 2.8, -3.8], "chest": [8, -3, 0], "hand": [-2, 6, -17], "fold": 34, "blade": [-2, 10], "edge": [0, -80],
         "elbow": [-0.8, 0.7, 0.1], "free": ([-20, 0, -36], -40)}),
    (6.4, {"hips": [22, -14, 0, 0, 3.6, -4], "chest": [10, -3, 0], "hand": [0, 16, -12], "fold": 25, "blade": [-8, -44], "edge": [0, -134],
           "elbow": [-0.7, 0.6, 0.3], "free": ([38, 0, -42], -46)}),
    (8.4, {"hips": [19, -12, 0, 0, 3.2, -3.4], "chest": [9, -3, 0], "hand": [-0.4, 15.6, -11.6], "fold": 32, "blade": [-8, -38], "edge": [0, -128],
           "elbow": [-0.7, 0.6, 0.3], "free": ([30, 0, -36], -50), "still": True}),
    (12, GUARD)],
    feet=([(0, 2.4, -2.6, -4.4, 3.4), (4.8, 8.6, -2.7, -8), (10.2, 12, -2.4, 2.4)], [(0, 10.3, 2.4, 3), (11.7, 12, 2.4, -2.4)]), layer="upper", eyes=EYES["sword_cut_3"])

# The turn of the edge after a parry: the blade goes round over the left shoulder and comes back at the height of the neck.
CLIPS["sword_answer"] = gesture(9, 2, [
    (0, {"hips": [3, -12, 0, 0, 1.2, 0], "chest": [4, -3, 0], "hand": [-1.6, 4.6, -7.4], "blade": [-62, 56], "edge": [-120, 20],
         "elbow": [-0.8, 0.7, 0], "free": ([-30, 10, -20], -70)}),
    (1, {"hips": [3, -28, 0, 0, 1.6, -1], "chest": [4, -4, 0], "hand": [2.2, 2.6, -6], "blade": [-132, 30], "edge": [150, -10],
         "elbow": [-0.8, 0.3, -0.5], "free": ([10, 8, -18], -72)}),
    (2, {"hips": [9, -4, 0, 0, 2.4, -3.4], "chest": [6, 3, 0], "hand": [-3, 5, -17], "fold": 38, "blade": [-2, 4], "edge": [90, -16],
         "elbow": [-0.8, 0.7, 0], "free": ([8, 0, -34], -54)}),
    (3.4, {"hips": [6, 26, 0, 0, 2.5, -3.6], "chest": [3, 4, 1], "hand": [-11, 9, -8], "fold": 30, "blade": [98, -18], "edge": [160, -24],
           "elbow": [-0.8, 0.5, 0.4], "free": ([-36, 0, -52], -36)}),
    (9, GUARD)],
    feet=([(0, 0.25, -2.6, -3), (1.75, 5.75, -2.8, -7), (7.5, 9, -2.4, 2.4)], [(0, 7.5, 2.4, 2.6), (8.75, 9, 2.4, -2.4)]), blend=1.5, layer="upper",
    eyes=EYES["sword_answer"])

# Out of the dash, with the hips already low: level, from behind the right hip to past the left one.
CLIPS["dash_hit"] = gesture(11, 3, [
    (0, {"hips": [20, 12, 0, 0, 3, -1], "chest": [7, 2, 0], "hand": [-8, 11.6, 3.4], "blade": [150, -34], "edge": [60, 0],
         "elbow": [-0.8, 0, 0.8], "free": ([34, 0, -30], -30)}),
    (1.6, {"hips": [14, 38, 0, 0, 3.8, -0.8], "chest": [6, 4, 1], "hand": [-8.4, 8.8, 4.6], "blade": [140, 2], "edge": [70, 0],
           "elbow": [-1, 0, 0.5], "free": ([-44, -8, -24], -58)}),
    (2.35, {"hips": [16, 8, 0, 0, 4.1, -2.4], "chest": [7, 0, 0], "hand": [-9, 9.4, -5], "blade": [84, 0], "edge": [-8, 0],
            "elbow": [-0.9, 0.5, 0.5], "free": ([-24, -4, -36], -54), "still": True}),
    (3, {"hips": [17, -18, 0, 0, 4.2, -3.6], "chest": [7, -4, -1], "hand": [-2, 10, -18], "fold": 32, "blade": [-4, 1], "edge": [-90, -3],
         "elbow": [-0.8, 0.7, 0.2], "free": ([0, 0, -46], -46)}),
    (4.5, {"hips": [14, -42, 0, 0, 4.4, -4], "chest": [6, -4, -1], "hand": [7, 10.5, -9], "fold": 28, "blade": [-104, 3], "edge": [-166, 6],
           "elbow": [-0.4, 0.9, -0.3], "free": ([44, 0, -52], -34)}),
    (6.6, {"hips": [11, -38, 0, 0, 3.8, -3.4], "chest": [5, -4, 0], "hand": [7, 10, -8], "fold": 42, "blade": [-110, 8], "edge": [-172, 6],
           "elbow": [-0.4, 0.9, -0.3], "free": ([36, 0, -42], -38), "still": True}),
    (11, GUARD)],
    feet=([(0, 0, -2.4, -3), (2.7, 7, -2.8, -8.8), (9, 11, -2.4, 2.4)], [(0, 9.2, 2.6, 5.2), (10.7, 11, 2.4, -2.4)]), blend=1.5, eyes=EYES["dash_hit"])

# Out of the ball, with the left knee all but on the ground: the point goes up and forward from the hip.
CLIPS["roll_hit"] = gesture(10, 3, [
    (0, {"hips": [8, 24, 0, 0, 4.4, 1], "chest": [7, 4, 0], "hand": [-7, 12.6, 1.4], "blade": [14, -6], "edge": [0, -96],
         "elbow": [-0.5, 0.2, 1], "free": ([-60, -8, -14], -70)}),
    (1.7, {"hips": [9, 34, 0, 0, 4.5, 0.4], "chest": [7, 4, 0], "hand": [-7, 12.8, 3.4], "blade": [6, -8], "edge": [0, -98],
           "elbow": [-0.4, -0.1, 1], "free": ([-66, -10, -18], -44)}),
    (3, {"hips": [15, -26, 0, 0, 4.8, -4], "chest": [6, -4, 0], "hand": [-1.6, 7.4, -18], "fold": 28, "blade": [-3, 22], "edge": [0, -68],
         "elbow": [-0.6, 0.8, 0], "free": ([20, 0, -44], -40)}),
    (4.4, {"hips": [16, -32, 0, 0, 4.4, -4.4], "chest": [5, -4, 0], "hand": [-1.2, 5.6, -18], "fold": 18, "blade": [-3, 27], "edge": [0, -63],
           "elbow": [-0.6, 0.8, 0], "free": ([36, 0, -48], -30)}),
    (6, {"hips": [11, -18, 0, 0, 3.4, -3], "chest": [5, -4, 0], "hand": [-3.4, 8.4, -10], "blade": [-8, 20], "edge": [0, -70],
         "elbow": [-0.7, 0.7, 0.2], "free": ([26, 0, -36], -40)}),
    (10, GUARD)],
    feet=([(0, 1.2, -2.4, -4), (2.7, 6.4, -2.7, -8.8), (8.2, 10, -2.4, 2.4)], [(0, 8.4, 2.6, 5), (9.8, 10, 2.4, -2.4)]), blend=2.5, eyes=EYES["roll_hit"])

# From low behind the right hip and up through the middle: the knees give first, and the whole body goes up with the blade.
CLIPS["launch"] = gesture(13, 4, [
    (0, {"hips": [4, 12, 0, 0, 1.6, 0], "chest": [5, 3, 0], "hand": [-7.2, 11.4, 0], "blade": [30, -30], "edge": [90, -40],
         "elbow": [-0.7, 0.2, 0.8], "free": ([-20, 0, -12], -30)}),
    (2.2, {"hips": [18, 34, 0, 0, 4.8, 0.8], "chest": [7, 4, 1], "hand": [-7, 15.6, 2.6], "blade": [150, -36], "edge": [0, -50],
           "elbow": [-0.8, 0, 0.7], "free": ([-56, -10, -16], -60)}),
    (4, {"hips": [3, -8, 0, 0, 1.6, -3], "chest": [2, -4, 0], "hand": [-2.5, 9, -16], "fold": 32, "blade": [-4, -2], "edge": [0, 88],
         "elbow": [-0.7, 0.7, 0.3], "free": ([14, 0, -36], -44)}),
    (5.5, {"hips": [-9, -20, 0, 0, 0.5, -3.2], "chest": [-7, -3, 0], "hand": [-4, -9, -8], "fold": 30, "blade": [-20, 76], "edge": [180, 10],
           "elbow": [-0.8, -0.2, -0.6], "free": ([40, 0, -46], -28)}),
    (8, {"hips": [-7, -17, 0, 0, 0.7, -2.8], "chest": [-6, -3, 0], "hand": [-4, -9, -8], "fold": 40, "blade": [-26, 78], "edge": [180, 8],
         "elbow": [-0.8, -0.2, -0.6], "free": ([32, 0, -38], -34), "still": True}),
    (13, GUARD)],
    feet=([(0, 1.9, -2.4, 2.2), (3.5, 9.2, -2.8, -6.2), (11, 13, -2.4, 2.4)], [(0, 11.1, 2.5, 2.6), (12.7, 13, 2.4, -2.4)]), eyes=EYES["launch"])

# Behind somebody who knows nothing: the left hand takes the shoulder and the point goes in under the other one. It holds
# them while they go down.
CLIPS["silent_behind"] = gesture(9, 4, [
    (0, {"hips": [10, 20, 0, 0, 3, 0.6], "chest": [7, 4, 0], "hand": [-7, 11.4, 0.6], "blade": [6, 2], "edge": [0, -88],
         "elbow": [-0.5, 0.3, 0.9], "left": ([4.4, 7.6, -8.4], [0.8, 0.8, 0.2])}),
    (2.4, {"hips": [13, 30, 0, 0, 3.2, -1.4], "chest": [7, 4, 0], "hand": [-7, 10.8, 1.8], "blade": [2, 8], "edge": [0, -82],
           "elbow": [-0.5, 0, 1], "left": ([3.6, 3, -12.6], [0.8, 0.8, 0])}),
    (4, {"hips": [18, -6, 0, 0, 2.6, -5.4], "chest": [7, -3, 0], "hand": [-3, 8.4, -18], "fold": 44, "blade": [-8, 22], "edge": [0, -68],
         "elbow": [-0.7, 0.7, 0.3], "left": ([3.8, 2.4, -14.6], [0.8, 0.8, 0])}),
    (5.8, {"hips": [20, -2, 0, 0, 4, -4.8], "chest": [7, -2, 0], "hand": [-3, 9.8, -13], "blade": [-8, 26], "edge": [0, -64],
           "elbow": [-0.7, 0.7, 0.3], "left": ([3.6, 5, -13.6], [0.8, 0.8, 0])}),
    (7.2, {"hips": [14, 16, 0, 0, 3, -2.6], "chest": [6, 2, 0], "hand": [-6.4, 10.8, -3.6], "blade": [-6, 8], "edge": [0, -82],
           "elbow": [-0.5, 0.4, 0.9], "free": ([-40, 0, -24], -44)}),
    (9, GUARD)],
    feet=([(0, 1.5, -2.6, 3.4), (3.5, 6, -2.8, -8.2), (7.5, 9, -2.4, 2.4)], [(0, 7.5, 2.6, 0.6), (8.75, 9, 2.4, -2.4)]), eyes=EYES["silent_behind"])

# Sitting up out of the slide: flat, all the way round and a hand over the ground. The feet let go of the slide after it.
SLIDING = ([-52, 14, 0, 0, 8.3, 0], [4, -24, 0], 0.7)
CLIPS["slide_hit"] = gesture(10, 2, [
    (0, {"hips": [20, 20, 0, 0, 5, 0], "chest": [30, -8, 0], "hand": [-10, 15, -3], "blade": [34, -14], "edge": [90, 0],
         "elbow": [-0.8, -0.2, 0.7], "free": ([81, 0, -30], -28)}),
    (0.9, {"hips": [20, 20, 0, 0, 5, 0], "chest": [34, 8, 0], "hand": [-12, 15.6, 0], "fold": 50, "blade": [100, -4], "edge": [170, 0],
           "elbow": [-0.6, -0.5, 0.7], "free": ([81, 0, -30], -28), "still": True}),
    (1.45, {"hips": [20, 8, 0, 0, 5, -0.5], "chest": [40, -10, 0], "hand": [-9.4, 16.6, -7], "fold": 40, "blade": [50, -4], "edge": [-40, 0],
            "elbow": [-0.8, -0.1, 0.5], "free": ([76, 0, -32], -28), "still": True}),
    (2, {"hips": [20, -4, 0, 0, 5, -1], "chest": [44, -28, 0], "hand": [-3.4, 17.6, -12], "fold": 34, "blade": [-2, -3], "edge": [-90, 0],
         "elbow": [-0.8, 0.2, 0.3], "free": ([70, 0, -34], -28)}),
    (3.3, {"hips": [20, -28, 0, 0, 4.6, -1.6], "chest": [42, -40, 0], "hand": [6, 16.4, -9], "fold": 30, "blade": [-92, 1], "edge": [-170, 4],
           "elbow": [-0.5, 0.5, 0.2], "free": ([56, 0, -40], -30)}),
    (5.4, {"hips": [15, -32, 0, 0, 3.6, -1.6], "chest": [6, -4, 0], "hand": [5.6, 11.4, -6.4], "blade": [-96, 4], "edge": [-170, 4],
           "elbow": [-0.5, 0.8, -0.1], "free": ([40, 0, -44], -36), "out": True}),
    (10, {**GUARD, "out": True})],
    within=SLIDING, feet=([(0, 7, -2.7, -5.4), (8.6, 10, -2.4, 2.4)], [(0, 8.7, 2.6, 3.6), (9.9, 10, 2.4, -2.4)]), eyes=EYES["slide_hit"])

# In the air the knees are up and the hips turn alone: from right to left, level, and the legs go the other way.
CLIPS["air_slash_1"] = gesture(7, 3, [
    (0, {"hips": [6, 14, 0], "chest": [5, 3, 0], "hand": [-7.4, 7, -3], "blade": [10, 40], "edge": [90, 30],
         "free": ([-30, 0, -20], -30), "legs": (-30, 3, 44, 0, -3, 40)}),
    (1.5, {"hips": [4, 42, 0, 0, -0.6, 0], "chest": [3, 4, 1], "hand": [-12, 0.6, 5], "fold": 66, "blade": [138, 14], "edge": [62, 0],
           "elbow": [-1, 0, 0.4], "free": ([-58, -12, -28], -56), "legs": (-76, 6, 94, 16, -6, 62)}),
    (2.35, {"hips": [9, 0, 0, 0, -0.6, 0], "chest": [6, 0, 0], "hand": [-12, 3.6, -6], "fold": 46, "blade": [78, 7], "edge": [-12, -4],
            "elbow": [-0.9, 0.5, 0.5], "free": ([-34, -6, -38], -52), "legs": (-60, 6, 80, -4, -7, 66), "still": True}),
    (3, {"hips": [13, -20, 0, 0, -0.6, 0], "chest": [7, -4, -1], "hand": [-2, 6, -16], "fold": 34, "blade": [-4, -2], "edge": [-90, -10],
         "elbow": [-0.8, 0.7, 0.2], "free": ([0, 0, -50], -46), "legs": (-44, 6, 64, -22, -8, 72)}),
    (4.4, {"hips": [14, -44, 0, 0, -0.4, 0], "chest": [7, -4, -1], "hand": [7, 9, -9], "fold": 30, "blade": [-100, -12], "edge": [-164, -14],
           "elbow": [-0.4, 0.9, -0.2], "free": ([40, 0, -56], -34), "legs": (-22, 6, 48, -52, -8, 78)}),
    (7, {"hips": [6, -28, 0], "chest": [6, -4, -1], "hand": [3.8, 9.4, -5.6], "blade": [-82, 12], "edge": [-170, 0],
         "elbow": [-0.5, 0.8, -0.1], "free": ([24, 0, -34], -42), "legs": (-34, 4, 54, -34, -5, 62)})], eyes=EYES["air_slash_1"])

# And back, rising to the right.
CLIPS["air_slash_2"] = gesture(8, 3, [
    (0, {"hips": [6, -28, 0], "chest": [6, -4, -1], "hand": [3.8, 9.4, -5.6], "blade": [-82, 12], "edge": [-170, 0],
         "elbow": [-0.5, 0.8, -0.1], "free": ([24, 0, -34], -42), "legs": (-34, 4, 54, -34, -5, 62)}),
    (1.5, {"hips": [9, -48, 0, 0, -0.4, 0], "chest": [7, -4, -1], "hand": [6.4, 8, -2], "blade": [-148, -6], "edge": [-62, 0],
           "elbow": [-0.4, 0.6, -0.8], "free": ([32, 4, -20], -56), "legs": (-14, 6, 50, -60, -7, 86)}),
    (3, {"hips": [6, 4, 0, 0, -0.8, 0], "chest": [4, 4, 0], "hand": [-3, 5, -16], "fold": 36, "blade": [-2, 6], "edge": [90, 18],
         "elbow": [-0.7, 0.8, -0.1], "free": ([-14, 0, -44], -46), "legs": (-54, 7, 76, -20, -7, 62)}),
    (4.4, {"hips": [-2, 38, 0, 0, -1, 0], "chest": [-4, 4, 1], "hand": [-11, -1, -6], "fold": 30, "blade": [100, 30], "edge": [150, 44],
           "elbow": [-0.8, 0.6, 0.3], "free": ([-50, 0, -58], -30), "legs": (-86, 7, 98, 14, -6, 44)}),
    (8, {"hips": [0, 20, 0], "chest": [-2, 4, 1], "hand": [-9, 2.4, -1.6], "blade": [120, 48], "edge": [30, 20],
         "elbow": [-0.9, 0.5, 0.3], "free": ([-34, 6, -28], -46), "legs": (-40, 4, 52, 0, -4, 46)})], eyes=EYES["air_slash_2"])

# The blade over the head and the heels behind, and everything comes down at once.
CLIPS["slam"] = gesture(12, 4, [
    (0, {"hips": [0, 12, 0], "chest": [-2, 4, 1], "hand": [-8.4, 1.6, -2], "blade": [120, 56], "edge": [30, 20],
         "elbow": [-0.9, 0.5, 0.3], "free": ([-50, 0, -24], -44), "legs": (-20, 3, 50, -8, -3, 50)}),
    (2.4, {"hips": [-18, 8, 0, 0, -1, 0], "chest": [-8, 3, 0], "hand": [-3.4, -7.4, 2], "blade": [172, 22], "edge": [180, 68],
           "elbow": [-0.9, -0.3, -0.5], "free": ([-112, -10, -18], -36), "legs": (28, 4, 98, 36, -5, 92)}),
    (4, {"hips": [24, -6, 0], "chest": [8, -3, 0], "hand": [-2, 5, -17], "fold": 34, "blade": [-2, 4], "edge": [0, -86],
         "elbow": [-0.8, 0.7, 0.1], "free": ([-34, 0, -36], -40), "legs": (-56, 4, 58, -16, -5, 30)}),
    (5.4, {"hips": [31, -10, 0, 0, 0.8, 0], "chest": [9, -3, 0], "hand": [0, 17, -12], "fold": 24, "blade": [-6, -42], "edge": [0, -132],
           "elbow": [-0.7, 0.6, 0.3], "free": ([42, 0, -48], -40), "legs": (-72, 4, 62, -10, -5, 42)}),
    (8, {"hips": [24, -8, 0, 0, 0.8, 0], "chest": [8, -3, 0], "hand": [-0.4, 16, -12], "fold": 34, "blade": [-6, -38], "edge": [0, -128],
         "elbow": [-0.7, 0.6, 0.3], "free": ([32, 0, -40], -44), "legs": (-56, 4, 54, -8, -5, 36), "still": True}),
    (12, {**GUARD, "hips": [3, 18, 0, 0, 0.4, 0], "legs": (-12, 3, 34, -18, -3, 26)})], eyes=EYES["slam"])

# From above, with both knees on their chest: the point goes straight down, and the other hand leans on them to get up.
CLIPS["silent_above"] = gesture(9, 4, [
    (0, {"hips": [8, 6, 0], "chest": [5, 2, 0], "hand": [-6.6, 3, -4], "blade": [-10, -20], "edge": [0, -110], "lean": 0.05,
         "elbow": [-1, 0.2, 0.3], "free": ([-60, 0, -30], -40), "legs": (-50, 4, 70, -44, -4, 76)}),
    (2.3, {"hips": [-10, 8, 0, 0, -1, 0], "chest": [-6, 3, 0], "hand": [-4, -5.4, -3.4], "blade": [-4, -46], "edge": [0, -136], "lean": 0.05,
           "elbow": [-1, -0.1, 0.1], "free": ([-120, 0, -24], -40), "legs": (-92, 7, 104, -88, -7, 108)}),
    (4, {"hips": [26, -4, 0, 0, 1, -1], "chest": [8, -2, 0], "hand": [-2.4, 11, -11], "blade": [-4, -76], "edge": [0, -166], "lean": 0.05,
         "elbow": [-0.9, 0, 0.4], "left": ([4.4, 12.4, -11.6], [0.9, 0.2, 0.3]), "legs": (-112, 8, 126, -108, -8, 124)}),
    (5.6, {"hips": [30, -4, 0, 0, 1.6, -1], "chest": [8, -2, 0], "hand": [-2.4, 13, -11], "blade": [-4, -78], "edge": [0, -168], "lean": 0.05,
           "elbow": [-0.9, 0, 0.4], "left": ([4.4, 13.6, -11.4], [0.9, 0.2, 0.3]), "legs": (-116, 8, 130, -112, -8, 128)}),
    (7.2, {"hips": [20, 6, 0, 0, 1.4, 0], "chest": [7, 2, 0], "hand": [-6.4, 9, -7], "blade": [-6, -30], "edge": [0, -120], "lean": 0.05,
           "elbow": [-0.9, 0.2, 0.5], "free": ([-30, 0, -30], -40), "legs": (-76, 5, 92, -50, -5, 86)}),
    (9, {**GUARD, "legs": (-12, 3, 40, -26, -3, 36)})], eyes=EYES["silent_above"])

# Through the air to somebody, long and flat, with the blade behind; it passes them by with a cut at the throat.
CLIPS["silent_trail"] = gesture(9, 4, [
    (0, {"hips": [22, 16, 0, 0, 1, 0], "chest": [7, 3, 0], "hand": [-7.6, 9.4, 1], "blade": [120, -24], "edge": [60, 0],
         "elbow": [-0.7, 0.2, 0.8], "free": ([-50, 0, -20], -40)}),
    (1.9, {"hips": [50, 34, 0, 0, -1, 0], "chest": [8, 4, 0], "hand": [-9, 7.4, 3.4], "blade": [150, 2], "edge": [74, 0],
           "elbow": [-0.9, 0, 0.6], "free": ([-110, -10, -12], -24)}),
    (2.85, {"hips": [47, 26, 0, 0, -0.6, -0.4], "chest": [8, 2, 0], "hand": [-16, 6, -3], "fold": 26, "blade": [118, 2], "edge": [28, 0],
           "elbow": [-0.5, 0.2, 0.9], "free": ([-96, -8, -20], -28), "still": True}),
    (3.3, {"hips": [42, 12, 0, 0, 0, -1], "chest": [8, 0, 0], "hand": [-11, 6, -12], "fold": 24, "blade": [76, 3], "edge": [-4, 0],
           "elbow": [-0.9, 0.4, 0.5], "free": ([-70, -6, -30], -36), "still": True}),
    (4, {"hips": [32, -18, 0, 0, 1.6, -3], "chest": [8, -4, 0], "hand": [-2, 6, -20], "fold": 30, "blade": [-4, 2], "edge": [-90, 2],
         "elbow": [-0.8, 0.7, 0.2], "free": ([6, 0, -50], -34)}),
    (5.4, {"hips": [20, -40, 0, 0, 4, -3.4], "chest": [7, -4, 0], "hand": [7, 9, -11], "fold": 30, "blade": [-100, 4], "edge": [-166, 6],
           "elbow": [-0.4, 0.9, -0.2], "free": ([48, 0, -52], -30)}),
    (9, GUARD)],
    feet=([(0, [-2.4, 0, -4]), (1.6, [-2.4, 7, 5]), (2.6, [-2.4, 7, 5]), (4, [-2.8, 1, -8.6]), (4.6, [-2.8, 0, -8.6]), (7, [-2.8, 0, -8.6]),
           (7.15, [-2.7, 0.8, -8.4]), (7.8, [-2.6, 1.6, -3]), (8.4, [-2.4, 0.8, 2.2]), (8.5, [-2.4, 0, 2.4]), (9, [-2.4, 0, 2.4])],
          [(0, [2.4, 1.6, 3]), (0.3, [2.4, 2.2, 4]), (2, [2.4, 7, 9]), (3, [2.4, 6, 9]), (4.4, [2.6, 1, 5.4]), (4.7, [2.6, 0, 5.4]), (7.5, [2.6, 0, 5.4]), (7.65, [2.5, 0.8, 5]), (8.1, [2.4, 1.2, 1]),
           (8.6, [2.4, 0.6, -2.2]), (8.75, [2.4, 0, -2.4]), (9, [2.4, 0, -2.4])]),
    eyes=EYES["silent_trail"])

# --- Hanging by the left hand from an edge: the feet are 1.58 blocks under it and the body 0.32 from the wall.
WALL_Z, EDGE = -5.46, 24 - 1.58 * 16 / 0.9375
ON_THE_EDGE = ([4.6, EDGE + 0.4, WALL_Z + 1], [0.9, 0.5, 0.5])
HANGING = {"hips": [-4, 8, 2], "chest": [2, 6, 0], "hand": [-8.6, 10.6, 3.6], "blade": [150, -62], "edge": [90, 0], "lean": 0.02,
           "elbow": [-0.6, 0.2, 0.9], "left": ON_THE_EDGE, "legs": (6, 3, 20, -6, -3, 36)}

# It sways a little, with the weapon hanging out of the way.
CLIPS["ledge"] = gesture(44, -1, [
    (0, {**HANGING, "hips": [-2, 4, 2, 0, 1.5, 0], "legs": (-34, 3, 50, -20, -3, 44)}), (4, HANGING),
    (24, {**HANGING, "hips": [-4, 10, -2, 0, 0.4, 0], "chest": [3, 8, 1], "hand": [-8.8, 10.8, 3.2], "blade": [146, -64],
          "legs": (10, 5, 16, -2, -1, 40)}),
    (44, HANGING)],
    whip=0, step=2, hold=[(0, 44, lambda t: ON_THE_EDGE)], loop_from=4, eyes=EYES["ledge"])

# From an edge, with one hand: round over the left shoulder and wide open to the right, away from the wall.
ON_A_LEDGE = ([-4, 8, 2, 0, 0, 0], [2, 6, 0], 0.7)
CLIPS["wall_hit"] = gesture(9, 3, [
    (0, {**HANGING, "blade": [140, -50]}),
    (1.5, {**HANGING, "hips": [-4, 2, 2], "chest": [4, -6, 2], "hand": [-3, -2.4, 2], "blade": [-166, 50], "edge": [110, 34], "lean": 0.1,
           "elbow": [-1, 0, 0.3], "legs": (0, 3, 30, -4, -5, 44)}),
    (3, {**HANGING, "hips": [-6, 16, 3, 0, -1, 0], "chest": [2, 30, -3], "hand": [-16, 4, 4], "fold": 36, "blade": [104, -4], "edge": [180, -24],
         "lean": 0.1, "elbow": [-0.5, 0.9, 0.3], "legs": (12, 6, 20, -12, -6, 44)}),
    (4.4, {**HANGING, "hips": [-6, 24, 3, 0, -1, 0], "chest": [0, 40, -5], "hand": [-11, 9, 10], "fold": 24, "blade": [172, -30], "edge": [-120, -30],
           "lean": 0.05, "elbow": [-0.5, 0.7, 0], "legs": (16, 7, 16, -16, -6, 40)}),
    (9, HANGING)],
    within=ON_A_LEDGE, hold=[(0, 9, lambda t: ON_THE_EDGE)], eyes=EYES["wall_hit"])

# Up from the edge into whoever stands on it, and down with them over the shoulder. The other hand never lets go.
CLIPS["silent_ledge"] = gesture(9, 4, [
    (0, HANGING),
    (2, {**HANGING, "hips": [-4, 14, 2, 0, 0.6, 0], "chest": [6, 22, 1], "hand": [-8.4, 9.6, 2.4], "blade": [60, 20], "edge": [0, -70], "lean": 0.05,
         "elbow": [-0.6, 0.2, 0.9], "legs": (-10, 4, 46, -24, -4, 62)}),
    (4, {**HANGING, "hips": [-6, 2, 2, 0, -1.6, 0], "chest": [-4, 4, -3], "hand": [-6.4, -9, -5], "fold": 20, "blade": [-8, 62], "edge": [180, 28],
         "lean": 0.05, "elbow": [-0.8, 0.3, -0.3], "legs": (14, 4, 8, 6, -4, 14)}),
    (5.8, {**HANGING, "hips": [-4, 18, 2, 0, 0.4, 0], "chest": [4, 34, 2], "hand": [-15, 2, 5], "fold": 34, "blade": [132, 24], "edge": [170, -40],
           "lean": 0.05, "elbow": [-0.6, 0.7, 0.4], "legs": (-6, 6, 40, -20, -6, 58)}),
    (9, HANGING)],
    within=ON_A_LEDGE, hold=[(0, 9, lambda t: ON_THE_EDGE)], eyes=EYES["silent_ledge"])


def climbed(t):
    """Where the edge is in the model as it goes up, and then ahead: LedgeMotion.climb."""
    return EDGE + (24 - EDGE) * min(t, 5) / 5, WALL_Z + 4.78 * max(0, t - 5)


def pushed(t):
    """The left hand as they go up: it stays on the stone, and its arm straightens over it."""
    done = min(1, t / 3.25)
    return [4.6, climbed(t)[0] + 0.4 - 0.9 * done, WALL_Z + 1 - 1.4 * done], [0.9, 0.5 - 0.3 * t, 0.5]


# Up in five ticks, pushing with both arms, and ahead in three: the right foot is on the stone at the seventh.
CALM = {"hips": [1, 6, 0, 0, 0.3, 0], "chest": [2, 0, 0], "hand": [-7.6, 11.4, -2.2], "blade": [26, -36], "edge": [0, -126],
        "elbow": [-0.5, 0.3, 1], "free": ([-2, 0, -7], -16)}
CLIPS["climb_up"] = gesture(12, -1, [
    (0, HANGING),
    (1.6, {"hips": [10, 2, 0, 0, 0.6, 0.6], "chest": [7, 0, 0], "hand": [-6.6, climbed(1.6)[0] - 1.6, -5.6], "blade": [34, 6], "edge": [0, -84], "lean": 0.05,
           "elbow": [-0.9, 0.3, 0.6], "left": pushed(1.6), "legs": (-30, 4, 58, 4, -3, 30)}),
    (3.25, {"hips": [44, 0, 0, 0, 0, 0], "chest": [10, 0, 0], "hand": [-6.6, climbed(3.25)[0] - 1.4, -7], "blade": [40, 2], "edge": [0, -88], "lean": 0.05,
            "elbow": [-0.9, -0.2, 0.6], "left": pushed(3.25), "legs": (-92, 5, 100, -20, -3, 30)}),
    (5, {"hips": [40, -4, 0, 0, 1, 0], "chest": [9, 0, 0], "hand": [-8, 14.4, -6], "blade": [34, -6], "edge": [0, -96], "lean": 0.05,
         "elbow": [-0.8, 0, 0.8], "free": ([10, 0, -20], -24), "legs": (-128, 5, 108, -18, -3, 44)}),
    (7, {"hips": [20, -4, 0, 0, 2.4, 0], "chest": [7, 0, 0], "hand": [-8, 12, -3], "blade": [30, -14], "edge": [0, -104], "lean": 0.05,
         "elbow": [-0.7, 0.1, 0.9], "free": ([24, 0, -24], -30), "legs": (-82, 4, 76, 2, -3, 52)}),
    (9.5, {"hips": [6, 2, 0, 0, 0.8, 0], "chest": [4, 0, 0], "hand": [-7.8, 11.6, -2], "blade": [28, -28], "edge": [0, -118], "lean": 0.05,
           "elbow": [-0.6, 0.2, 1], "free": ([0, 0, -14], -24), "legs": (-28, 2, 30, -20, -2, 44)}),
    (12, {**CALM, "legs": (-9, 1, 16, -9, -1, 16)})],
    hold=[(0, 3.25, pushed)], whip=0)

# Over something low without stopping: on the left hand, with the body laid over it and the legs to the other side.
CLIPS["vault"] = gesture(11, -1, [
    (0, {"hips": [14, 0, 4, 0, 0.6, 0], "chest": [7, 0, 0], "hand": [-7.6, 9.6, -2], "blade": [30, 20], "edge": [0, -70], "lean": 0.05,
         "free": ([-50, 0, -14], -30), "legs": (-40, 4, 50, 14, -2, 50)}),
    (1.3, {"hips": [24, -6, 28, 0, 1.6, 0], "chest": [8, -3, 2], "hand": [-10, 5, -2], "blade": [80, 34], "edge": [0, -56], "lean": 0.05,
           "elbow": [-0.8, 0.6, 0.4], "left": ([9.6, 18.4, -8.6], [0.9, 0, 0.6]), "legs": (-76, 8, 84, -50, 4, 84)}),
    (2.6, {"hips": [14, -10, 52, 0, 4, 0], "chest": [6, -3, 3], "hand": [-10, 2, 0], "blade": [104, 42], "edge": [0, -48], "lean": 0.05,
           "elbow": [-0.6, 0.9, 0.4], "left": ([12.4, 22.4, -4], [0.9, 0, 0.8]), "legs": (-70, 12, 66, -66, 10, 66)}),
    (4.2, {"hips": [4, -8, 50, 0, 3.8, 0], "chest": [4, -2, 3], "hand": [-10, 2, 1], "blade": [110, 38], "edge": [0, -52], "lean": 0.05,
           "elbow": [-0.6, 0.9, 0.4], "left": ([12.4, 22.4, 3.6], [0.9, 0, 0.6]), "legs": (-66, 14, 54, -66, 12, 50)}),
    (6, {"hips": [4, -2, 20, 0, 1, 0], "chest": [5, 0, 1], "hand": [-9.6, 6, -1], "blade": [70, 20], "edge": [0, -70], "lean": 0.05,
         "elbow": [-0.8, 0.6, 0.4], "free": ([36, 0, -40], -26), "legs": (-52, 8, 44, -40, 4, 52)}),
    (8.5, {"hips": [10, 2, 0, 0, 1.4, 0], "chest": [7, 0, 0], "hand": [-7.8, 10.6, -2], "blade": [34, -10], "edge": [0, -100], "lean": 0.05,
           "elbow": [-0.6, 0.3, 0.9], "free": ([6, 0, -22], -34), "legs": (-36, 3, 42, -2, -2, 38)}),
    (11, {**CALM, "legs": (-9, 1, 16, -9, -1, 16)})], whip=0, blend=1.5)

# --- Waiting, which is drawn under everything else. With somebody to fight, on guard: the weapon ahead, a foot back.
BREATH = 40


def breathing(pose):
    chest, hand = pose["chest"], pose["hand"]
    return gesture(BREATH, -1, [
        (0, pose), (BREATH / 2, {**pose, "chest": [chest[0] - 1, *chest[1:]], "hand": [hand[0], hand[1] - 0.4, hand[2] - 0.1]}), (BREATH, pose)],
        feet=([(0, BREATH, -2.4, 2.4)], [(0, BREATH, 2.4, -2.4)]) if pose is GUARD else None, whip=0, step=2, loop_from=0, layer="upper")


CLIPS["sword_ready"] = breathing(GUARD)
CLIPS["sword_rest"] = breathing({**CALM, "hips": [0, 0, 0], "chest": [1, 0, 0]})

if __name__ == "__main__":
    for name in sys.argv[1:] or CLIPS:
        write(name, CLIPS[name]())
