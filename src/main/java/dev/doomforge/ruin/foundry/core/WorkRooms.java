package dev.doomforge.ruin.foundry.core;

/** Galleries, barracks and the treasure. */
final class WorkRooms {
    private static final int W = 7;

    private WorkRooms() {
    }

    // Gallery.

    static void gallery(Painter p) {
        int kind = p.pick(1, 3);
        int h = kind == 2 ? 9 : 8;
        Style s = Style.WORKS;
        Shell.room(p, s, W, -W, W, h);
        Shell.ways(p, s, W + 1);
        for (Side side : Side.values()) {
            if (!p.opens(side)) {
                Shell.furnaceMouth(p, s, side, W + 1, 3);
            }
        }
        wallLamps(p, W + 1);
        switch (kind) {
            case 0 -> channels(p, h);
            case 1 -> ladle(p, h);
            default -> gantries(p, h);
        }
        Corners.furnish(p, W, Corners.FURNACES, Corners.MOULDS, Corners.RUBBLE, Corners.STORES, Corners.MOULDS);
        p.set(0, 0, kind == 1 ? 4 : 0, Cell.of(Mat.TRAP, Side.NORTH,
                (p.room().lower() ? Garrison.GALLERY_DEEP : Garrison.GALLERY).ordinal()));
        if (!p.room().lower()) {
            p.set(-3, 0, -6, Cell.of(Mat.STELE, Side.SOUTH, 1));
        }
    }

    /** Two on each wall, between its door and its corners. */
    private static void wallLamps(Painter p, int wall) {
        for (Side side : Side.values()) {
            p.onSide(side, -4, 4, wall, Mat.LAMP);
            p.onSide(side, 4, 4, wall, Mat.LAMP);
        }
    }

    /** Metal under grates, in a cross, and moulds hanging over it. */
    private static void channels(Painter p, int h) {
        for (int i = -W; i <= W; i++) {
            for (int side = -1; side <= 1; side += 2) {
                channel(p, side * 3, i);
                channel(p, i, side * 3);
            }
        }
        for (int a = -3; a <= 3; a += 6) {
            for (int c = -3; c <= 3; c += 6) {
                p.fill(a, 0, c, a, h - 1, c, Mat.BASALT_PILLAR);
                p.set(a, 0, c, Mat.PLATE);
                p.set(a, 4, c, Mat.PLATE);
                p.set(a, h - 1, c, Mat.PLATE);
                for (Side side : Side.values()) {
                    p.set(a + side.dx, 0, c + side.dz, Cell.of(Mat.BRICK_STAIRS, side.opposite()));
                    p.set(a + side.dx, h - 1, c + side.dz, Cell.top(Mat.BRICK_STAIRS, side.opposite()));
                }
            }
        }
        for (int i = -1; i <= 1; i += 2) {
            Shell.chain(p, 0, i * 5, 6, h);
            p.set(0, 5, i * 5, Mat.GRATE);
            Shell.chain(p, i * 5, 0, 6, h);
            p.set(i * 5, 5, 0, Mat.GRATE);
        }
    }

    private static void channel(Painter p, int a, int c) {
        p.set(a, -2, c, Mat.LAVA);
        p.set(a, -1, c, Mat.GRATE);
    }

    /** A pot of metal hanging over the bed where it was poured. */
    private static void ladle(Painter p, int h) {
        for (int a = -2; a <= 2; a++) {
            for (int c = -2; c <= 2; c++) {
                boolean rim = Math.abs(a) == 2 || Math.abs(c) == 2;
                p.set(a, -1, c, rim ? Mat.PLATE : Mat.GRATE);
                if (!rim) {
                    p.set(a, -2, c, Mat.LAVA);
                }
            }
        }
        for (int a = -1; a <= 1; a++) {
            for (int c = -1; c <= 1; c++) {
                boolean middle = a == 0 && c == 0;
                p.set(a, 4, c, middle ? Mat.LAMP : Mat.PLATE);
                if (Math.abs(a) + Math.abs(c) == 2) {
                    p.set(a, 5, c, Mat.PLATE);
                    Shell.chain(p, a, c, 6, h);
                } else {
                    p.set(a, 5, c, middle ? Mat.MAGMA : Mat.GRATE);
                }
            }
        }
        for (Side side : Side.values()) {
            p.set(side.dx * 2, 5, side.dz * 2, Cell.top(Mat.BRICK_STAIRS, side.opposite()));
        }
        // The channels it fed.
        for (int i = 3; i <= W; i++) {
            channel(p, i, 0);
            channel(p, -i, 0);
        }
    }

