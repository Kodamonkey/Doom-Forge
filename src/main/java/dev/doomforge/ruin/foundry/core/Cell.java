package dev.doomforge.ruin.foundry.core;

/**
 * One block of a drawing.
 *
 * @param side where it looks: the high part of a stair, the front of a chest, the axis of a beam lying down
 * @param data what {@link Mat} says; for stairs and slabs 1 is the upper half, for beams and chains 1 is lying down
 */
public record Cell(Mat mat, Side side, int data) {
    public static final Cell AIR = of(Mat.AIR);

    public static Cell of(Mat mat) {
        return new Cell(mat, Side.NORTH, 0);
    }

    public static Cell of(Mat mat, Side side) {
        return new Cell(mat, side, 0);
    }

    public static Cell of(Mat mat, Side side, int data) {
        return new Cell(mat, side, data);
    }

    public static Cell top(Mat mat, Side side) {
        return new Cell(mat, side, 1);
    }

    public static Cell lying(Mat mat, Side axis) {
        return new Cell(mat, axis, 1);
    }

    Cell turned(int quarters) {
        return quarters == 0 ? this : new Cell(mat, side.turn(quarters), data);
    }
}
