package dev.doomforge.rival.core;

/** What a rival is about, apart from the blows. */
public enum Mood {
    /** Nobody in sight. */
    IDLE,
    /** It has seen somebody: it looks at them and draws, and does not strike yet. */
    STARING,
    FIGHTING,
    /** Its opponent is where it cannot get to: it covers itself, leaves their sight and heals. */
    HIDING,
    /** Its opponent holds Farness: it waits around it for it to fall. */
    BESIEGING,
    /** Its opponent has drawn it too far, or with nobody left to fight: it goes back. */
    RETURNING
}
