package dev.doomforge.lesson.core;

/** How far a lesson is. They travel by position: new ones go at the end. */
public enum Phase {
    /** The Mould turns its wrist. */
    GREET,
    /** The shadow does it. */
    SHOW,
    /** It is the player's turn. */
    PLAY,
    /** A step that has just come out. */
    PASSED,
    DONE,
    /** Enough for today. */
    PUT_OFF,
    /** No lesson: a node of the tree is being tried. */
    TRY
}
