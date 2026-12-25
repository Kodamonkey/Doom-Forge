package dev.doomforge.ruin.core;

/** The ruins that are a single drawing, and how much ground each one needs. */
public enum RuinKind {
    FALLEN_FORGE(13, 9, 16, 9, 9),
    FALLEN_BASTION(26, 5, 24, 24, 9),
    VEILED_TOWER(18, 5, 42, 12, 8),
    HEART_HOLLOW(18, 9, 14, 15, 6);

    private final int reach;
    private final int depth;
    private final int height;
    private final int base;
    private final int steepest;

    RuinKind(int reach, int depth, int height, int base, int steepest) {
        this.reach = reach;
        this.depth = depth;
        this.height = height;
        this.base = base;
        this.steepest = steepest;
    }

    /** Blocks from the middle to the edge of the drawing. */
    public int reach() {
        return reach;
    }

    /** Lowest and highest cell that may be drawn. */
    public int low() {
        return -depth;
    }

    public int high() {
        return height;
    }

    /** Blocks around the middle in which the ground is levelled. */
    public int base() {
        return base;
    }

    /** Most blocks between the highest and the lowest ground under it. */
    public int steepest() {
        return steepest;
    }
}