    /** Walks of iron up on two walls, with something left on them for whoever climbs. */
    private static void gantries(Painter p, int h) {
        for (int side = -1; side <= 1; side += 2) {
            for (int c = -W; c <= W; c++) {
                p.set(side * W, 5, c, Mat.GRATE);
                p.set(side * (W - 1), 5, c, Mat.GRATE);
                if (Math.abs(c) != 5) {
                    p.set(side * (W - 1), 6, c, Mat.BARS);
                }
                if (c % 4 == 0) {
                    p.set(side * (W - 1), 4, c, Cell.top(Mat.BRICK_STAIRS, side < 0 ? Side.WEST : Side.EAST));
                }
            }
            for (int c = -5; c <= 5; c += 10) {
                Shell.chain(p, side * (W - 2), c, 7, h);
            }
        }
        // A ladder on each wall, in the corner that has no way under it.
        for (int b = 0; b <= 5; b++) {
            p.set(-W + 1, b, W, Mat.PLATE);
            p.set(-W + 2, b, W, Cell.of(Mat.LADDER, Side.EAST));
        }
        p.set(-W + 1, 6, W, Mat.AIR);
        p.set(-W, 6, -W, Cell.of(Mat.CHEST, Side.SOUTH, Stash.STORES.ordinal()));
        p.set(W, 6, W, Mat.BARREL);
        p.set(W, 6, W - 1, Mat.BARREL);
        for (int c = -4; c <= 4; c += 4) {
            Shell.lantern(p, 0, c, 6, h);
        }
        for (int c = -W; c <= W; c++) {
            channel(p, 0, c);
        }
    }

    // Barracks.

    static void barracks(Painter p) {
        Style s = Style.LIVED;
        int h = 6;
        Shell.room(p, s, W, -W, W, h);
        Shell.ways(p, s, W + 1);
        for (int c = -5; c <= 5; c += 5) {
            p.fill(-W, h - 1, c, W, h - 1, c, Cell.lying(Mat.BEAM, Side.EAST));
        }
        int kind = p.pick(1, 3);
        switch (kind) {
            case 0 -> Corners.furnish(p, W, Corners.BUNKS, Corners.BUNKS, Corners.TABLE, Corners.BUNKS, Corners.ARMOURY);
            case 1 -> Corners.furnish(p, W, Corners.ARMOURY, Corners.BUNKS, Corners.STORES, Corners.TABLE);
            default -> Corners.furnish(p, W, Corners.TABLE, Corners.BUNKS, Corners.RUBBLE, Corners.BUNKS);
        }
        for (Side side : Side.values()) {
            if (!p.opens(side)) {
                hearth(p, side);
            }
        }
        for (int a = -5; a <= 5; a += 5) {
            for (int c = -5; c <= 5; c += 5) {
                Shell.lantern(p, a, c, 4, h - 1);
            }
        }
        // Where they ate.
        if (kind != 1) {
            for (int a = -1; a <= 1; a++) {
                p.set(a, 0, 1, Cell.top(Mat.WOOD_SLAB, Side.NORTH));
                p.set(a, 0, 2, Cell.of(Mat.WOOD_STAIRS, Side.SOUTH));
                p.set(a, 0, 0, Cell.of(Mat.WOOD_STAIRS, Side.NORTH));
            }
            p.set(0, 1, 1, Cell.of(Mat.CANDLES, Side.NORTH, 3));
        }
        p.set(0, 0, 4, Cell.of(Mat.TRAP, Side.NORTH,
                (p.room().lower() ? Garrison.BARRACKS_DEEP : Garrison.BARRACKS).ordinal()));
        p.set(3, 0, W, Cell.of(Mat.CHEST, Side.NORTH, Stash.ARMOURY.ordinal()));
        for (int b = 1; b < 4; b++) {
            p.set(3, b, W, Mat.AIR);
        }
        for (int c = W - 2; c < W; c++) {
            p.fill(3, 0, c, 3, 3, c, Mat.AIR);
        }
    }

