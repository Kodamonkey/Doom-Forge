package dev.doomforge.deep.core;

/**
 * The hall of the Deep Forge, block by block, seen from its middle: x grows to the east, z to the south and
 * {@code up} counts from the floor, which is 0. A round floor hangs from chains over a lake of lava, inside a
 * shaft; the great mouth of the forge opens in the north wall and players come in from the south.
 */
public final class HallPlan {
    /** What stands on a block of the hall. */
    public enum Part {
        AIR,
        /** The black iron plates of the floor. */
        PLATE,
        /** Large smooth tiles: around the anvil and between two wedges. */
        TILE,
        /** The low border that keeps a careless step from being the last. */
        RIM,
        /** Where the metal runs when the forge is lit. */
        CHANNEL,
        ANVIL, ANVIL_BASE, ANVIL_LIP,
        /** Under the floor, out of the light. */
        KEEL,
        WALL, RIB,
        /** Slits in the ribs with fire behind. */
        EMBER,
        CHAIN,
        /** The mouth: its lips, its teeth, and the fire inside. */
        MAW, TOOTH, FIRE,
        GATE,
        LAVA, BED
    }

    /** From the middle to the last block of the floor: 45 across. */
    public static final int FLOOR = 22;
    private static final double EDGE = 22.4;
    /** The border stands on the last ring. */
    private static final double RIM = 21.0;
    /** Inside of the shaft. */
    public static final int SHAFT = 36;
    public static final int TOP = 44;
    /** The far wall of the great mouth, which burns: so far from the middle to the north. */
    public static final int FIRE = SHAFT - 1;
    /** Surface of the lava. */
    public static final int LAVA = -34;
    public static final int BOTTOM = LAVA - 1;

    /** The floor is cut in this many wedges, and every third one burns at the same time. */
    public static final int WEDGES = 9;
    public static final int THIRDS = 3;
    private static final double WEDGE = 2 * Math.PI / WEDGES;
    /** Nothing burns closer to the middle than this. */
    public static final double HEARTH = 4.0;
    private static final double[] RINGS = {8.0, 14.0, 19.5};

    /** Where people come in, how far from the middle to the south, and the gate behind them. */
    public static final double ARRIVAL = 18.5;
    public static final double EXIT = 23.6;
    private static final int GATE_HALF = 2;
    private static final int LANDING = 25;

    private static final int CHAINS = 6;
    private static final int RIBS = 12;

    private HallPlan() {}

    public static Part at(int x, int up, int z) {
        double r = Math.hypot(x, z);
        if (up > TOP || up < BOTTOM || r > SHAFT + 3) return Part.AIR;
        if (r > SHAFT - 5) return shaft(x, up, z, r);
        if (up == BOTTOM) return Part.BED;
        if (up == LAVA) return Part.LAVA;
        Part gate = gate(x, up, z);
        if (gate != null) return gate;
        if (up == 0) return r <= EDGE ? floor(x, z, r) : chain(x, up, z, r);
        if (up < 0) return r <= keel(up) ? Part.KEEL : Part.AIR;
        Part anvil = anvil(x, up, z);
        if (anvil != Part.AIR) return anvil;
        if (up == 1 && r > RIM && r <= EDGE) return Part.RIM;
        return chain(x, up, z, r);
    }

    private static Part floor(int x, int z, double r) {
        if (r < HEARTH - 0.4) return Part.TILE;
        if (channel(x, z, r)) return Part.CHANNEL;
        double border = fromBorder(x, z, r);
        return r > RIM || border < 0.55 || Math.abs(r - 11) < 0.5 ? Part.TILE : Part.PLATE;
    }

    /** One straight line down the middle of each wedge and three arcs across it. */
    private static boolean channel(int x, int z, double r) {
        double border = fromBorder(x, z, r);
        double half = r * Math.sin(WEDGE / 2);
        if (r > HEARTH + 0.3 && r < RINGS[2] + 0.5 && half - border < 0.62) return true;
        for (double ring : RINGS) {
            if (Math.abs(r - ring) < 0.52 && border > 1.1) return true;
        }
        return false;
    }

    /** Blocks to the nearest line between two wedges. */
    private static double fromBorder(double x, double z, double r) {
        double inside = turn(x, z) % WEDGE;
        return r * Math.sin(Math.min(inside, WEDGE - inside));
    }

    /** Angle from the south towards the east, from 0 to a full turn. */
    private static double turn(double x, double z) {
        double a = Math.atan2(x, z);
        return a < 0 ? a + 2 * Math.PI : a;
    }

    /** Which part of the floor burns with this place: 0, 1 or 2; -1 where nothing ever burns. */
    public static int third(double x, double z) {
        double r = Math.hypot(x, z);
        return r < HEARTH || r > EDGE + 0.5 ? -1 : (int) (turn(x, z) / WEDGE) % THIRDS;
    }

