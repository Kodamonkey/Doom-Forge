package dev.doomforge.combat.core;

/** What happened to an attack press. */
public enum PressResult {
    /** A hit started right away. */
    STARTED,
    /** Kept, to start as soon as the current hit or dash ends. */
    BUFFERED,
    IGNORED
}
