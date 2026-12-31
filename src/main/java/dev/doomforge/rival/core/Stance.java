package dev.doomforge.rival.core;

/** What a rival does with its body besides a blow or a stagger, which are seen by themselves. Sent by ordinal: only append. */
public enum Stance {
    /** Walks and looks. */
    FREE,
    /** The weapon has not been drawn yet. */
    STARING,
    /** The weapon up: what comes from the front is stopped. */
    GUARD,
    /** The guard that shines white. Whoever starts a blow into it is parried. */
    SHINING,
    /** The posture is gone: on its knees. */
    BROKEN,
    /** The shield of runes. */
    AEGIS,
    /** A quick step aside. */
    STEP,
    /** The long jump backwards of who has been hit too much. */
    RETREAT,
    /** The weapon lowered: it waits for whoever is getting up. */
    COURTESY,
    /** Folded into its veils, on its way to somewhere else: nothing touches it. */
    FADING,
    /** Between two rounds of a duel that is all in fun: he tells everybody how well he is doing. */
    BOASTING,
    /** On the ground, and not because he has lost. */
    SITTING;

    /** Whether it stops what comes from the front. */
    public boolean covers() { return this == GUARD || this == SHINING || this == AEGIS; }
}
