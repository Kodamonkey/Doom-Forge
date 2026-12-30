package dev.doomforge.rival.core;

import dev.doomforge.anim.core.Motion;
import java.util.Objects;

/**
 * What a body was doing a moment ago, so that it goes from any pose to the next without a jump. One per creature, on
 * the client only.
 */
public final class PoseTrack {
    /** Share of the way to a new stance covered in each tick. */
    private static final float EASE = 0.42f;
    /** Ticks in which a blow that begins takes over from whatever there was. */
    private static final float A_BLOW = 3;
    /** After this many ticks without being drawn there is nothing to go on from. */
    private static final int UNSEEN = 10;

    public final Motion motion = new Motion();
    private BodyPose before;
    private BodyPose now;
    private BodyPose shown;
    private BodyPose from;
    private int tick = Integer.MIN_VALUE;
    private Object move;
    private final float takesOver;
    private float changedAt;

    public PoseTrack() { this(A_BLOW); }

    /** @param takesOver ticks in which whatever begins takes over: for whoever is in no hurry */
    public PoseTrack(float takesOver) {
        this.takesOver = takesOver;
        changedAt = -takesOver;
    }

    /** On its way to this stance, at this moment of the creature's life. */
    public BodyPose towards(BodyPose goal, int tickCount, float partial) {
        int passed = tickCount - tick;
        if (now == null || passed < 0 || passed > UNSEEN) {
            before = goal;
            now = goal;
            shown = null;
        } else {
            for (int i = 0; i < passed; i++) {
                before = now;
                now = BodyPose.lerp(now, goal, EASE);
            }
        }
        tick = tickCount;
        return BodyPose.lerp(before, now, partial);
    }

    /**
     * What is drawn, after all.
     *
     * @param what the blow or whatever it is doing, null for nothing: when it changes, the body leaves from where it was
     */
    public BodyPose settle(BodyPose pose, Object what, float time) {
        if (!Objects.equals(what, move)) {
            move = what;
            from = shown;
            changedAt = time;
        }
        float t = Math.clamp((time - changedAt) / takesOver, 0f, 1f);
        shown = from == null || t >= 1 ? pose : BodyPose.lerp(from, pose, t * t * (3 - 2 * t));
        return shown;
    }
}
