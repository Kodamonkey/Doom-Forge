package dev.doomforge.murk.core;

/** The shape of the fog before anything clears it. Pure: the server and every client get the same answer. */
public interface Mist {
    /** Blocks over which it thins out at its ceiling and at its floor. */
    double SOFT = 8;
    /** How much lower the ceiling hangs at the very edge of a blotch: seen from outside, it is a bank and not a wall. */
    double DOME = 16;

    /** From 0, outside of every blotch, to 1, well inside one. */
    double cover(double x, double z);

    /** Height at which the fog is gone, for a column with this {@code cover}. */
    double ceiling(double x, double z, double cover);

    /** Height under which there is none. */
    double floor();

    /** No column has a higher ceiling. */
    double highest();

    /** From 0, none, to 1, the thickest. */
    default double at(double x, double y, double z) {
        if (y <= floor() || y >= highest()) {
            return 0;
        }
        double cover = cover(x, z);
        return cover == 0 ? 0 : cover * height(y, ceiling(x, z, cover));
    }

    /** How much of the fog of a column there is at this height. */
    private double height(double y, double ceiling) {
        return Smooth.step(floor(), floor() + SOFT, y) * (1 - Smooth.step(ceiling - SOFT, ceiling, y));
    }
}
