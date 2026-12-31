package dev.doomforge.camp.core;

import dev.doomforge.ruin.core.Spot;
import java.util.List;

/**
 * What one of them does over and over: where it is at each moment of the {@link #PERIOD}, and where it looks. It goes by
 * the clock of the world, so all of them keep in step with each other and whoever watches can learn it.
 */
public record Round(List<Stop> stops) {
    public static final int PERIOD = 240;
    /** For how long nobody looks at what it guards. */
    public static final int GAP = 80;
    /** Ticks that a block of the way takes. */
    public static final int PACE = 12;

    /** @param from when it gets there, @param until when it leaves, both within the period and in order */
    public record Stop(Spot at, Spot looks, int from, int until) {
        Stop turned(int quarters) { return new Stop(at.turned(quarters), looks.turned(quarters), from, until); }
    }

    /** Where it is, and which way it looks on the ground. */
    public record Pose(double x, double y, double z, double lookX, double lookZ) {}

    public Round {
        stops = List.copyOf(stops);
    }

    /** It never moves. */
    public static Round standing(Spot at, Spot looks) { return new Round(List.of(new Stop(at, looks, 0, PERIOD))); }

    /** It watches one side, and for the length of the {@link #GAP} the other. */
    static Round turning(Spot at, Spot looks, Spot meanwhile) {
        return new Round(List.of(new Stop(at, looks, 0, PERIOD - GAP), new Stop(at, meanwhile, PERIOD - GAP, PERIOD)));
    }

    Round turned(int quarters) { return new Round(stops.stream().map(s -> s.turned(quarters)).toList()); }

    /** Which of the stops it is at, or on its way to. */
    public Stop bound(long time) {
        int now = Math.floorMod(time, PERIOD);
        for (Stop stop : stops) {
            if (now < stop.until()) {
                return stop;
            }
        }
        return stops.getFirst();
    }

    public Pose pose(long time) {
        int now = Math.floorMod(time, PERIOD);
        Stop before = stops.getLast();
        int left = before.until() - PERIOD;
        for (Stop stop : stops) {
            if (now < stop.from()) {
                double share = (now - left) / (double) (stop.from() - left);
                double x = before.at().x() + (stop.at().x() - before.at().x()) * share;
                double y = before.at().y() + (stop.at().y() - before.at().y()) * share;
                double z = before.at().z() + (stop.at().z() - before.at().z()) * share;
                return new Pose(x, y, z, stop.at().x() - before.at().x(), stop.at().z() - before.at().z());
            }
            if (now < stop.until()) {
                return new Pose(stop.at().x(), stop.at().y(), stop.at().z(), stop.looks().x() - stop.at().x(), stop.looks().z() - stop.at().z());
            }
            before = stop;
            left = stop.until();
        }
        return new Pose(before.at().x(), before.at().y(), before.at().z(), before.looks().x() - before.at().x(), before.looks().z() - before.at().z());
    }
}
