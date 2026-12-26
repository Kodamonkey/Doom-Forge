package dev.doomforge.combat.core;

/** What stopped a hit. */
public enum Defense {
    NONE, FARNESS, AEGIS, DASH, PARRY, GUARD,
    /** The player is going through an enemy. */
    CROSSING
}
