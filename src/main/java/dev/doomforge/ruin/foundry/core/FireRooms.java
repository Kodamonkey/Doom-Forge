package dev.doomforge.ruin.foundry.core;

/** The two rooms with a fire to light: the chapel with its forge and the one with a crucible. */
final class FireRooms {
    private static final int W = 7;

    private FireRooms() {
    }

    static void chapel(Painter p) {
        Style s = Style.HOLY;
        int h = 10;
        Shell.room(p, s, W, -W, W, h);
        Shell.ways(p, s, W + 1);
        for (Side side : Side.values()) {
            if (!p.opens(side)) {
                window(p, side);
            }
        }
        // A cross of black stone on the floor, from door to door, with the forge where it meets.
        for (int i = -W; i <= W; i++) {
            for (int d = -1; d <= 1; d++) {
                p.set(d, -1, i, Mat.BLACKSTONE);
                p.set(i, -1, d, Mat.BLACKSTONE);
            }
        }
        for (int a = -2; a <= 2; a++) {
            for (int c = -2; c <= 2; c++) {
                boolean rim = Math.abs(a) == 2 || Math.abs(c) == 2;
                if (!rim) {
                    p.set(a, 0, c, Mat.CHISELED);
                } else if (Math.abs(a) != Math.abs(c)) {
                    Side up = Math.abs(a) == 2 ? a < 0 ? Side.EAST : Side.WEST : c < 0 ? Side.SOUTH : Side.NORTH;
                    p.set(a, 0, c, Cell.of(Mat.BRICK_STAIRS, up));
                } else {
                    p.set(a, 0, c, Mat.BLACKSTONE);
                    p.set(a, 1, c, Cell.of(Mat.CANDLES, Side.NORTH, 3 + p.pick(a * 3 + c, 2)));
                }
            }
        }
        p.set(0, 1, 0, Mat.FORGE);
        // Its hood, open to the smoke.
        for (Side side : Side.values()) {
            p.set(side.dx, h - 1, side.dz, Cell.top(Mat.BRICK_STAIRS, side));
        }
        for (int a = -5; a <= 5; a += 10) {
            for (int c = -5; c <= 5; c += 10) {
                p.fill(a, 0, c, a, h - 1, c, Mat.TUFF_POLISHED);
                p.set(a, 0, c, Mat.BLACKSTONE);
                p.set(a, h - 2, c, Mat.TUFF_CHISELED);
                p.set(a, 3, c, Mat.LAMP);
                for (Side side : Side.values()) {
                    p.set(a + side.dx, h - 1, c + side.dz, Cell.top(s.stairs, side.opposite()));
                    p.set(a + side.dx, 0, c + side.dz, Cell.of(s.stairs, side.opposite()));
                }
                int inA = a < 0 ? 1 : -1;
                Shell.lantern(p, a + inA * 2, c, 5, h);
            }
        }
        // Where they sat to listen to the hammer.
        for (int c = -5; c <= 5; c += 2) {
            if (Math.abs(c) == 3) {
                for (int side = -1; side <= 1; side += 2) {
                    p.set(side * 4, 0, c, Cell.of(Mat.WOOD_STAIRS, c < 0 ? Side.NORTH : Side.SOUTH));
                    p.set(side * 3, 0, c, Cell.of(Mat.WOOD_STAIRS, c < 0 ? Side.NORTH : Side.SOUTH));
                }
            }
        }
        p.set(-3, 0, -6, Cell.of(Mat.STELE, Side.SOUTH, 2));
    }

    /** Fire behind coloured glass, three wide and tall. */
    private static void window(Painter p, Side side) {
        for (int along = -2; along <= 2; along++) {
            for (int b = 0; b <= 8; b++) {
                boolean glass = Math.abs(along) < 2 && b >= 2 && b <= (along == 0 ? 7 : 6);
                boolean mullion = glass && b == 4;
                p.onSide(side, along, b, W + 1, mullion ? Mat.BLACKSTONE : glass ? Mat.GLASS : Mat.BLACKSTONE);
                p.onSide(side, along, b, W + 2, glass ? Mat.LAVA : Mat.BLACKSTONE);
                p.onSide(side, along, b, W + 3, Mat.BLACKSTONE);
            }
        }
        for (int along = -2; along <= 2; along++) {
            p.onSide(side, along, 0, W, Cell.of(Mat.TUFF_STAIRS, side));
        }
        p.onSide(side, -1, 1, W, Mat.AIR);
        p.onSide(side, 0, 0, W, Mat.TUFF_POLISHED);
        p.onSide(side, 0, 1, W, Cell.of(Mat.CANDLES, side, 4));
    }

