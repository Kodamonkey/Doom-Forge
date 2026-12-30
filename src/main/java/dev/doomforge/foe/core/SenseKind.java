package dev.doomforge.foe.core;

/** How an enemy notices players. Nobody is {@link #STILL} or {@link #HEARING} yet. */
public enum SenseKind {
    HUMAN,
    /** Like a human, but the fog hides nobody from it. */
    MURK,
    /** Sees whoever does not move. */
    STILL,
    /** Blind. */
    HEARING,
    /** As in Minecraft: neither shadow nor silence means anything to it. */
    NONE
}
