"""Where a hand with a weapon is in first person, given as places instead of angles.

A key is (tick, [x, y, z, right, up, flat], ease): where the fist is from the eyes (x right, y up, z towards the player, in blocks),
where the blade points, in degrees to the right of straight ahead and up, and how far its flat side is turned about it from
looking at the player as much as it can. None instead of a place is the hand as it is without a clip. The forearm comes from
an elbow out of view. Everything is written for a right hand: the other one is seen in a mirror.
"""
import math

from arms_clips import add, angles, cross, dot, times, turned_back, unit
from player_clips import FIST, GRIP, PIXEL, apply, matrix, sample

# First person, in blocks from the eyes: the point that the arm turns about. GRIP and FIST are measured from it.
HAND = (0.56, -0.52, -0.72)


def ahead(right, up):
    """The way this many degrees to the right and up, in model space."""
    a, b = math.radians(right), math.radians(up)
    return [-math.sin(a) * math.cos(b), -math.sin(b), -math.cos(a) * math.cos(b)]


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
