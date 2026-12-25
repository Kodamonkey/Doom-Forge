package dev.doomforge.foe.core;

/** When a bow that is about to be loosed holds back, so that its arrow does not land along with somebody's blow. */
public final class ArrowRule {
    /** Ticks between the warning and the shot. */
    public static final int WARNING = 6;
    public static final int HOLD_AT_MOST = 20;
    /** Blocks per tick of a skeleton's arrow. */
    private static final double SPEED = 1.6;
    /** Ticks for which Minecraft draws a bow. */
    private static final int DRAWN = 20;

    private ArrowRule() {}

    /** Ticks of drawing after which the warning is given. */
    public static int warnAfter() { return DRAWN - WARNING; }

    public static long arrival(long now, double distance) { return now + WARNING + Math.round(distance / SPEED); }

    public static boolean holds(boolean clear, int heldTicks) { return !clear && heldTicks < HOLD_AT_MOST; }
}
