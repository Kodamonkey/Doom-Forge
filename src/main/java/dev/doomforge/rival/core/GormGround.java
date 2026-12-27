package dev.doomforge.rival.core;

import java.util.List;

/** The floor of his hall, as distances from its middle: a square with its corners cut, and pillars. */
public record GormGround(double radius) {
    /** Half of the side of a pillar. */
    public static final double PILLAR = 1.5;
    /** So close to a pillar while he runs, he has run into it. */
    private static final double GRAZES = 0.25;

    /** The six feet, for whoever has no hall to ask: the same that the foundry builds. */
    public static List<double[]> sixPillars() {
        return List.of(new double[] {5, 8}, new double[] {9, 0}, new double[] {5, -8}, new double[] {-5, -8}, new double[] {-9, 0},
                new double[] {-5, 8});
    }

    /** Whether a body that reaches {@code half} to each side fits there. */
    public boolean holds(double x, double z, double half) {
        double side = radius + 0.5 - half;
        return Math.abs(x) <= side + 1e-6 && Math.abs(z) <= side + 1e-6
                && Math.abs(x) + Math.abs(z) <= radius * 1.5 + 1 - half * 1.4 + 1e-6;
    }

    /** The nearest place where it does, as {@code x, z}. */
    public double[] within(double x, double z, double half) {
        double side = radius + 0.5 - half;
        double a = Math.clamp(x, -side, side);
        double c = Math.clamp(z, -side, side);
        double over = Math.abs(a) + Math.abs(c) - (radius * 1.5 + 1 - half * 1.4);
        if (over > 0) {
            a -= Math.signum(a) * over / 2;
            c -= Math.signum(c) * over / 2;
        }
        return new double[] {a, c};
    }

    /** Whether the wall of a cut corner is what a body there leans on. It is made of steps of a block. */
    public boolean leansOnCorner(double x, double z, double half) {
        // Up to a block before it: he has already gone on along the other side of the step when it stops him.
        return Math.abs(x) + Math.abs(z) > radius * 1.5 + 0.5 - half * 2 - 1;
    }

    /** How much of a way of length 1 goes against that wall: 1 is head on. */
    public static double intoCorner(double x, double z, double wayX, double wayZ) {
        return (wayX * Math.signum(x) + wayZ * Math.signum(z)) / Math.sqrt(2);
    }

    /** Whether a body there touches a pillar whose foot is that far from its middle. */
    public static boolean touches(double x, double z, double half) {
        return Math.abs(x) <= PILLAR + half + GRAZES && Math.abs(z) <= PILLAR + half + GRAZES;
    }
}
