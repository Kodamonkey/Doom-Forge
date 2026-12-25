package dev.doomforge.progress.core;

/** What came of trying to learn something. Sent by ordinal: only ever append values. */
public enum Purchase {
    OK,
    /** Already known. */
    OWNED,
    /** What it grows from is not known yet. */
    LOCKED,
    /** Not enough embers. */
    POOR
}
