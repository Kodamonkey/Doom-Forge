package dev.doomforge.rival.core;

import java.util.List;

/** The floor of his hall, as distances from its middle: a square with its corners cut, and pillars. */
public record GormGround(double radius) {
    /** Half of the side of a pillar. */
    public static final double PILLAR = 1.5;
    /** So close to a pillar while he runs, he has run into it. */
    private static final double GRAZES = 0.25;

    /** With less than this part of a step left, what he touches is in front of him and not beside him: some thirty degrees. */
    private static final double SCRAPES = 0.85;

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

    /** Whether something has stopped his run, given how far he went in a tick and how far he meant to. */
    public static boolean stops(double went, double meant) { return went < meant * SCRAPES; }

    /** Whether a body there touches a pillar whose foot is that far from its middle. */
    public static boolean touches(double x, double z, double half) {
        return Math.abs(x) <= PILLAR + half + GRAZES && Math.abs(z) <= PILLAR + half + GRAZES;
    }
}
