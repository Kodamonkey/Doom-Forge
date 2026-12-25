package dev.doomforge.ruin.foundry.core;

import java.util.List;

/** The two rooms that are won with the feet: the corridor of fire and the hole. */
final class WayRooms {
    /** From where to where they go: two cells but for the walls. */
    static final int START = -8;
    static final int END = Room.PITCH + 8;
    private static final int EDGE = Room.PITCH + Room.HALF;

    /** Half the corridor of fire. */
    static final int JETS_W = 4;
    private static final int JETS_H = 6;
    static final int FIRST_LINE = -3;
    /** Blocks between lines of fire: one of flame and the rest to stand on. */
    static final int LINE_GAP = 5;

    static final int PIT_W = 6;
    private static final int PIT_H = 8;
    /** The floor of the hole, for the feet. */
    static final int PIT_FLOOR = -6;
    /** Where the near edge ends and the far one starts. */
    static final int NEAR_EDGE = -4;
    static final int FAR_EDGE = END - 4;

    private WayRooms() {
    }

    private static void ends(Painter p, Style s) {
        Shell.way(p, s, Side.NORTH, -START + 1, Room.HALF);
        Shell.way(p, s, Side.SOUTH, END + 1, EDGE);
    }

    // Fire.

    static void jets(Painter p) {
        Style s = Style.BURNT;
        Shell.room(p, s, JETS_W, START, END, JETS_H);
        // Its walls are thick: the pipes run inside.
        for (int side = -1; side <= 1; side += 2) {
            p.fill(side * (JETS_W + 2), -2, START - 1, side * (JETS_W + 2), JETS_H, END + 1, Mat.BRICK);
        }
        ends(p, s);
        boolean floor = p.pick(1, 2) == 0;
        boolean left = p.pick(2, 2) == 0;
        int line = 0;
        for (int c = FIRST_LINE; c < END - 4; c += LINE_GAP) {
            if (floor) {
                lanes(p, c, line, left);
            } else {
                acrossWalls(p, c, line, (line & 1) == 0 == left);
            }
            rib(p, c - 2);
            line++;
        }
        rib(p, FIRST_LINE + line * LINE_GAP - 2);
        p.set(0, 0, END - 3, Cell.of(Mat.TRAP, Side.NORTH, Garrison.JETS.ordinal()));
    }

    /** An arch with its lamps, where nothing burns. */
    private static void rib(Painter p, int c) {
        for (int side = -1; side <= 1; side += 2) {
            p.fill(side * JETS_W, 0, c, side * JETS_W, JETS_H - 1, c, Mat.BLACKSTONE);
            p.set(side * JETS_W, 3, c, Mat.LAMP);
            p.set(side * (JETS_W - 1), JETS_H - 1, c, Cell.top(Mat.BRICK_STAIRS, side < 0 ? Side.WEST : Side.EAST));
        }
        p.fill(-JETS_W, -1, c, JETS_W, -1, c, Mat.TILE);
    }

    /** Fire from one wall to the other. */
    private static void acrossWalls(Painter p, int c, int line, boolean fromWest) {
        int wall = fromWest ? -JETS_W - 1 : JETS_W + 1;
        Side blows = fromWest ? Side.EAST : Side.WEST;
        for (int b = 0; b < 2; b++) {
            p.set(wall, b, c, Cell.of(Mat.JET, blows, line & 3));
        }
        p.fill(-JETS_W, -1, c, JETS_W, -1, c, Mat.COAL);
        p.set(-wall, 0, c, Mat.COAL);
        p.set(-wall, 1, c, Mat.COAL);
    }

    /** Three mouths in the floor that take turns: there is always a lane to run by. */
    private static void lanes(Painter p, int c, int line, boolean mirror) {
        for (int lane = -1; lane <= 1; lane++) {
            int turn = mirror ? -lane : lane;
            for (int a = -1; a <= 1; a++) {
                for (int d = -1; d <= 1; d++) {
                    p.set(lane * 3 + a, -1, c + d, p.grain(lane * 3 + a, 3, c + d) < 0.6 ? Mat.COAL : Mat.BASALT);
                }
            }
            p.set(lane * 3, -1, c, Cell.of(Mat.JET, Side.NORTH, Mat.JET_UP + (turn + line + 1 & 3)));
        }
    }

    // The hole.

