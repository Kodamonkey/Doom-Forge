package dev.doomforge.rival.core;

import java.util.List;

/** Which pillar she goes to next, and where at its foot she stands. Everything along the ground. */
public final class Pillars {
    /** A place on the floor. */
    public record Place(double x, double z) {
        double to(Place other) { return Math.hypot(other.x - x, other.z - z); }
    }

    /** Blocks from the middle of a pillar to where she comes out, towards the middle of the floor. */
    private static final double BESIDE = 1.7;
    /** Going to where she already is is not going anywhere. */
    private static final double SAME = 3.5;
    /** How many there are where there are none: this far from the middle. */
    private static final int WITHOUT = 5;
    private static final double RING = 7;

    private Pillars() {}

    /** At the foot of a pillar, on the side of the middle. */
    public static Place beside(Place pillar, Place middle) {
        double far = Math.max(1e-6, pillar.to(middle));
        double share = Math.min(1, BESIDE / far);
        return new Place(pillar.x + (middle.x - pillar.x) * share, pillar.z + (middle.z - pillar.z) * share);
    }

    /** The places she uses where nobody has raised any pillar. */
    public static List<Place> without(Place middle) {
        return java.util.stream.IntStream.range(0, WITHOUT).mapToObj(i -> {
            double a = 2 * Math.PI * i / WITHOUT;
            return new Place(middle.x + RING * Math.cos(a), middle.z + RING * Math.sin(a));
        }).toList();
    }

    /**
     * One of the two that are furthest from everybody, so that where she goes is not always the same.
     *
     * @param open   the places where she could stand now
     * @param people nobody of these is closer than {@code clear} to where she goes
     * @return null if there is none
     */
    public static Place next(List<Place> open, Place self, List<Place> people, double clear, Chance chance) {
        List<Place> good = open.stream().filter(p -> p.to(self) > SAME && nearest(p, people) >= clear)
                .sorted((a, b) -> Double.compare(nearest(b, people), nearest(a, people))).limit(2).toList();
        return good.isEmpty() ? null : good.get(chance.between(0, good.size() - 1));
    }

    /** Blocks from here to the closest one of them; a great many if there is nobody. */
    public static double nearest(Place at, List<Place> people) {
        return people.stream().mapToDouble(at::to).min().orElse(1000);
    }
}
