package dev.doomforge.mobility.core;

/**
 * An edge to hang from.
 *
 * @param wall the wall under it
 * @param face where that wall's face is on its axis
 * @param top  the height of the edge
 */
public record Ledge(Wall wall, double face, double top) {
    private static final double SAME = 0.04;

    /** Whether it is the same one, also further along the wall. */
    public boolean same(Ledge other) {
        return other != null && wall.equals(other.wall) && Math.abs(top - other.top) < SAME;
    }

    /** The coordinate, on the axis of the wall, of somebody whose body is this far from it. */
    double before(double gap) { return face + out() * (Body.HALF + gap); }

    /** Of somebody who stands on it, right at the edge. */
    double onTop() { return face - out() * (Body.HALF + 0.01); }

    boolean alongX() { return wall.nx() == 0; }

    private int out() { return wall.nx() + wall.nz(); }
}
