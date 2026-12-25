package dev.doomforge.deep.core;

/** How much of a blow gets through to him. */
public final class VhalWounds {
    /** What flies at him from further than this he bats away, as long as he is on his feet. */
    public static final double BATS_FROM = 9;
    /** Arrows and the like, against an apron of iron. */
    private static final float ARROWS = 0.5f;

    /** What the blow came with. */
    public enum Means {
        /** A weapon, or a spell that does not fly. */
        HAND,
        /** A bolt of sorcery. */
        BOLT,
        /** An arrow, a trident or anything else that is shot or thrown. */
        ARROW
    }

    private VhalWounds() {}

    /**
     * Share of the blow that he takes, after his armour; 0 if he bats it away.
     *
     * @param open     he rests after an attack of his, or somebody has parried or broken him
     * @param helpless he has been parried or broken, and cannot bat anything away
     * @param distance to who did it
     */
    public static float share(VhalTuning tuning, boolean open, boolean helpless, Means means, double distance) {
        if (means != Means.HAND && !helpless && distance > BATS_FROM) return 0;
        float share = open || helpless ? tuning.openShare() : tuning.shutShare();
        return means == Means.ARROW ? share * ARROWS : share;
    }
}
