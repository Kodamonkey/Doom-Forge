package dev.doomforge.anim.core;

/**
 * How a leg is turned so that its foot gets where it should, in degrees as the model takes them.
 *
 * @param thighX negative swings the leg forward
 * @param thighZ positive opens the leg to the player's right
 * @param shin   how far the knee is bent; 0 is straight
 */
public record Leg(float thighX, float thighZ, float shin) {
    /** Pixels from the hip to the knee, and from the knee to the sole. */
    public static final double HALF = 6;

    /**
     * The leg that puts its foot at this place from the hip, in pixels.
     *
     * @param reach the longest it may get; a foot beyond it stays in the same direction, nearer
     */
    public static Leg to(double forward, double left, double down, double reach) {
        double drop = Math.hypot(down, left);
        double length = Math.min(Math.hypot(forward, drop), Math.min(reach, 2 * HALF));
        double knee = 2 * Math.acos(length / (2 * HALF));
        return new Leg((float) -Math.toDegrees(Math.atan2(forward, drop) + knee / 2),
                (float) -Math.toDegrees(Math.atan2(left, down)), (float) Math.toDegrees(knee));
    }

    public static Leg lerp(Leg a, Leg b, float t) {
        return new Leg(a.thighX + (b.thighX - a.thighX) * t, a.thighZ + (b.thighZ - a.thighZ) * t,
                a.shin + (b.shin - a.shin) * t);
    }
}
