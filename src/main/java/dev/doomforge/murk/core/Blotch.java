package dev.doomforge.murk.core;

/** One round blotch put by hand, in place of the whole field. Only for tests and developers. */
public record Blotch(double x, double z, double radius, double floor, double top) implements Mist {
    /** Blocks over which the edge thins out, the radius in the middle. */
    private static final double EDGE = 20;

    @Override
    public double cover(double px, double pz) {
        double dx = px - x;
        double dz = pz - z;
        return 1 - Smooth.step(radius - EDGE / 2, radius + EDGE / 2, Math.sqrt(dx * dx + dz * dz));
    }

    @Override
    public double ceiling(double px, double pz, double cover) {
        return top - DOME * (1 - cover);
    }

    @Override
    public double highest() {
        return top;
    }
}
