package dev.doomforge.ruin.foundry.core;

/**
 * The stairs that turn around a well, and the building on the surface where the first of them starts. All of it is
 * drawn from the foot: height 0 is the floor below and {@code rise} the one above.
 */
final class Shafts {
    /** The stair is four blocks wide around a middle of five. */
    private static final int IN = 6;
    private static final int CORE = 2;
    static final int STEPS = 5;
    private static final int ROOF = 7;
    /** The building over its own floor: walls, chimney and all. */
    private static final int WALLS = 9;
    private static final int CHIMNEY = 32;
    static final int ABOVE = CHIMNEY + 3;

    private Shafts() {
    }

    /** Side, in the drawing's directions, whose middle the last flight covers at the foot. */
    static Side foot(int rise) {
        return Side.NORTH.turn((rise + STEPS - 1) / STEPS);
    }

    static void stairs(Painter upper) {
        Painter p = upper.lifted(-Room.DROP);
        Style s = Style.WORKS;
        int rise = Room.DROP;
        well(p, s, rise + ROOF);
        p.fill(-IN - 1, rise + ROOF, -IN - 1, IN + 1, rise + ROOF, IN + 1, s.wall);
        boolean open = p.pick(1, 2) == 0;
        spiral(p, s, rise, open);
        if (open) {
            lights(p, rise);
        } else {
            chimney(p, rise + ROOF - 1);
        }
        for (Side side : Side.values()) {
            if (side != Side.NORTH && p.room().opens(side)) {
                Shell.way(p, s, side, IN + 1, Room.HALF);
            }
        }
        Shell.way(upper, s, Side.NORTH, IN + 1, Room.HALF);
        lamps(p, rise + 4);
        // Low over every landing and at the foot: whoever waits on the stairs shows against them.
        for (int b = 1; b < rise + 3; b += b % 5 == 1 ? 1 : 4) {
            for (Side side : Side.values()) {
                p.onSide(side, -CORE - 3, b, IN + 1, Mat.LAMP);
                p.onSide(side, CORE + 3, b, IN + 1, Mat.LAMP);
            }
        }
        for (int b = rise + 1; b <= rise + 2; b++) {
            for (int along = -CORE; along <= CORE; along += CORE) {
                p.onSide(Side.EAST, along, b, IN + 1, Mat.LAMP);
                p.onSide(Side.SOUTH, along, b, IN + 1, Mat.LAMP);
                p.onSide(Side.WEST, along, b, IN + 1, Mat.LAMP);
            }
        }
        p.onSide(Side.NORTH, -IN, rise - 1, IN, Mat.LAMP);
        p.onSide(Side.NORTH, IN, rise - 1, IN, Mat.LAMP);
    }

    static void entrance(Painter p) {
        Style s = Style.WORKS;
        int rise = p.room().rise();
        well(p, s, rise);
        Surface.building(p.lifted(rise), IN);
        spiral(p, s, rise, false);
        chimney(p, rise + WALLS + 3);
        for (Side side : Side.values()) {
            if (p.room().opens(side)) {
                Shell.way(p, s, side, IN + 1, Room.HALF);
            }
        }
        lamps(p, rise - 2);
        Surface.stack(p.lifted(rise), WALLS + 4, CHIMNEY);
    }

    /** Floor, walls and the hole between them, up to {@code top}. */
    private static void well(Painter p, Style s, int top) {
        p.fill(-IN - 1, -3, -IN - 1, IN + 1, -2, IN + 1, s.wall);
        p.worn(-IN - 1, -1, -IN - 1, IN + 1, -1, IN + 1, s.floor, s.floorWorn, 0.14);
        for (int b = 0; b < top; b++) {
            for (int i = -IN - 1; i <= IN + 1; i++) {
                for (Side side : Side.values()) {
                    // Rings of iron hold the brick.
                    p.onSide(side, i, b, IN + 1, b % 5 == 0 ? Mat.PLATE : p.grain(i, b, side.ordinal()) < 0.14 ? s.wallWorn : s.wall);
                }
            }
        }
        p.fill(-IN, 0, -IN, IN, top - 1, IN, Mat.AIR);
    }

