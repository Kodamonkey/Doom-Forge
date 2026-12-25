package dev.doomforge.sorcery.core;

/** A box aligned with the axes: a body, as the spells measure distances to it. */
public record Box(Vec min, Vec max) {
    /** Halvings when looking for the nearest point of a path: below a thousandth of a block for any real path. */
    private static final int SEARCH_STEPS = 24;

    /** With room for another body around: the distance to that body is then the distance to its centre. */
    public Box grow(double x, double y, double z) {
        return new Box(new Vec(min.x() - x, min.y() - y, min.z() - z), new Vec(max.x() + x, max.y() + y, max.z() + z));
    }

    public Vec nearest(Vec p) {
        return new Vec(Math.clamp(p.x(), min.x(), max.x()), Math.clamp(p.y(), min.y(), max.y()),
                Math.clamp(p.z(), min.z(), max.z()));
    }

    /** 0 inside. */
    public double distance(Vec p) { return p.subtract(nearest(p)).length(); }

    /** The unit vector that leaves the box through the point nearest to {@code p}; zero inside. */
    public Vec outwards(Vec p) { return p.subtract(nearest(p)).normalized(); }

    /** The least distance along the straight path between two points. It has a single valley: the box is convex. */
    public double distance(Vec from, Vec to) {
        Vec path = to.subtract(from);
        double low = 0;
        double high = 1;
        for (int i = 0; i < SEARCH_STEPS; i++) {
            double third = (high - low) / 3;
            if (distance(from.plus(path.scale(low + third))) <= distance(from.plus(path.scale(high - third)))) {
                high -= third;
            } else {
                low += third;
            }
        }
        return Math.min(distance(from.plus(path.scale((low + high) / 2))), Math.min(distance(from), distance(to)));
    }
}
