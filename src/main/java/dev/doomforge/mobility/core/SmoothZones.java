package dev.doomforge.mobility.core;

import java.util.List;

/** Places whose edges nobody can hold on to. What everybody could do before works there all the same. */
public record SmoothZones(List<Zone> all) {
    public static final SmoothZones NONE = new SmoothZones(List.of());

    /** What a tower's stair hangs from is not in it: inside, the hands hold. */
    private static final double TOWER_HOLLOW = 6.4;
    private static final double TOWER_OUT = 15;
    private static final double TOWER_FROM = 3;
    private static final double TOWER_TO = 46;
    /** Of a wall that belongs to the room and not to what is outside. */
    private static final double WALL = 1.5;
    private static final double UNDER = 1;
    private static final double CEILING = 24;

    /** A ring that stands on end, or a disc if it has no hollow. */
    public record Zone(double x, double z, double from, double to, double low, double high) {
        boolean holds(double px, double py, double pz) {
            double away = Math.hypot(px - x, pz - z);
            return away > from && away <= to && py >= low && py <= high;
        }
    }

    public SmoothZones {
        all = List.copyOf(all);
    }

    /** The outside of a veiled tower whose floor and axis are here. */
    public static Zone tower(double x, double y, double z) {
        return new Zone(x, z, TOWER_HOLLOW, TOWER_OUT, y + TOWER_FROM, y + TOWER_TO);
    }

    /** Where a guardian fights, for as long as it does. */
    public static Zone arena(double x, double y, double z, double radius) {
        return new Zone(x, z, -1, radius + WALL, y - UNDER, y + CEILING);
    }

    public boolean smooth(double x, double y, double z) {
        for (Zone zone : all) {
            if (zone.holds(x, y, z)) return true;
        }
        return false;
    }
}
