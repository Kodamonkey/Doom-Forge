package dev.doomforge.place.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Where a small bridge stands: a deck of 3 by 15, three blocks over the ground, with a ramp of three steps and a lantern at each
 * end. It only fits where there is nothing but air and plants over natural ground or water, so building it never touches what
 * somebody made. Where none fits there are only its two lanterns.
 *
 * @param x      its middle
 * @param floor  where one stands in the middle of it
 * @param alongX it goes from west to east, and else from north to south
 * @param whole  there is a bridge, and not only its lanterns
 * @param pieces what to put; none for one that was {@link #read}
 */
public record BridgeSite(int x, int floor, int z, boolean alongX, boolean whole, List<Piece> pieces) {
    /** Half of the 21 by 5 of the bridge, and of the 9 by 5 of the lanterns, without the block in the middle. */
    private static final int LONG = 10;
    private static final int SHORT = 4;
    private static final int WIDE = 2;
    /** Half of the deck across. */
    private static final int DECK = 1;
    private static final int HEADROOM = 8;
    private static final int LOW_HEADROOM = 5;
    /** The deck is this far over the highest ground under it. */
    private static final int OVER = 3;
    private static final int UNEVEN = 2;
    /** Blocks beyond each end from which it has to be walked onto. */
    private static final int WAY_IN = 2;
    private static final int[] PILLARS = {-5, 0, 5};
    /** Water under it that its pillars go through to the bed. */
    private static final int DEEPEST = 12;
    private static final int POST = 3;

    /** What there is in a block of the land. */
    public enum Cell {
        /** Air or a plant. */
        FREE,
        WATER,
        /** Earth, sand, rock or snow. */
        NATURAL,
        /** Anything else: somebody may have put it there. */
        BUILT
    }

    public interface Land {
        boolean loaded(int x, int z);

        /** The first block over whatever is highest there, not counting plants. */
        int top(int x, int z);

        Cell at(int x, int y, int z);
    }

    public enum Kind {
        DECK,
        /** Goes up towards the middle. */
        STEP,
        /** Between a step and the ground. */
        FILL, PILLAR,
        /** Of a lantern, which is on top of it. */
        POST, LANTERN,
        /** The edge of the deck, seen from outside. */
        TRIM
    }

    /**
     * @param way for a step, which way it goes up along the bridge; for the trim, on which side of the deck it is; else 0
     * @param wet there was water in its place
     */
    public record Piece(int x, int y, int z, Kind kind, int way, boolean wet) {
    }

    public BridgeSite {
        pieces = List.copyOf(pieces);
    }

    // ---- Whether it fits

    /** The bridge with its middle here, or nothing if something is in the way. */
    public static Optional<BridgeSite> fits(Land land, int x, int z, boolean alongX) {
        return new Plot(land, x, z, alongX).bridge();
    }

    /** Only the lanterns, on flat ground. */
    public static Optional<BridgeSite> lanterns(Land land, int x, int z, boolean alongX) {
        return new Plot(land, x, z, alongX).lanterns();
    }

    /** A piece of land, seen along the bridge and across it. */
    private static final class Plot {
        private final Land land;
        private final int x;
        private final int z;
        private final boolean alongX;
        private final List<Piece> pieces = new ArrayList<>();

        Plot(Land land, int x, int z, boolean alongX) {
            this.land = land;
            this.x = x;
            this.z = z;
            this.alongX = alongX;
        }

        private int x(int along, int across) { return x + (alongX ? along : across); }

        private int z(int along, int across) { return z + (alongX ? across : along); }

        private int top(int along, int across) { return land.top(x(along, across), z(along, across)); }

        private Cell at(int along, int y, int across) { return land.at(x(along, across), y, z(along, across)); }

        private void put(int along, int y, int across, Kind kind, int way) {
            pieces.add(new Piece(x(along, across), y, z(along, across), kind, way, at(along, y, across) == Cell.WATER));
        }

        /** The highest ground of this much land, or {@link Integer#MIN_VALUE} if it is no good. */
        private int base(int half, int uneven, int headroom) {
            int least = Integer.MAX_VALUE;
            int most = Integer.MIN_VALUE;
            // From the ends in: most places are given up for how steep they are, and this way it is seen at once.
            for (int along = half; along >= 0; along--) {
                for (int end = along == 0 ? 1 : -1; end <= 1; end += 2) {
                    for (int across = -WIDE; across <= WIDE; across++) {
                        if (!land.loaded(x(end * along, across), z(end * along, across))) {
                            return Integer.MIN_VALUE;
                        }
                        int top = top(end * along, across);
                        least = Math.min(least, top);
                        most = Math.max(most, top);
                        if (most - least > uneven) {
                            return Integer.MIN_VALUE;
                        }
                    }
                }
            }
            for (int along = -half; along <= half; along++) {
                for (int across = -WIDE; across <= WIDE; across++) {
                    int top = top(along, across);
                    Cell ground = at(along, top - 1, across);
                    boolean good = ground == Cell.NATURAL || ground == Cell.WATER && Math.abs(along) < half - POST;
                    for (int y = top; good && y < most + headroom; y++) {
                        good = at(along, y, across) == Cell.FREE;
                    }
                    if (!good) {
                        return Integer.MIN_VALUE;
                    }
                }
            }
            return most;
        }

        private int row(int along) {
            int most = Integer.MIN_VALUE;
            for (int across = -DECK; across <= DECK; across++) {
                most = Math.max(most, top(along, across));
            }
            return most;
        }

        Optional<BridgeSite> bridge() {
            int base = base(LONG, UNEVEN, HEADROOM);
            if (base == Integer.MIN_VALUE || !isOpen(-1) || !isOpen(1)) {
                return Optional.empty();
            }
            int deck = base + OVER - 1;
            int west = ramp(-1, deck);
            int east = ramp(1, deck);
            if (west < 0 || east < 0) {
                return Optional.empty();
            }
            for (int along = west - LONG; along <= LONG - east; along++) {
                for (int across = -DECK; across <= DECK; across++) {
                    put(along, deck, across, Kind.DECK, 0);
                }
                put(along, deck, -WIDE, Kind.TRIM, -1);
                put(along, deck, WIDE, Kind.TRIM, 1);
            }
            for (int along : PILLARS) {
                for (int across = -DECK; across <= DECK; across += 2 * DECK) {
                    if (!pillar(along, across, deck)) {
                        return Optional.empty();
                    }
                }
            }
            post(-LONG, -WIDE);
            post(LONG, WIDE);
            return Optional.of(new BridgeSite(x, deck + 1, z, alongX, true, pieces));
        }

        /** Somebody can walk up to this end. */
        private boolean isOpen(int end) {
            int before = row(end * LONG);
            for (int out = 1; out <= WAY_IN; out++) {
                int along = end * (LONG + out);
                if (!land.loaded(x(along, 0), z(along, 0))) {
                    return false;
                }
                int top = top(along, 0);
                // The first step may be lower than the ground outside it, and never higher.
                if (Math.abs(top - before) > 1 || out == 1 && top < before || at(along, top - 1, 0) != Cell.NATURAL || at(along, top, 0) != Cell.FREE
                        || at(along, top + 1, 0) != Cell.FREE) {
                    return false;
                }
                before = top;
            }
            return true;
        }

        /** From the ground of this end up to the deck, a block at a time. Its length, or -1 if the ground is in the way. */
        private int ramp(int end, int deck) {
            int ground = row(end * LONG);
            int steps = deck + 1 - ground;
            for (int i = 0; i < steps; i++) {
                int along = end * (LONG - i);
                int step = ground + i;
                if (row(along) > step) {
                    return -1;
                }
                for (int across = -DECK; across <= DECK; across++) {
                    for (int y = top(along, across); y < step; y++) {
                        put(along, y, across, Kind.FILL, 0);
                    }
                    put(along, step, across, Kind.STEP, -end);
                }
            }
            return steps;
        }

        /** Whether it has natural ground to stand on. */
        private boolean pillar(int along, int across, int deck) {
            int foot = top(along, across);
            for (int down = 0; down < DEEPEST && at(along, foot - 1, across) == Cell.WATER; down++) {
                foot--;
            }
            if (at(along, foot - 1, across) != Cell.NATURAL) {
                return false;
            }
            for (int y = foot; y < deck; y++) {
                put(along, y, across, Kind.PILLAR, 0);
            }
            return true;
        }

        private void post(int along, int across) {
            int foot = top(along, across);
            for (int y = 0; y < POST; y++) {
                put(along, foot + y, across, Kind.POST, 0);
            }
            put(along, foot + POST, across, Kind.LANTERN, 0);
        }

        Optional<BridgeSite> lanterns() {
            int base = base(SHORT, 0, LOW_HEADROOM);
            if (base == Integer.MIN_VALUE || at(0, base - 1, 0) != Cell.NATURAL) {
                return Optional.empty();
            }
            post(-SHORT, -WIDE);
            post(SHORT, WIDE);
            return Optional.of(new BridgeSite(x, base, z, alongX, false, pieces));
        }
    }

    // ---- Looking for it

    /**
     * From near to far around a forge, a little at each call. Land that is not there yet is not asked for: {@link #blind} says
     * whether there was any.
     */
    public static final class Search {
        private static final int NEAREST = 61;
        private static final int WANTED = 120;
        private static final int FURTHEST = 240;

        private final int x;
        private final int z;
        private final boolean whole;
        private double radius = NEAREST;
        private int turn;
        private boolean blind;

        private Search(int x, int z, boolean whole) {
            this.x = x;
            this.z = z;
            this.whole = whole;
        }

        public static Search bridge(int x, int z) { return new Search(x, z, true); }

        public static Search lanterns(int x, int z) { return new Search(x, z, false); }

        public boolean over() { return radius > FURTHEST; }

        /** It has passed over a place that was not there to be seen, or that was refused: another day it may be found. */
        public boolean blind() { return blind; }

        /**
         * @param places how many to look at now
         * @param good   what else it has to be
         */
        public Optional<BridgeSite> look(Land land, int places, Predicate<BridgeSite> good) {
            for (int i = 0; i < places && !over(); i++) {
                double apart = radius < WANTED ? 4 : 6;
                int around = (int) (2 * Math.PI * radius / apart);
                // Not always the same side, but always the same one for the same forge.
                double angle = 2 * Math.PI * (turn / 2) / around + Math.floorMod(x * 31 + z * 17, 360);
                int atX = x + (int) Math.round(radius * Math.cos(angle));
                int atZ = z + (int) Math.round(radius * Math.sin(angle));
                boolean alongX = turn % 2 == 0;
                if (++turn >= 2 * around) {
                    turn = 0;
                    radius += apart;
                }
                if (!land.loaded(atX, atZ)) {
                    blind = true;
                    continue;
                }
                Optional<BridgeSite> site = whole ? fits(land, atX, atZ, alongX) : BridgeSite.lanterns(land, atX, atZ, alongX);
                if (site.isPresent()) {
                    if (good.test(site.get())) {
                        return site;
                    }
                    blind = true;
                }
            }
            return Optional.empty();
        }
    }

    // ---- Once it stands

    private double along(double atX, double atZ) { return alongX ? atX - x - 0.5 : atZ - z - 0.5; }

    private double across(double atX, double atZ) { return alongX ? atZ - z - 0.5 : atX - x - 0.5; }

    /** Somebody with their feet here has stepped on it. */
    public boolean on(double atX, double y, double atZ) {
        double half = whole ? LONG - 2 : SHORT + 0.5;
        return Math.abs(along(atX, atZ)) <= half && Math.abs(across(atX, atZ)) <= WIDE + 0.1 && y > floor - 1.1 && y < floor + 4;
    }

    /** Somebody here has not left it yet: they may have fallen off, or gone as far as the ground beyond. */
    public boolean near(double atX, double atZ) {
        return Math.abs(along(atX, atZ)) <= LONG + 6 && Math.abs(across(atX, atZ)) <= WIDE + 6;
    }

    /** The same one, without what it is made of. */
    public BridgeSite bare() { return new BridgeSite(x, floor, z, alongX, whole, List.of()); }

    /** {@link #bare}. */
    public String write() {
        return x + " " + floor + " " + z + " " + (alongX ? "x" : "z") + " " + (whole ? "bridge" : "lanterns");
    }

    /** Nothing if it says nothing that makes sense. */
    public static Optional<BridgeSite> read(String text) {
        String[] parts = text.split(" ");
        if (parts.length != 5) {
            return Optional.empty();
        }
        try {
            return Optional.of(new BridgeSite(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), Integer.parseInt(parts[2]),
                    parts[3].equals("x"), parts[4].equals("bridge"), List.of()));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }
}
