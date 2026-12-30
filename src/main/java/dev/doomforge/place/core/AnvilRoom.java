package dev.doomforge.place.core;

import java.util.List;
import java.util.stream.IntStream;

/**
 * One room of the Small Anvil: a round floor, 24 across, with a rim of embers that is the way out, and eight pillars
 * around that nobody has to reach. There is nothing else, so that a lesson can put there what it needs.
 */
public final class AnvilRoom implements PlacePlan {
    private static final int ROOMS = 8;
    private static final int ROW = 4;
    /** Between the middles of two rooms. Far enough for the smoke to hide one from the other. */
    static final int APART = 128;
    /** Height of the blocks of the floor. */
    public static final int FLOOR = 64;
    public static final int RADIUS = 12;
    private static final double RIM = 13.3;
    /** A line on the floor, to judge distances by. */
    private static final double LINE_FROM = 7.5;
    private static final double LINE_TO = 8.5;
    private static final double HEARTH = 2.5;
    /** How far out each layer under the floor goes, from the top one down. */
    private static final double[] UNDER = {12.5, 10, 6.5, 3};
    private static final int PILLARS = 8;
    private static final int PILLAR_AWAY = 19;
    private static final int PILLAR_FROM = -8;
    private static final int PILLAR_TO = 9;
    private static final int REACH = PILLAR_AWAY + 1;
    /** South of the middle, looking at it. */
    public static final int ARRIVAL = 8;
    public static final float ARRIVAL_YAW = 180;
    /** Whoever is this far under the floor has fallen off. */
    private static final double FALLEN = 2;
    /** Ticks standing on the rim until it takes them. Whoever only rolls over it stays. */
    static final int ON_RIM = 10;

    /** In the order in which they are taken. */
    public static final List<AnvilRoom> ALL = IntStream.range(0, ROOMS).mapToObj(AnvilRoom::new).toList();

    private final int middleX;
    private final int middleZ;
    private final Box bounds;

    private AnvilRoom(int index) {
        int cell = PlaceId.SMALL_ANVIL.cell();
        middleX = Cells.middleX(cell) + (2 * (index % ROW) + 1 - ROW) * APART / 2;
        middleZ = Cells.middleZ(cell) + (2 * (index / ROW) + 1 - ROOMS / ROW) * APART / 2;
        bounds = new Box(middleX - REACH, FLOOR + PILLAR_FROM, middleZ - REACH, middleX + REACH, FLOOR + PILLAR_TO, middleZ + REACH);
    }

    /** The block in the middle of its floor. */
    public int middleX() { return middleX; }

    public int middleZ() { return middleZ; }

    @Override
    public PlaceId place() { return PlaceId.SMALL_ANVIL; }

    @Override
    public Box bounds() { return bounds; }

    @Override
    public Part at(int x, int y, int z) {
        int east = x - middleX;
        int south = z - middleZ;
        int up = y - FLOOR;
        double away = Math.hypot(east, south);
        if (away > RIM) {
            return pillar(east, up, south);
        }
        if (up == 0) {
            return away > RADIUS ? Part.EMBERS : away <= HEARTH ? Part.TILE : away > LINE_FROM && away <= LINE_TO ? Part.TRIM : Part.PLATE;
        }
        int layer = -up - 1;
        if (layer < 0 || layer >= UNDER.length || away > UNDER[layer]) {
            return Part.AIR;
        }
        return layer == UNDER.length - 1 ? Part.IRON : Part.BRICK;
    }

    private static Part pillar(int east, int up, int south) {
        if (up < PILLAR_FROM || up > PILLAR_TO) {
            return Part.AIR;
        }
        for (int i = 0; i < PILLARS; i++) {
            double way = (i + 0.5) * 2 * Math.PI / PILLARS;
            int off = Math.abs(east - (int) Math.round(Math.cos(way) * PILLAR_AWAY))
                    + Math.abs(south - (int) Math.round(Math.sin(way) * PILLAR_AWAY));
            if (off <= 1) {
                return up < PILLAR_TO ? Part.RIB : off == 0 ? Part.EMBERS : Part.AIR;
            }
        }
        return Part.AIR;
    }

    @Override
    public boolean holds(double x, double y, double z) {
        return y >= FLOOR + 1 && awayFrom(x, z) <= RADIUS;
    }

    /** Whose block it is, so that what counts is just what glows. */
    private double awayFrom(double x, double z) {
        return Math.hypot(Math.floor(x) - middleX, Math.floor(z) - middleZ);
    }

    /**
     * One more tick of somebody in this room.
     *
     * @param onRim    what this said a tick ago, 0 at first
     * @param standing with their feet on something
     * @return how long they have been standing on the rim; {@link #leaves} says whether that is enough
     */
    public int onRim(int onRim, double x, double y, double z, boolean standing) {
        if (y < FLOOR + 1 - FALLEN) {
            return ON_RIM;
        }
        return standing && awayFrom(x, z) > RADIUS ? onRim + 1 : 0;
    }

    public static boolean leaves(int onRim) {
        return onRim >= ON_RIM;
    }
}
