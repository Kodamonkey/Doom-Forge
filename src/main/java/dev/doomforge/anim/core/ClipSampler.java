package dev.doomforge.anim.core;

import java.util.List;

/** Reads poses out of tracks. */
public final class ClipSampler {
    private ClipSampler() {}

    /** The pose at {@code tick}; before the first keyframe and after the last one it holds still. */
    public static PartPose sample(Track track, float tick) {
        List<Keyframe> keys = track.keyframes();
        Keyframe from = keys.get(0);
        if (tick <= from.tick()) return from.pose();
        for (int i = 1; i < keys.size(); i++) {
            Keyframe to = keys.get(i);
            if (tick < to.tick()) {
                float fraction = (tick - from.tick()) / (to.tick() - from.tick());
                return PartPose.lerp(from.pose(), to.pose(), to.ease().apply(fraction));
            }
            from = to;
        }
        return from.pose();
    }

    /** Clip tick for a time since the start: wraps around in a loop, after its entry; stops at the ends otherwise. */
    public static float localTick(Clip clip, float elapsed) {
        int length = clip.lengthTicks();
        if (!clip.loop()) return Math.clamp(elapsed, 0f, (float) length);
        if (elapsed >= 0 && elapsed < length) return elapsed;
        int entry = clip.loopFrom();
        float rest = (elapsed - entry) % (length - entry);
        return entry + (rest < 0 ? rest + length - entry : rest);
    }
}
