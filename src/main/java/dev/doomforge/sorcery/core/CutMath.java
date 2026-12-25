package dev.doomforge.sorcery.core;

/** Whom the flying cut of the Arcane Edge touches: it is wide and flat, and tilts as the swing that threw it. */
public final class CutMath {
    /** Blocks above and below its plane: what a blade as thick as a hand would touch. */
    public static final double HALF_HEIGHT = 0.35;

    private CutMath() {}

    /**
     * Whether the cut crosses a body as its middle goes from {@code from} to {@code to}.
     *
     * @param side unit vector along the cut, from one horn to the other; across the path
     */
    public static boolean crosses(Box body, Vec from, Vec to, Vec side, double halfWidth) {
        Vec path = to.subtract(from);
        double length = path.length();
        Vec forward = path.normalized();
        if (forward.equals(Vec.ZERO)) return false;
        Vec up = cross(side, forward);
        Vec half = body.max().subtract(body.min()).scale(0.5);
        Vec away = body.min().plus(half).subtract(from.plus(path.scale(0.5)));
        return Math.abs(away.dot(forward)) <= length / 2 + reach(half, forward)
                && Math.abs(away.dot(side)) <= halfWidth + reach(half, side)
                && Math.abs(away.dot(up)) <= HALF_HEIGHT + reach(half, up);
    }

    /** From horn to horn, for a cut that flies along {@code forward} with its right end lifted by {@code roll} degrees. */
    public static Vec side(Vec forward, double roll) {
        Vec flat = new Vec(-forward.z(), 0, forward.x()).normalized();
        if (flat.equals(Vec.ZERO)) flat = new Vec(1, 0, 0);
        Vec up = cross(flat, forward.normalized());
        double turn = Math.toRadians(roll);
        return flat.scale(Math.cos(turn)).plus(up.scale(Math.sin(turn)));
    }

    /** How far a box of these half sizes sticks out along a direction. */
    private static double reach(Vec half, Vec way) {
        return Math.abs(half.x() * way.x()) + Math.abs(half.y() * way.y()) + Math.abs(half.z() * way.z());
    }

    private static Vec cross(Vec a, Vec b) {
        return new Vec(a.y() * b.z() - a.z() * b.y(), a.z() * b.x() - a.x() * b.z(), a.x() * b.y() - a.y() * b.x());
    }
}
