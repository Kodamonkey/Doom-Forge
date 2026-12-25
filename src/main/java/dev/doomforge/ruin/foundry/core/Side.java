package dev.doomforge.ruin.foundry.core;

/** The four sides of a room, clockwise seen from above, with the axes of Minecraft: south is +z and east is +x. */
public enum Side {
    NORTH(0, -1), EAST(1, 0), SOUTH(0, 1), WEST(-1, 0);

    private static final Side[] ALL = values();

    public final int dx;
    public final int dz;

    Side(int dx, int dz) {
        this.dx = dx;
        this.dz = dz;
    }

    /** This side after so many quarter turns clockwise. */
    public Side turn(int quarters) {
        return ALL[ordinal() + quarters & 3];
    }

    public Side opposite() {
        return turn(2);
    }

    /** Quarter turns clockwise that take {@code from} to this side. */
    public int turnsFrom(Side from) {
        return ordinal() - from.ordinal() & 3;
    }
}
