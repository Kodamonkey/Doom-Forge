package dev.doomforge.ruin.foundry.core;

/** Where a room is drawn: the world, or the memory of a test. */
@FunctionalInterface
public interface Canvas {
    /** From the middle of the entrance, at the height of the feet on the upper floor. */
    void set(int x, int y, int z, Cell cell);
}
