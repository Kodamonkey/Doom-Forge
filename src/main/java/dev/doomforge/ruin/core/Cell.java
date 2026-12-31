package dev.doomforge.ruin.core;

/**
 * One cell of a drawing, packed in an int so that a tower is a plain array. Sides are 0 north (-z), 1 east (+x),
 * 2 south (+z) and 3 west (-x).
 */
public final class Cell {
    /** The drawing says nothing here: what the world has stays. */
    public static final int NOTHING = -1;
    private static final Mat[] MATS = Mat.values();
    private static final int[] SIDE_X = {0, 1, 0, -1};
    private static final int[] SIDE_Z = {-1, 0, 1, 0};

    private Cell() {
    }

    /**
     * @param side where it faces; for what lies along an axis, any of its two ends
     * @param flag a slab or stair turned over, a pillar standing up, the torn end of a veil
     */
    static int of(Mat mat, int side, boolean flag) {
        return mat.ordinal() | (side & 3) << 8 | (flag ? 1 << 10 : 0);
    }

    static int of(Mat mat) {
        return of(mat, 0, mat == Mat.PILLAR || mat == Mat.CHAIN || mat == Mat.ROOT);
    }

    public static Mat mat(int cell) {
        return MATS[cell & 0xff];
    }

    public static int side(int cell) {
        return cell >> 8 & 3;
    }

    public static boolean flag(int cell) {
        return (cell >> 10 & 1) != 0;
    }

    /** The same cell after turning the whole drawing clockwise. */
    static int turned(int cell, int quarters) {
        return cell == NOTHING ? cell : of(mat(cell), side(cell) + quarters, flag(cell));
    }

    public static int stepX(int side) {
        return SIDE_X[side & 3];
    }

    public static int stepZ(int side) {
        return SIDE_Z[side & 3];
    }

    /** The side that looks most like this direction. */
    static int sideOf(double dx, double dz) {
        return Math.abs(dx) > Math.abs(dz) ? dx > 0 ? 1 : 3 : dz > 0 ? 2 : 0;
    }
}
