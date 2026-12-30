package dev.doomforge.folk.core;

/** What has to be known of the land to walk on it. */
public interface Ground {
    /** There is a floor, and room for a body. */
    boolean stands(Cell cell);

    /** A door, a stair or a ladder: a place to go through, not to be in. */
    boolean gate(Cell cell);

    /** Somebody else has it. */
    boolean taken(Cell cell);
}
