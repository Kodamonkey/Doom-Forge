package dev.doomforge.anim.core;

import java.util.List;

/**
 * The turns of a part along its track, always going round by the same side: {@link Quat}. In some files the angles jump from
 * one keyframe to the next to others that make the same turn; that is a small turn here too.
 */
final class Turns {
    /** Between two keyframes, the angles are others: they go this much further than the turn itself, and at once. */
    private static final double JUMP = 90;
    private static final float AT_ONCE = 0.05f;

    private final List<Keyframe> keys;
    private final boolean[] other;
    private final boolean[] jump;

    Turns(Track track) {
        keys = track.keyframes();
        other = new boolean[keys.size()];
        jump = new boolean[keys.size()];
        Quat last = Quat.of(keys.get(0).pose());
        other[0] = last.isOther(Quat.NONE);
        for (int i = 1; i < other.length; i++) {
            Quat next = Quat.of(keys.get(i).pose());
            PartPose way = keys.get(i).pose().plus(keys.get(i - 1).pose(), -1);
            double angles = Math.max(Math.abs(way.rotX()), Math.max(Math.abs(way.rotY()), Math.abs(way.rotZ())));
            jump[i] = keys.get(i).tick() - keys.get(i - 1).tick() < AT_ONCE && angles - next.from(last) > JUMP;
            // Angles that go on without a jump never change sides by themselves.
            other[i] = jump[i] ? other[i - 1] ^ next.isOther(last) : other[i - 1];
            last = next;
        }
    }

    /** @param pose what the track says at this tick */
    Quat at(float tick, PartPose pose) {
        int next = 0;
        while (next < other.length && tick >= keys.get(next).tick()) next++;
        if (next > 0 && next < other.length && jump[next]) {
            Keyframe from = keys.get(next - 1);
            Keyframe to = keys.get(next);
            float share = to.ease().apply((tick - from.tick()) / (to.tick() - from.tick()));
            return signed(next - 1, from.pose()).towards(signed(next, to.pose()), share);
        }
        return signed(Math.max(0, next - 1), pose);
    }

    private Quat signed(int key, PartPose pose) {
        Quat turn = Quat.of(pose);
        return other[key] ? turn.other() : turn;
    }
}
