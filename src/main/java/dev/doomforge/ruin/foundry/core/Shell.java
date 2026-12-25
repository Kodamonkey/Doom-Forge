package dev.doomforge.ruin.foundry.core;

/** What every room has: floor, walls, roof, pillars against the walls and the ways to the next ones. */
final class Shell {
    /** The ways between rooms: half their width without the middle, and their height. */
    static final int WAY = 2;
    static final int WAY_HEIGHT = 5;
    private static final double WEAR = 0.14;

    private Shell() {
    }

    /** Inside from {@code -w} to {@code w} and from {@code c0} to {@code c1}, {@code h} blocks high. */
    static void room(Painter p, Style s, int w, int c0, int c1, int h) {
        // Three deep: a channel in the floor still has a bottom.
        p.fill(-w - 1, -3, c0 - 1, w + 1, -2, c1 + 1, s.wall);
        p.worn(-w - 1, -1, c0 - 1, w + 1, -1, c1 + 1, s.floor, s.floorWorn, WEAR);
        p.worn(-w - 1, 0, c0 - 1, w + 1, h, c1 + 1, s.wall, s.wallWorn, WEAR);
        p.fill(-w - 1, 0, c0 - 1, w + 1, 0, c1 + 1, s.trim == Mat.BEAM ? Mat.DEEP_POLISHED : s.trim);
        p.fill(-w, 0, c0, w, h - 1, c1, Mat.AIR);
        // A moulding all around under the roof.
        for (int a = -w; a <= w; a++) {
            p.set(a, h - 1, c0, Cell.top(s.stairs, Side.NORTH));
            p.set(a, h - 1, c1, Cell.top(s.stairs, Side.SOUTH));
        }
        for (int c = c0 + 1; c < c1; c++) {
            p.set(-w, h - 1, c, Cell.top(s.stairs, Side.WEST));
            p.set(w, h - 1, c, Cell.top(s.stairs, Side.EAST));
        }
    }

    /** A pillar half out of the wall, with a light at the height of the head of whoever fights beside it. */
    static void pilaster(Painter p, Style s, int a, int c, Side wall, int h, Mat light) {
        Mat body = s.trim == Mat.BEAM ? Mat.DEEP_POLISHED : s.trim;
        for (int b = 0; b < h; b++) {
            p.set(a, b, c, b == 3 ? light : body);
        }
        p.set(a, h - 1, c, Cell.top(s.stairs, wall));
    }

    /** Opens each way out of a room of one cell whose walls are {@code wall} blocks from the middle. */
    static void ways(Painter p, Style s, int wall) {
        for (Side side : Side.values()) {
            if (p.opens(side)) {
                way(p, s, side, wall, Room.HALF);
            }
        }
    }

    /** From the wall to the edge of the cell. {@code to} may be in the next cell, for long rooms. */
    static void way(Painter p, Style s, Side side, int wall, int to) {
        Mat frame = s.trim == Mat.BEAM ? Mat.DEEP_POLISHED : s.trim;
        for (int away = wall; away <= to; away++) {
            for (int along = -WAY - 1; along <= WAY + 1; along++) {
                boolean edge = Math.abs(along) > WAY;
                p.onSide(side, along, -3, away, s.wall);
                p.onSide(side, along, -2, away, s.wall);
                p.onSide(side, along, -1, away, edge ? s.wall : Mat.DEEP_POLISHED);
                for (int b = 0; b <= WAY_HEIGHT; b++) {
                    boolean solid = edge || b == WAY_HEIGHT;
                    p.onSide(side, along, b, away, solid ? away == wall ? frame : s.wall : Mat.AIR);
                }
            }
            // Shoulders of the arch.
            Side left = side.turn(3);
            p.onSide(side, -WAY, WAY_HEIGHT - 1, away, Cell.top(s.stairs, left));
            p.onSide(side, WAY, WAY_HEIGHT - 1, away, Cell.top(s.stairs, left.opposite()));
        }
        // Over the threshold, so that every way out is seen from inside.
        p.onSide(side, 0, WAY_HEIGHT, to, Mat.LAMP);
    }

    /**
     * What closes a side nobody leaves by: metal running down behind a grate, three blocks wide. The wall is at
     * {@code wall}; it needs two more blocks behind.
     */
    static void furnaceMouth(Painter p, Style s, Side side, int wall, int height) {
        for (int along = -2; along <= 2; along++) {
            for (int b = 0; b <= height + 1; b++) {
                boolean mouth = Math.abs(along) < 2 && b >= 1 && b <= height;
                p.onSide(side, along, b, wall + 1, mouth ? Mat.LAVA : s.wall);
                p.onSide(side, along, b, wall + 2, s.wall);
                p.onSide(side, along, b, wall, mouth ? Mat.GRATE : Mat.PLATE);
            }
        }
        // A lip under it.
        for (int along = -2; along <= 2; along++) {
            p.onSide(side, along, 0, wall - 1, Cell.of(s.stairs, side));
        }
    }

    /** Hangs from the roof down to {@code b}. */
    static void chain(Painter p, int a, int c, int b, int h) {
        for (int y = b; y < h; y++) {
            p.set(a, y, c, Mat.CHAIN);
        }
    }

    static void lantern(Painter p, int a, int c, int b, int h) {
        chain(p, a, c, b + 1, h);
        p.set(a, b, c, Cell.top(Mat.LANTERN, Side.NORTH));
    }

    /** A thing heaped on the floor, up to {@code tall} blocks high in the middle. */
    static void rubble(Painter p, int a, int c, int radius, int tall, Mat mat, Mat other) {
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                double far = Math.sqrt(x * x + z * z) / (radius + 0.5);
                int high = (int) Math.floor((1 - far) * tall + p.grain(a + x, 77, c + z) * 1.1);
                for (int b = 0; b < high; b++) {
                    p.set(a + x, b, c + z, p.grain(a + x, b, c + z) < 0.35 ? other : mat);
                }
            }
        }
    }
}
