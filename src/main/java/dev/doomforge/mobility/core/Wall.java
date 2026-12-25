package dev.doomforge.mobility.core;

/**
 * A wall within reach of the player.
 *
 * @param nx    way out of it along x: -1, 0 or 1; {@code nz} the same along z
 * @param plane where its face is on that axis, in sixteenths of a block; tells two walls that look the same way apart
 */
public record Wall(int nx, int nz, int plane) {
    public static Wall at(int nx, int nz, double face) {
        return new Wall(nx, nz, (int) Math.round(face * 16));
    }

    public Dir normal() {
        return new Dir(nx, nz);
    }

    /** How much this direction goes away from the wall; below 0 it goes into it. */
    double away(Dir d) {
        return d.x() * nx + d.z() * nz;
    }
}