    /** From a landing in the north at {@code rise} down to the floor, clockwise, five steps on each side. */
    private static void spiral(Painter p, Style s, int rise, boolean open) {
        for (int along = -IN; along <= IN; along++) {
            for (int away = CORE + 1; away <= IN; away++) {
                p.onSide(Side.NORTH, along, rise - 1, away, s.floor);
                p.onSide(Side.NORTH, along, rise - 2, away, Cell.top(Mat.BRICK_SLAB, Side.NORTH));
            }
        }
        int flights = (rise + STEPS - 1) / STEPS;
        int level = rise;
        for (int i = 1; i <= flights; i++) {
            Side side = Side.NORTH.turn(i);
            int steps = i == 1 ? rise - STEPS * (flights - 1) : STEPS;
            boolean last = i == flights;
            for (int k = 1; k <= STEPS; k++) {
                int along = k - 1 - CORE;
                int down = k - (STEPS - steps);
                for (int away = CORE + 1; away <= IN; away++) {
                    if (down <= 0) {
                        p.onSide(side, along, level - 1, away, s.floor);
                        p.onSide(side, along, level - 2, away, Cell.top(Mat.BRICK_SLAB, side));
                        continue;
                    }
                    p.onSide(side, along, level - down, away, Cell.of(Mat.TILE_STAIRS, side.turn(3)));
                    for (int b = last ? 0 : level - down - 1; b < level - down; b++) {
                        p.onSide(side, along, b, away, last ? s.wall : Mat.BRICK);
                    }
                }
                if (open) {
                    rail(p, side, along, level - Math.max(0, down) - 1);
                }
            }
            level -= steps;
            if (last) {
                break;
            }
            for (int along = CORE + 1; along <= IN; along++) {
                for (int away = CORE + 1; away <= IN; away++) {
                    p.onSide(side, along, level - 1, away, along == IN && away == IN ? Mat.LAMP : s.floor);
                    p.onSide(side, along, level - 2, away, Cell.top(Mat.BRICK_SLAB, side));
                }
            }
        }
        if (open) {
            for (int along = -CORE; along <= CORE; along++) {
                rail(p, Side.NORTH, along, rise - 1);
            }
        }
    }

    /** A beam that goes along the inner edge, with a parapet on it and a light halfway. */
    private static void rail(Painter p, Side side, int along, int floor) {
        p.onSide(side, along, floor, CORE, Mat.PLATE);
        p.onSide(side, along, floor + 1, CORE, Mat.BRICK_WALL);
        if (along == 0) {
            p.onSide(side, along, floor + 2, CORE, Mat.LANTERN);
        }
    }

    /** Down the middle of an open well, lamps on a chain. */
    private static void lights(Painter p, int rise) {
        for (int b = 4; b < rise + ROOF; b++) {
            p.set(0, b, 0, b % 4 == 0 && b < rise + 2 ? Mat.LAMP : Mat.CHAIN);
        }
    }

    /** The chimney everything turns around, with the fire showing between its ribs. */
    private static void chimney(Painter p, int top) {
        for (int b = 0; b < top; b++) {
            int band = b % 6;
            boolean fire = band >= 2 && band <= 4 && b + 2 < top;
            for (int a = -CORE; a <= CORE; a++) {
                for (int c = -CORE; c <= CORE; c++) {
                    int far = Math.max(Math.abs(a), Math.abs(c));
                    boolean corner = Math.abs(a) == CORE && Math.abs(c) == CORE;
                    Mat mat = band == 0 ? Mat.PLATE
                            : corner ? Mat.BLACKSTONE
                            : !fire ? Mat.BRICK
                            : far == CORE ? Mat.GRATE : Mat.LAVA;
                    p.set(a, b, c, mat);
                }
            }
        }
    }

    /** In the outer wall, where a turn begins. */
    private static void lamps(Painter p, int top) {
        for (int b = 3; b < top; b += 5) {
            for (Side side : Side.values()) {
                if (b == 3 || (b / 5 + side.ordinal()) % 2 == 0) {
                    p.onSide(side, -4, b, IN + 1, Mat.LAMP);
                    p.onSide(side, 4, b, IN + 1, Mat.LAMP);
                }
            }
        }
    }
}
