package dev.doomforge.ruin.foundry.core;

/**
 * What is put in the corners of a room, out of everybody's way. Each one is drawn as if in the corner of north and
 * west, from the corner itself: {@code u} along the north wall and {@code v} along the west one, up to 4.
 */
enum Corners {
    BUNKS {
        @Override
        void draw(Spot s) {
            for (int bed = 0; bed < 2; bed++) {
                int v = bed * 3;
                for (int tier = 0; tier < 2; tier++) {
                    int b = tier * 2;
                    s.set(0, b, v, Mat.PILLOW);
                    s.set(1, b, v, Cell.top(Mat.WOOD_SLAB, Side.NORTH));
                    s.set(2, b, v, Cell.top(Mat.WOOD_SLAB, Side.NORTH));
                    s.set(1, b + 1, v, Mat.BLANKET);
                    s.set(2, b + 1, v, Mat.BLANKET);
                }
                for (int b = 0; b < 4; b++) {
                    s.set(3, b, v, Mat.BRICK_WALL);
                }
            }
            s.set(0, 0, 1, Mat.BARREL);
        }
    },
    TABLE {
        @Override
        void draw(Spot s) {
            for (int u = 1; u <= 3; u++) {
                s.set(u, 0, 2, Cell.top(Mat.WOOD_SLAB, Side.NORTH));
                s.set(u, 0, 1, Cell.of(Mat.WOOD_STAIRS, Side.NORTH));
            }
            s.set(2, 1, 2, Cell.of(Mat.CANDLES, Side.NORTH, 2));
            s.set(0, 0, 0, Mat.BARREL);
            s.set(0, 1, 0, Mat.BARREL);
            s.set(1, 0, 0, Mat.BARREL);
        }
    },
    ARMOURY {
        @Override
        void draw(Spot s) {
            s.set(0, 0, 0, Mat.SMITHING);
            s.set(1, 0, 0, Mat.BLACKSTONE);
            s.set(2, 0, 0, Cell.of(Mat.ANVIL, Side.NORTH));
            s.set(0, 0, 1, Mat.BLACKSTONE);
            s.set(0, 0, 2, Mat.HAY);
            s.set(0, 1, 2, Mat.HAY);
            for (int b = 2; b < 4; b++) {
                s.set(0, b, 0, Mat.BARS);
                s.set(1, b, 0, Mat.BARS);
                s.set(0, b, 1, Mat.BARS);
            }
        }
    },
    STORES {
        @Override
        void draw(Spot s) {
            s.set(0, 0, 0, Mat.BARREL);
            s.set(1, 0, 0, Mat.BARREL);
            s.set(0, 0, 1, Mat.BARREL);
            s.set(0, 1, 0, Mat.BARREL);
            s.set(1, 1, 0, Cell.lying(Mat.BEAM, Side.EAST));
            s.set(2, 0, 0, Cell.lying(Mat.BEAM, Side.EAST));
            s.set(3, 0, 0, Cell.lying(Mat.BEAM, Side.EAST));
            s.set(0, 0, 2, Mat.COAL);
            s.set(0, 0, 3, Mat.COAL);
            s.set(1, 0, 2, Mat.COAL);
            s.set(0, 1, 2, Mat.COAL);
        }
    },
    FURNACES {
        @Override
        void draw(Spot s) {
            for (int u = 0; u < 4; u++) {
                s.set(u, 0, 0, Mat.BLACKSTONE);
                s.set(u, 1, 0, u == 1 || u == 3 ? Cell.of(Mat.FURNACE, Side.SOUTH) : Cell.of(Mat.PLATE));
                s.set(u, 2, 0, Mat.PLATE);
                s.set(u, 3, 0, Cell.of(Mat.BRICK_STAIRS, Side.NORTH));
            }
            s.set(0, 0, 1, Mat.COAL);
            s.set(0, 0, 2, Mat.COAL);
            s.set(0, 1, 1, Mat.COAL);
            s.set(1, 0, 1, Mat.COAL);
        }
    },
    MOULDS {
        @Override
        void draw(Spot s) {
            s.set(1, 0, 1, Mat.PLATE);
            s.set(2, 0, 1, Mat.MAGMA);
            s.set(1, 0, 2, Mat.MAGMA);
            s.set(2, 0, 2, Mat.PLATE);
            s.set(0, 0, 0, Mat.PLATE);
            s.set(0, 1, 0, Mat.PLATE);
            s.set(0, 2, 0, Cell.of(Mat.BRICK_SLAB, Side.NORTH));
            s.set(1, 0, 0, Mat.PLATE);
            s.set(0, 0, 1, Mat.PLATE);
            s.set(3, 0, 1, Cell.of(Mat.BRICK_SLAB, Side.NORTH));
            s.set(1, 0, 3, Cell.of(Mat.BRICK_SLAB, Side.NORTH));
        }
    },
    RUBBLE {
        @Override
        void draw(Spot s) {
            for (int u = 0; u <= 4; u++) {
                for (int v = 0; v <= 4; v++) {
                    int high = (int) Math.round((1 - Math.hypot(u, v) / 4.8) * 3.4 + s.p.grain(u, 5, v) - 0.4);
                    for (int b = 0; b < high; b++) {
                        s.set(u, b, v, s.p.grain(u, b, v) < 0.5 ? Mat.RUBBLE : Mat.BRICK_CRACKED);
                    }
                }
            }
            s.set(0, 3, 0, Mat.WEB);
        }
    };

    abstract void draw(Spot s);

    /** One corner of a room whose inside goes from {@code -w} to {@code w} both ways. */
    static final class Spot {
        private final Painter p;
        private final int w;
        private final int quarter;

        /** @param quarter 0 is north-west, then clockwise */
        Spot(Painter p, int w, int quarter) {
            this.p = p;
            this.w = w;
            this.quarter = quarter;
        }

        void set(int u, int b, int v, Mat mat) {
            set(u, b, v, Cell.of(mat));
        }

        void set(int u, int b, int v, Cell cell) {
            int a = -w + u;
            int c = -w + v;
            Cell turned = cell.turned(quarter);
            switch (quarter) {
                case 0 -> p.set(a, b, c, turned);
                case 1 -> p.set(-c, b, a, turned);
                case 2 -> p.set(-a, b, -c, turned);
                default -> p.set(c, b, -a, turned);
            }
        }
    }

    /** One of these in each corner, never the same twice in a row. */
    static void furnish(Painter p, int w, Corners... from) {
        int first = p.pick(11, from.length);
        for (int quarter = 0; quarter < 4; quarter++) {
            from[(first + quarter) % from.length].draw(new Spot(p, w, quarter));
        }
    }
}
