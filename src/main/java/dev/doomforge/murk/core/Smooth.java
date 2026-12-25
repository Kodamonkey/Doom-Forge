package dev.doomforge.murk.core;

/** Ramps with no corners. */
final class Smooth {
    private Smooth() {
    }

    /** 0 up to {@code from}, 1 past {@code to}, and an S in between. */
    static double step(double from, double to, double x) {
        double t = Math.max(0, Math.min(1, (x - from) / (to - from)));
        return t * t * (3 - 2 * t);
    }
}
