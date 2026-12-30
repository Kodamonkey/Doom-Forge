package dev.doomforge.folk.core;

/** The block where somebody's feet are. */
public record Cell(int x, int y, int z) {
    Cell to(int dx, int dy, int dz) { return new Cell(x + dx, y + dy, z + dz); }

    /** From the middle of one to the middle of the other, as seen from above. */
    double apart(Cell other) { return Math.hypot(x - other.x, z - other.z); }

    double apart(double px, double pz) { return Math.hypot(x + 0.5 - px, z + 0.5 - pz); }
}
