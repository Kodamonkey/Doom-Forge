package dev.doomforge.place.core;

/**
 * How the held days share out their one dimension: 4 by 4 squares around the middle, one for each place, counted from
 * the north west along each row. Where a place stands is saved with every world, so none of this may ever change.
 */
public final class Cells {
    public static final int SIZE = 768;
    public static final int SIDE = 4;

    private Cells() {
    }

    /** Its middle, from west to east. */
    public static int middleX(int cell) {
        return middle(cell % SIDE);
    }

    /** Its middle, from north to south. */
    public static int middleZ(int cell) {
        return middle(cell / SIDE);
    }

    private static int middle(int along) {
        return (2 * along + 1 - SIDE) * SIZE / 2;
    }
}
