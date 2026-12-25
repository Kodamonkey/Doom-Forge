package dev.doomforge.mobility.core;

/** When a fall is hard enough for the body to show it. */
public final class Landing {
    /**
     * Minecraft does not count the last tick of a fall: one of three blocks arrives here as 2.69, and one of
     * two and a half as 2.11.
     */
    private static final float HARD_FALL = 2.6f;

    private Landing() {}

    /** @param multiplier share of the fall that the block passes on; slime passes none */
    public static boolean isHard(float fallDistance, float multiplier) {
        return fallDistance >= HARD_FALL && multiplier > 0;
    }
}
