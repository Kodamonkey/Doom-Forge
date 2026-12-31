package dev.doomforge.rival.core;

/** The rounds of the duel on the bridge. Saved by its number: the order is for ever. */
public enum ClavoRound {
    /** Only his high slash, until somebody rolls under it. */
    UNDER,
    /** A green one, until they parry it and pay it back with a critical. */
    ON_TIME,
    /** Three in a row, until they break him and finish it. */
    FINISH,
    /** «A draw!» */
    SEATED;

    /** The first for whoever has not fought him yet, and the last for anything that this version does not know. */
    public static ClavoRound of(int saved) {
        return values()[Math.clamp(saved, 0, values().length - 1)];
    }

    ClavoRound next() {
        return of(ordinal() + 1);
    }
}
