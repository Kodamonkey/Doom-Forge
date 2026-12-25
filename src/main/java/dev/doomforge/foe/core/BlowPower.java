package dev.doomforge.foe.core;

/** What kind of warning a blow gives, and which defences are left against it. */
public enum BlowPower {
    /** The pose and a short grunt. */
    NORMAL,
    /** Green flash and a deep charge. Everything still works against it. */
    STRONG,
    /** Red flash and a sharp ring. Neither guard, parry, aegis nor shield stops it: get out of the way. */
    UNSTOPPABLE,
    /** Violet circle of runes. Neither guard nor parry stops it. */
    MAGIC;

    /** A guard or a parry may answer it, unless the blow itself says otherwise. */
    public boolean steel() { return this == NORMAL || this == STRONG; }
}
