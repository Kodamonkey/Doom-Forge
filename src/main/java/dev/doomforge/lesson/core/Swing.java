package dev.doomforge.lesson.core;

/** What the Mould does in a step. They travel by position: new ones go at the end. */
public enum Swing {
    /** It only stands there. */
    NONE,
    /** From one side to the other, as high as a body. */
    SLASH,
    /** Level with the chest: it goes over whoever is low. */
    SWEEP
}
