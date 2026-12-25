package dev.doomforge.mobility.core;

/** How the ash glide moves the player. */
public final class Glide {
    /** Share of the way to the direction wanted that the wings turn in each tick. */
    static final double TURN = 0.3;
    /** Share of a fast fall that the wings stop in each tick, and the least they stop in blocks per tick. */
    private static final double CATCH = 0.45;
    private static final double LEAST_CATCH = 0.2;

    private Glide() {}

    /** The wings have air under them: already falling faster than they would. */
    public static boolean falling(double vy, MovesTuning t) {
        return vy < -t.glideFall();
    }

    /**
     * Vertical velocity to set before Minecraft moves the player. Exactly the glide's fall once it is steady; a
     * fast fall is caught in a few ticks. Going up, or falling slower, is left alone: wings never lift.
     */
    public static double sink(double vy, double fall) {
        double excess = -fall - vy;
        if (excess <= 0) return vy;
        return vy + Math.max(Math.min(excess, LEAST_CATCH), excess * CATCH);
    }

    /**
     * Horizontal velocity to set before Minecraft moves the player, so that the glide settles at exactly
     * {@code speed} blocks per tick. Faster than that, it only turns: the speed brought from a dash wears off by
     * itself.
     *
     * @param dir      unit vector to where the player steers
     * @param airAccel what Minecraft adds this tick for the input
     */
    public static Dir steer(double vx, double vz, Dir dir, double speed, double airAccel) {
        // Fixed point of v' = lerp((v + a) * drag, target, TURN) with v + a = speed.
        double steady = (speed - airAccel - speed * GroundMotion.AIR_DRAG * (1 - TURN)) / TURN;
        double now = Math.hypot(vx, vz);
        if (now <= speed) {
            return new Dir(vx + (dir.x() * steady - vx) * TURN, vz + (dir.z() * steady - vz) * TURN);
        }
        return AirControl.steer(vx, vz, dir.x(), dir.z(), Math.max(0, speed - airAccel), TURN);
    }
}
