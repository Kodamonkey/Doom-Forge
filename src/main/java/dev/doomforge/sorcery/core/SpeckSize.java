package dev.doomforge.sorcery.core;

/** How big a speck is drawn that may appear right before somebody's eyes: from there a small one hides the whole view. */
public final class SpeckSize {
    /** Half of the width of a speck, as a share of how far it is, for whoever is struck in the face. */
    public static final float WIDEST = 0.045f;

    private SpeckSize() {}

    /** {@code size}, or less if it would look wider than {@code share} of how far it is. */
    public static float cap(float size, double distance, float share) {
        return Math.min(size, share * (float) distance);
    }
}