    /** The only warm thing in the barracks. */
    private static void hearth(Painter p, Side side) {
        for (int along = -2; along <= 2; along++) {
            for (int b = 0; b <= 5; b++) {
                boolean mouth = Math.abs(along) < 2 && b < 2;
                p.onSide(side, along, b, W, b == 5 ? Mat.AIR : mouth ? Mat.AIR : Mat.BLACKSTONE);
                p.onSide(side, along, b, W + 1, Mat.BLACKSTONE);
            }
        }
        for (int along = -1; along <= 1; along++) {
            p.onSide(side, along, 0, W, Mat.MAGMA);
            p.onSide(side, along, 1, W, Mat.BARS);
            p.onSide(side, along, 2, W, Cell.top(Mat.BRICK_STAIRS, side));
        }
        p.onSide(side, 0, 5, W, Mat.BLACKSTONE);
    }

    // Treasure.

    static void treasure(Painter p) {
        Style s = Style.WORKS;
        int w = 6;
        int h = 7;
        Shell.room(p, s, w, -w, w, h);
        Shell.ways(p, s, w + 1);
        p.worn(-w, -1, -w, w, -1, w, Mat.TILE, Mat.GILDED, 0.05);
        // A strongroom: ribs of iron, and between them the glint of gold in the stone.
        for (int c = -w; c <= w; c += 3) {
            for (int side = -1; side <= 1; side += 2) {
                p.fill(side * w, 0, c, side * w, h - 1, c, Mat.PLATE);
                p.set(side * (w - 1), h - 1, c, Mat.PLATE);
                p.set(side * w, 3, c, Mat.LAMP);
                if (c < w) {
                    for (int d = 1; d <= 2; d++) {
                        for (int b = 1; b < h - 1; b++) {
                            p.set(side * (w + 1), b, c + d,
                                    p.grain(side * w, b, c + d) < 0.3 ? Mat.GILDED : Mat.BRICK);
                        }
                    }
                }
            }
        }
        if (p.pick(1, 2) == 0) {
            // Around the hoard, a moat of metal under grates.
            for (int i = -4; i <= 4; i++) {
                channel(p, i, -1);
                channel(p, i, 5);
                channel(p, -4, 2 + (int) Math.round(i * 0.75));
                channel(p, 4, 2 + (int) Math.round(i * 0.75));
            }
        } else {
            for (int a = -3; a <= 3; a += 6) {
                p.fill(a, 0, -2, a, h - 1, -2, Mat.BASALT_PILLAR);
                p.set(a, 3, -2, Mat.LAMP);
                p.set(a, 0, -2, Mat.PLATE);
                p.fill(a, 0, 5, a, h - 1, 5, Mat.BASALT_PILLAR);
                p.set(a, 0, 5, Mat.PLATE);
            }
        }
        // The dais.
        p.fill(-3, 0, 1, 3, 0, 5, Mat.BLACKSTONE);
        for (int a = -3; a <= 3; a++) {
            p.set(a, 0, 0, Cell.of(Mat.BRICK_STAIRS, Side.SOUTH));
        }
        for (int c = 1; c <= 5; c++) {
            p.set(-4, 0, c, Cell.of(Mat.BRICK_STAIRS, Side.EAST));
            p.set(4, 0, c, Cell.of(Mat.BRICK_STAIRS, Side.WEST));
        }
        p.set(0, 1, 3, Cell.of(Mat.CHEST, Side.NORTH, Stash.TREASURE.ordinal()));
        p.set(2, 1, 4, Cell.of(Mat.CHEST, Side.NORTH, Stash.ARMOURY.ordinal()));
        for (int side = -1; side <= 1; side += 2) {
            p.set(side * 3, 1, 1, Mat.BRICK_WALL);
            p.set(side * 3, 2, 1, Mat.LANTERN);
        }
        p.set(-1, 1, 5, Cell.of(Mat.CANDLES, Side.NORTH, 4));
        p.set(1, 1, 5, Cell.of(Mat.CANDLES, Side.NORTH, 3));
        p.set(-2, 1, 4, Mat.GILDED);
        p.set(-3, 1, 4, Cell.of(Mat.BRICK_SLAB, Side.NORTH));
        p.set(-2, 1, 5, Mat.GILDED);
        p.set(-2, 2, 5, Mat.GILDED);
        p.set(2, 1, 5, Mat.BARREL);
        p.set(3, 1, 5, Mat.BARREL);
        p.set(0, h, 3, Mat.LAMP);
        p.set(-3, h, 0, Mat.LAMP);
        p.set(3, h, 0, Mat.LAMP);
        p.set(0, h, -4, Mat.LAMP);
        p.set(0, 0, -3, Cell.of(Mat.TRAP, Side.NORTH, Garrison.TREASURE.ordinal()));
    }
}
