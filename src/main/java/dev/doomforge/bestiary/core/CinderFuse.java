package dev.doomforge.bestiary.core;

/** What a cinderling does once it is dead: it turns red hot and bursts. */
public final class CinderFuse {
    public static final int TICKS = 14;
    public static final double RADIUS = 1.8;
    public static final float DAMAGE = 3;
    /** From this close to its middle, height does not matter: it lies on the ground. */
    private static final double DEPTH = 1.5;

    private CinderFuse() {}

    public static boolean bursts(int ticksDead) { return ticksDead >= TICKS; }

    /** How hot it looks, from 0 to 1. Slow at first, so that the last moments are told apart. */
    public static float heat(float ticksDead) {
        float t = Math.clamp(ticksDead / TICKS, 0f, 1f);
        return 0.25f * t + 0.75f * t * t;
    }

    /**
     * @param distance  along the ground, from middle to middle
     * @param halfWidth of whoever is there
     * @param up        of their feet over its own
     * @param height    of their body
     */
    public static boolean catches(double distance, double halfWidth, double up, double height) {
        return distance - halfWidth <= RADIUS - 0.3 && up <= RADIUS && up + height >= -DEPTH;
    }
}