    /** Cold and dark until its crucible burns: then every lamp in it wakes. */
    static void crucible(Painter p) {
        Style s = Style.WORKS;
        int h = 9;
        Shell.room(p, s, W, -W, W, h);
        Shell.ways(p, s, W + 1);
        p.worn(-W, -1, -W, W, -1, W, Mat.DEEP_BRICK, Mat.DEEP_CRACKED, 0.2);
        // Dry channels that carry the light away from the middle.
        for (int i = 3; i <= W; i++) {
            Mat channel = i % 2 == 1 ? Mat.LAMP_COLD : Mat.PLATE;
            for (Side side : Side.values()) {
                p.set(side.dx * i, -1, side.dz * i, channel);
            }
        }
        for (int a = -2; a <= 2; a++) {
            for (int c = -2; c <= 2; c++) {
                int far = Math.max(Math.abs(a), Math.abs(c));
                if (far == 2) {
                    if (Math.abs(a) == Math.abs(c)) {
                        p.set(a, 0, c, Mat.PLATE);
                        p.set(a, 1, c, Mat.BRICK_WALL);
                    } else {
                        Side up = Math.abs(a) == 2 ? a < 0 ? Side.EAST : Side.WEST : c < 0 ? Side.SOUTH : Side.NORTH;
                        p.set(a, 0, c, Cell.of(Mat.BRICK_STAIRS, up));
                    }
                } else {
                    p.set(a, 0, c, far == 0 ? Mat.CHISELED : Mat.PLATE);
                }
            }
        }
        p.set(0, 1, 0, Mat.CRUCIBLE);
        // The hood that took its smoke.
        for (int a = -2; a <= 2; a++) {
            for (int c = -2; c <= 2; c++) {
                int far = Math.max(Math.abs(a), Math.abs(c));
                if (far == 2) {
                    Side out = Math.abs(a) == 2 ? a < 0 ? Side.WEST : Side.EAST : c < 0 ? Side.NORTH : Side.SOUTH;
                    p.set(a, h - 2, c, Cell.of(Mat.BRICK_STAIRS, out.opposite()));
                    p.set(a, h - 1, c, Mat.AIR);
                } else {
                    p.set(a, h - 1, c, far == 0 ? Mat.LAMP_COLD : Mat.PLATE);
                }
                if (far == 2 && Math.abs(a) == Math.abs(c)) {
                    if (a == c) {
                        // The two lights somebody left over it: they say what this room is for.
                        Shell.lantern(p, a, c, 4, h);
                        p.set(a, h - 2, c, Mat.PLATE);
                    } else {
                        Shell.chain(p, a, c, h - 1, h);
                    }
                }
            }
        }
        for (int a = -5; a <= 5; a += 10) {
            for (int c = -5; c <= 5; c += 10) {
                p.fill(a, 0, c, a, h - 1, c, Mat.BRICK);
                p.set(a, 0, c, Mat.PLATE);
                // Low and lit: what is black shows against them.
                p.set(a, 1, c, Mat.LAMP);
                p.set(a, 2, c, Mat.LAMP);
                p.set(a, 5, c, Mat.LAMP_COLD);
                p.set(a, h - 1, c, Mat.PLATE);
                for (Side side : Side.values()) {
                    p.set(a + side.dx, 0, c + side.dz, Cell.of(Mat.BRICK_STAIRS, side.opposite()));
                    p.set(a + side.dx, h - 1, c + side.dz, Cell.top(Mat.BRICK_STAIRS, side.opposite()));
                }
            }
        }
        for (Side side : new Side[] {Side.EAST, Side.SOUTH, Side.WEST}) {
            // Mouths gone cold.
            for (int along = -2; along <= 2; along++) {
                for (int b = 0; b <= 4; b++) {
                    boolean mouth = Math.abs(along) < 2 && b >= 1 && b <= 3;
                    p.onSide(side, along, b, W + 1, mouth ? Mat.GRATE : Mat.PLATE);
                    p.onSide(side, along, b, W + 2, mouth ? Mat.LAMP_COLD : s.wall);
                }
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            for (int b = 1; b <= 2; b++) {
                p.set(-4, b, side * (W + 1), Mat.LAMP);
                p.set(4, b, side * (W + 1), Mat.LAMP);
                p.set(side * (W + 1), b, -3, Mat.LAMP);
                p.set(side * (W + 1), b, 6, Mat.LAMP);
            }
        }
        // Just enough to find the way in.
        for (int side = -1; side <= 1; side += 2) {
            Shell.lantern(p, side * 3, -W + 1, 4, h);
            Shell.lantern(p, side * 6, W - 1, 4, h);
        }
        int kind = p.pick(1, 3);
        if (kind > 0) {
            for (int side = -1; side <= 1; side += 2) {
                p.fill(side * W, 0, 3, side * W, 0, 4, kind == 1 ? Mat.COAL : Mat.BARREL);
                p.set(side * W, 1, 4, kind == 1 ? Mat.COAL : Mat.BARREL);
            }
        }
        p.set(0, 0, -5, Cell.of(Mat.TRAP, Side.NORTH,
                (p.room().lower() ? Garrison.CRUCIBLE_DEEP : Garrison.CRUCIBLE).ordinal()));
        p.set(3, 0, W, Cell.of(Mat.CHEST, Side.NORTH, Stash.STORES.ordinal()));
    }
}
