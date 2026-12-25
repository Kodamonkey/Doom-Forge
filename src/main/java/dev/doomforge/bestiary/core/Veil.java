package dev.doomforge.bestiary.core;

/** How much of the stalker can be seen, from 0 (its eyes alone) to 1. The eyes always can. */
public final class Veil {
    /** Out of the fog it is a stain in the air. */
    static final float OUTSIDE = 0.4f;
    /** A blow has to be read, in the fog too. */
    static final float STRIKING = 0.9f;
    static final float HURT = 0.75f;
    private static final float APPEARS = 0.14f;
    private static final float FADES = 0.05f;

    private Veil() {}

    /** @param fog how thick it is where it stands, from 0 to 1 */
    public static float wanted(double fog, boolean striking, boolean hurt, boolean solid) {
        if (solid) return 1;
        float seen = OUTSIDE * (1 - (float) Math.clamp(fog * 1.4, 0, 1));
        if (striking) seen = STRIKING;
        return hurt ? Math.max(seen, HURT) : seen;
    }

    /** One tick closer to what is wanted: it shows quicker than it hides. */
    public static float step(float now, float wanted) {
        return now < wanted ? Math.min(wanted, now + APPEARS) : Math.max(wanted, now - FADES);
    }
}