    /** Blocks from here to the nearest place that does not burn with it. */
    public static double wayOut(double x, double z) {
        double r = Math.hypot(x, z);
        return Math.min(fromBorder(x, z, r), Math.max(0, r - HEARTH));
    }

    /** Angle of the middle of a wedge, from the south towards the east. */
    public static double middle(int wedge) { return (wedge + 0.5) * WEDGE; }

    public static double wedgeWidth() { return WEDGE; }

    /** The floor ends in a cone, like the bottom of a bell. */
    private static double keel(int up) {
        if (up >= -2) return EDGE - 1 + (up + 1) * 0.6;
        double down = -up - 2;
        return Math.max(2.4, 20.4 - down * 1.9);
    }

    /**
     * Whether his anvil stops somebody that wide, {@code half} to each side, on a straight run from one place to somebody
     * at another. Who is against it but runs away from it is free.
     */
    public static boolean anvilBars(double x, double z, double toX, double toZ, double half) {
        double length = Math.hypot(toX - x, toZ - z);
        // Bodies touch before their middles meet; and whoever leans on it is not stopped by it.
        double runs = Math.max(0, length - half - 0.3) / Math.max(1.0E-6, length);
        double wide = half - 0.05;
        double[] along = cut(x, (toX - x) * runs, -2.5 - wide, 3.5 + wide);
        double[] across = cut(z, (toZ - z) * runs, -1.5 - wide, 1.5 + wide);
        return Math.max(along[0], across[0]) < Math.min(along[1], across[1]);
    }

    /** Between which parts of the way, from 0 to 1, somebody who starts at {@code from} is inside of both limits. */
    private static double[] cut(double from, double way, double low, double high) {
        if (Math.abs(way) < 1.0E-9) return from > low && from < high ? new double[] {0, 1} : new double[] {1, 0};
        double a = (low - from) / way, b = (high - from) / way;
        return new double[] {Math.max(0, Math.min(a, b)), Math.min(1, Math.max(a, b))};
    }

    /** Five blocks long from west to east, with a horn at the east end; two high. */
    private static Part anvil(int x, int up, int z) {
        if (up == 1) return Math.abs(x) <= 1 && z == 0 ? Part.ANVIL
                : Math.abs(x) <= 2 && Math.abs(z) <= 1 ? Part.ANVIL_BASE : Part.AIR;
        if (up != 2 || Math.abs(z) > 1) return Part.AIR;
        if (x >= -2 && x <= 2) return z == 0 ? Part.ANVIL : Part.ANVIL_LIP;
        return x == 3 && z == 0 ? Part.ANVIL_LIP : Part.AIR;
    }

    /** A short landing over the edge and an arch, where the light waits. */
    private static Part gate(int x, int up, int z) {
        if (z < FLOOR - 1 || z > LANDING || Math.abs(x) > GATE_HALF + 2) return null;
        boolean inside = Math.abs(x) <= GATE_HALF;
        if (up == 0 && Math.abs(x) <= GATE_HALF + 1 && z >= FLOOR - 1) return Part.TILE;
        if (up == -1 && inside) return Part.GATE;
        if (up == 1 && inside) return Part.AIR; // The border opens here.
        if (z != LANDING - 1 || up < 1) return null;
        boolean post = Math.abs(x) == GATE_HALF + 1 && up <= 5 || Math.abs(x) == GATE_HALF + 2 && up <= 2;
        boolean lintel = up == 6 && Math.abs(x) <= GATE_HALF + 2 || up == 5 && Math.abs(x) == GATE_HALF
                || up == 7 && Math.abs(x) <= 1 || up == 8 && x == 0;
        return post || lintel ? Part.GATE : null;
    }

    private static Part shaft(int x, int up, int z, double r) {
        Part maw = maw(x, up, z, r);
        if (maw != null) return maw;
        double rib = turn(x, z) / (2 * Math.PI / RIBS);
        double off = Math.abs(rib - Math.rint(rib)) * (2 * Math.PI / RIBS) * r;
        // The ribs lean over the hall as they rise.
        double lean = up > 18 ? (up - 18) * 0.16 : 0;
        if (off < 1.7 && r > SHAFT - 1.6 - lean && r <= SHAFT + 1) {
            boolean slit = off < 0.6 && r < SHAFT - 0.6 - lean && Math.floorMod(up + 40, 11) < 6;
            return slit ? Part.EMBER : Part.RIB;
        }
        if (r > SHAFT && r <= SHAFT + 1.5) return Part.WALL;
        if (r > SHAFT) return Part.AIR;
        if (up == BOTTOM) return Part.BED;
        if (up == LAVA) return Part.LAVA;
        return chain(x, up, z, r);
    }

