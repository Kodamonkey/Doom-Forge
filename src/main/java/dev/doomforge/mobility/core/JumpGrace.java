package dev.doomforge.mobility.core;

/** Presses of the jump key a moment too late or too early that still are Minecraft's own jump. */
public final class JumpGrace {
    private static final int EDGE_TICKS = 3;
    private static final double GRAVITY = 0.08;
    private static final double DRAG = 0.98;

    private JumpGrace() {}

    /**
     * Whether the player has just walked off an edge.
     *
     * @param jumped they are in the air because they jumped
     */
    public static boolean offTheEdge(int airTicks, double velocityY, boolean jumped) {
        return !jumped && airTicks > 0 && airTicks <= EDGE_TICKS && velocityY <= 0;
    }

    /** Blocks that somebody falls in the next two ticks: with ground that near, a press waits for it. */
    public static double fallAhead(double velocityY) {
        return Math.max(0, -velocityY - (velocityY - GRAVITY) * DRAG);
    }
}
