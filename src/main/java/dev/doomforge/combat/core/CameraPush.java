package dev.doomforge.combat.core;

/** The nod of the view when a blow lands: down and to the side of the blow, and back at once. It never turns it. */
public final class CameraPush {
    public static final float MAX_PITCH = 2.5f;
    public static final float MAX_ROLL = 1.5f;
    private static final float TICKS = 3;
    /** Degrees to the side for each one down. */
    private static final float SIDEWAYS = 0.6f;

    private double since = Double.NEGATIVE_INFINITY;
    /** What was left of the ones before when the last one came, and how far the last one goes. */
    private float pitchBefore;
    private float rollBefore;
    private float pitch;
    private float roll;

    /**
     * A blow lands now. Saying so again in the same tick, for something else it touches, does not add to it.
     *
     * @param side     where the blow goes: below 0 to the left, above 0 to the right, 0 neither
     * @param strength from 0 to 1, as the player wants it
     */
    public void add(double now, float degrees, float side, float strength) {
        if (now != since) {
            pitchBefore = pitch(now);
            rollBefore = roll(now);
            since = now;
            pitch = 0;
        }
        if (Math.abs(degrees * strength) > Math.abs(pitch)) {
            pitch = degrees * strength;
            roll = Math.signum(side) * Math.abs(pitch) * SIDEWAYS;
        }
    }

    /** Degrees to add to the view, positive downwards. */
    public float pitch(double now) {
        return Math.clamp((pitchBefore + pitch) * left(now), -MAX_PITCH, MAX_PITCH);
    }

    /** Degrees to add to the view, positive to the right. */
    public float roll(double now) {
        return Math.clamp((rollBefore + roll) * left(now), -MAX_ROLL, MAX_ROLL);
    }

    private float left(double now) {
        double passed = now - since;
        if (passed < 0 || passed >= TICKS) return 0;
        float left = 1 - (float) passed / TICKS;
        return left * left;
    }
}