    /** The great mouth: a pointed arch 23 wide with teeth above and below, and two vents over it like eyes. */
    private static Part maw(int x, int up, int z, double r) {
        if (z > -SHAFT + 11 || Math.abs(x) > 15 || up < -9 || up > 33) return null;
        int depth = -z; // Its face is flat, some blocks in front of the wall.
        int face = SHAFT - 6;
        double open = arch(up, 11, -4, 20);
        double lips = arch(up, 14.5, -8, 24);
        boolean eye = Math.abs(Math.abs(x) - 7.5 + (up - 26) * 0.45) < 3.2 - Math.abs(up - 26) * 0.55 && Math.abs(up - 26) <= 3;
        if (depth < face || r > SHAFT + 1.5) return null;
        boolean brow = up > 16 && up <= 32 && Math.abs(x) <= 14.5 - Math.max(0, up - 25) * 1.1;
        if (Math.abs(x) <= open) {
            if (depth <= face + 1) return tooth(x, up, open) ? Part.TOOTH : Part.AIR;
            return depth >= FIRE ? Part.FIRE : Part.AIR;
        }
        if (eye && brow) return depth >= face + 2 ? Part.FIRE : depth <= face ? Part.AIR : Part.AIR;
        if (Math.abs(x) <= lips || brow) return depth <= face + 5 ? Part.MAW : null;
        return null;
    }

    /** Half the width of an arch at this height, or -1 outside of it. */
    private static double arch(int up, double half, int foot, int top) {
        if (up < foot || up > top) return -1;
        double spring = foot + (top - foot) * 0.45;
        if (up <= spring) return half;
        double t = (up - spring) / (top + 1 - spring);
        return half * Math.sqrt(1 - t * t);
    }

    private static boolean tooth(int x, int up, double open) {
        int slot = Math.floorMod(x + 1, 4);
        if (slot == 3) return false;
        int narrow = slot == 1 ? 0 : 2;
        boolean above = arch(up + 5 - narrow, 11, -4, 20) < Math.abs(x);
        boolean below = up <= -1 - narrow;
        return above || below;
    }

    /** Six chains go up from the border of the floor to the walls: links seen by turns from the front and from the side. */
    private static Part chain(int x, int up, int z, double r) {
        if (r < FLOOR - 1.5 || up < 0) return Part.AIR;
        double t = (r - FLOOR) / (SHAFT + 1.0 - FLOOR);
        double middle = 1 + t * 30;
        double sector = turn(x, z) / (2 * Math.PI / CHAINS) - 0.5;
        double off = (sector - Math.rint(sector)) * (2 * Math.PI / CHAINS) * r;
        if (Math.abs(off) > 2 || Math.abs(up - middle) > 7) return Part.AIR;
        // Along the chain, and away from it within the plane it rises in.
        double length = Math.hypot(SHAFT + 1.0 - FLOOR, 30);
        double run = ((r - FLOOR) * (SHAFT + 1.0 - FLOOR) + (up - 1) * 30) / length;
        double away = ((up - 1) * (SHAFT + 1.0 - FLOOR) - (r - FLOOR) * 30) / length;
        double link = Math.floorMod((int) Math.floor(run), 10);
        boolean flat = link < 6;
        double across = flat ? Math.abs(off) : Math.abs(away);
        double thin = flat ? Math.abs(away) : Math.abs(off);
        if (thin > 0.75) return Part.AIR;
        boolean end = link == 0 || link == 5 || link == 6 || link == 9;
        return across <= 1.6 && (across > 0.8 || end) || !flat && across <= 0.8 && end ? Part.CHAIN : Part.AIR;
    }

    /** Whether somebody there is still in the hall: on the floor, on the landing or in the air over them. */
    public static boolean holds(double x, double up, double z) {
        double r = Math.hypot(x, z);
        return up > -3 && up < 24 && (r < EDGE + 2.6 || Math.abs(x) < GATE_HALF + 2.5 && z > 0 && z < LANDING + 1);
    }

    /** Whether somebody as wide as the smith leans there on the round border of the floor, which is made of steps of a block. */
    public static boolean leansOnRim(double x, double z) { return Math.hypot(x, z) > 18.8; }

    /** How much of a way of length 1 goes against the border: 1 is head on. */
    public static double intoRim(double x, double z, double wayX, double wayZ) {
        return (wayX * x + wayZ * z) / Math.max(1.0E-6, Math.hypot(x, z));
    }

    /** Whether there is floor under somebody there. */
    public static boolean bears(double x, double z) {
        Part under = at((int) Math.floor(x + 0.5), 0, (int) Math.floor(z + 0.5));
        return Math.hypot(x, z) < LANDING + 1 && under != Part.AIR && under != Part.CHAIN;
    }

    /** The nearest place of the open floor to come back to from there. */
    public static double[] backFrom(double x, double z) {
        double r = Math.hypot(x, z);
        if (r < 1) return new double[] {0, ARRIVAL};
        return new double[] {x / r * ARRIVAL, z / r * ARRIVAL};
    }
}