    static void pit(Painter p) {
        Style s = Style.WORKS;
        Shell.room(p, s, PIT_W, START, END, PIT_H);
        int low = PIT_FLOOR;
        p.fill(-PIT_W - 1, low - 2, START - 1, PIT_W + 1, low - 2, END + 1, s.wall);
        p.worn(-PIT_W - 1, low - 1, START - 1, PIT_W + 1, -1, END + 1, s.wall, s.wallWorn, 0.14);
        p.fill(-PIT_W, low, NEAR_EDGE + 1, PIT_W, -1, FAR_EDGE - 1, Mat.AIR);
        for (int a = -PIT_W; a <= PIT_W; a++) {
            for (int c = NEAR_EDGE + 1; c < FAR_EDGE; c++) {
                double g = p.grain(a, low, c);
                p.set(a, low - 1, c, g < 0.12 ? Mat.MAGMA : g < 0.5 ? Mat.BASALT : Mat.TILE);
            }
        }
        // Fire at the bottom, behind bars, all along.
        for (int c = NEAR_EDGE + 3; c < FAR_EDGE - 2; c += 4) {
            for (int side = -1; side <= 1; side += 2) {
                for (int d = 0; d < 2; d++) {
                    for (int b = low; b < low + 2; b++) {
                        p.set(side * (PIT_W + 1), b, c + d, Mat.GRATE);
                        p.set(side * (PIT_W + 2), b, c + d, Mat.LAVA);
                        p.set(side * (PIT_W + 3), b, c + d, s.wall);
                    }
                    p.set(side * (PIT_W + 2), low - 1, c + d, s.wall);
                    p.set(side * (PIT_W + 2), low + 2, c + d, s.wall);
                }
                p.fill(side * (PIT_W + 2), low, c - 1, side * (PIT_W + 2), low + 1, c - 1, s.wall);
                p.fill(side * (PIT_W + 2), low, c + 2, side * (PIT_W + 2), low + 1, c + 2, s.wall);
            }
        }
        for (int edge = 0; edge < 2; edge++) {
            int from = edge == 0 ? START : FAR_EDGE;
            int to = edge == 0 ? NEAR_EDGE : END;
            p.fill(-PIT_W, -1, from, PIT_W, -1, to, s.floor);
            p.fill(-PIT_W, -1, edge == 0 ? to : from, PIT_W, -1, edge == 0 ? to : from, Mat.PLATE);
            for (int side = -1; side <= 1; side += 2) {
                p.set(side * (PIT_W + 1), 3, edge == 0 ? to - 1 : from + 1, Mat.LAMP);
                p.set(side * PIT_W, 0, edge == 0 ? to : from, Mat.BRICK_WALL);
                p.set(side * PIT_W, 1, edge == 0 ? to : from, Mat.LANTERN);
            }
        }
        // The way back up, only to the edge one came from.
        for (int side = -1; side <= 1; side += 2) {
            for (int b = low; b < 0; b++) {
                p.set(side * 3, b, NEAR_EDGE + 1, Cell.of(Mat.LADDER, Side.SOUTH));
            }
        }
        ends(p, s);
        for (Leaps.Pad pad : pads(p)) {
            pad(p, pad, low);
        }
        // Ribs of iron on the walls, with their lamps, down into the dark.
        for (int c = NEAR_EDGE + 5; c < FAR_EDGE - 2; c += 8) {
            for (int side = -1; side <= 1; side += 2) {
                p.fill(side * PIT_W, low, c, side * PIT_W, PIT_H - 1, c, Mat.PLATE);
                p.set(side * PIT_W, 2, c, Mat.LAMP);
                p.set(side * PIT_W, low + 3, c, Mat.LAMP);
            }
        }
        p.set(0, 0, END - 1, Cell.of(Mat.TRAP, Side.NORTH, Garrison.PIT.ordinal()));
    }

    static List<Leaps.Pad> pads(Painter p) {
        return Leaps.pads(p.seed, p.pick(1, 3));
    }

    private static void pad(Painter p, Leaps.Pad pad, int low) {
        int top = pad.up() - 1;
        for (int a = pad.a() - pad.half(); a <= pad.a() + pad.half(); a++) {
            for (int c = pad.c() - pad.half(); c <= pad.c() + pad.half(); c++) {
                boolean corner = Math.abs(a - pad.a()) == pad.half() && Math.abs(c - pad.c()) == pad.half();
                boolean middle = a == pad.a() && c == pad.c();
                if (pad.hanging()) {
                    // A light in the middle of each: where to land has to be seen before jumping.
                    p.set(a, top, c, middle ? Mat.LAMP : Mat.PLATE);
                    if (corner) {
                        Shell.chain(p, a, c, top + 1, PIT_H);
                    }
                } else {
                    p.set(a, top, c, middle ? Mat.LAMP : corner ? Mat.PLATE : Mat.TILE);
                    if (!corner) {
                        p.set(a, top - 1, c, Mat.BRICK);
                    }
                }
            }
        }
        if (!pad.hanging()) {
            for (Side side : Side.values()) {
                p.set(pad.a() + side.dx, top - 1, pad.c() + side.dz, Cell.top(Mat.BRICK_STAIRS, side.opposite()));
            }
            p.fill(pad.a(), low, pad.c(), pad.a(), top - 1, pad.c(), Mat.BASALT_PILLAR);
            for (Side side : Side.values()) {
                p.set(pad.a() + side.dx, low, pad.c() + side.dz, Cell.of(Mat.BRICK_STAIRS, side.opposite()));
            }
        }
    }
}
