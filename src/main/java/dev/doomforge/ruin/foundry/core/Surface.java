package dev.doomforge.ruin.foundry.core;

/** What is seen of the foundry from outside. Height 0 is the ground at its gate. */
final class Surface {
    private static final int H = 9;
    private static final int FOOTING = 5;

    private Surface() {
    }

    /** Walls, windows, roof and gate around an inside that goes from {@code -in} to {@code in}. */
    static void building(Painter p, int in) {
        int wall = in + 1;
        Style s = Style.WORKS;
        p.fill(-in, 0, -in, in, H + 4, in, Mat.AIR);
        for (Side side : Side.values()) {
            for (int along = -wall; along <= wall; along++) {
                boolean buttress = Math.abs(along) == 3 || Math.abs(along) >= 6;
                int top = H + (p.grain(along, 9, side.ordinal()) < 0.35 ? -1 : 0);
                for (int b = -FOOTING; b < top; b++) {
                    p.onSide(side, along, b, wall, b == 0 || b == 6 ? Mat.PLATE
                            : p.grain(along, b, side.ordinal() + 20) < 0.2 ? s.wallWorn : s.wall);
                    if (buttress && b < top - 2) {
                        p.onSide(side, along, b, wall + 1, b < 1 ? Mat.BLACKSTONE : Mat.BRICK);
                    }
                }
                if (buttress) {
                    p.onSide(side, along, top - 2, wall + 1, Cell.of(Mat.BRICK_STAIRS, side.opposite()));
                }
                // Tall windows with their bars.
                boolean window = Math.abs(along) <= 1 || Math.abs(along) == 4 || Math.abs(along) == 5;
                if (side != Side.NORTH && window) {
                    // Some panes are out. The others still tell from far that there is fire below.
                    for (int b = 2; b <= (Math.abs(along) <= 1 ? 7 : 5); b++) {
                        double pane = p.grain(along, b, side.ordinal() + 60);
                        p.onSide(side, along, b, wall, pane < 0.55 ? Mat.LAMP : pane < 0.8 ? Mat.LAMP_COLD : Mat.BARS);
                    }
                }
            }
        }
        roof(p, wall);
        gate(p, wall);
        broken(p, wall);
        heaps(p, wall);
    }

    /** Four slopes that climb to the chimney, eaten away towards one corner. */
    private static void roof(Painter p, int wall) {
        int bad = p.pick(3, 4);
        for (int up = 0; wall - up > 3; up++) {
            int away = wall - up;
            for (Side side : Side.values()) {
                for (int along = -away; along <= away; along++) {
                    boolean rib = Math.abs(along) == away || along == 0;
                    double hole = side.ordinal() == bad ? 0.5 : side.ordinal() == (bad + 1) % 4 ? 0.28 : 0.06;
                    if (rib) {
                        p.onSide(side, along, H + up, away, Mat.PLATE);
                    } else if (p.grain(along, up, side.ordinal() + 40) >= hole) {
                        p.onSide(side, along, H + up, away, Cell.of(Mat.TILE_STAIRS, side.opposite()));
                    }
                }
            }
        }
    }

    /** Towards the north: an arch deep enough to be seen from far, and light at both sides. */
    private static void gate(Painter p, int wall) {
        for (int c = -wall - 3; c <= -wall; c++) {
            for (int a = -4; a <= 4; a++) {
                for (int b = -FOOTING; b <= 8; b++) {
                    int off = Math.abs(a);
                    boolean arch = off <= 2 && b >= 0 && b <= 6 - (off == 2 ? 1 : 0);
                    boolean front = c == -wall - 3;
                    if (off == 4 && b > 6 || front && off == 3 && b > 7) {
                        continue;
                    }
                    Mat mat = b == -1 && off <= 2 ? Mat.DEEP_POLISHED
                            : arch ? Mat.AIR
                            : off == 3 && b >= 0 || b == 7 && off <= 3 ? Mat.PLATE
                            : p.grain(a, b, c) < 0.2 ? Mat.BRICK_CRACKED : Mat.BRICK;
                    p.set(a, b, c, mat);
                }
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            p.set(side * 2, 5, -wall - 3, Cell.top(Mat.BRICK_STAIRS, side < 0 ? Side.WEST : Side.EAST));
            p.set(side * 3, 3, -wall - 3, Mat.LAMP);
            p.set(side * 4, 7, -wall - 3, Cell.of(Mat.BRICK_SLAB, Side.NORTH));
        }
        // The sign of the house: a hammer over an anvil, in iron on the brick.
        p.set(0, 8, -wall - 3, Mat.CHISELED);
        p.set(-1, 8, -wall - 3, Mat.PLATE);
        p.set(1, 8, -wall - 3, Mat.PLATE);
        p.set(0, 7, -wall - 3, Mat.LAMP);
    }

    /** The other chimney, in a back corner, broken halfway. */
    private static void broken(Painter p, int wall) {
        int side = p.pick(5, 2) == 0 ? -1 : 1;
        int a = side * (wall + 1);
        int c = wall + 1;
        int tall = 18 + p.pick(6, 5);
        for (int b = -FOOTING; b < tall + 3; b++) {
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    if (x == 0 && z == 0) {
                        p.set(a, b, c, b < tall - 2 ? Mat.COAL : Mat.AIR);
                    } else if (b < tall + (x * side - z) * 1.3 + p.grain(x, b, z)) {
                        p.set(a + x, b, c + z, b % 6 == 5 ? Mat.PLATE : b % 6 == 2 && b > 6 && (x == 0 || z == 0) ? Mat.LAMP
                                : p.grain(a + x, b, c + z) < 0.25 ? Mat.BRICK_CRACKED : Mat.BRICK);
                    }
                }
            }
        }
    }

    /** What fell from it, and the ash of years against the walls. */
    private static void heaps(Painter p, int wall) {
        for (int i = 0; i < 26; i++) {
            Side side = Side.EAST.turn(p.pick(100 + i, 3));
            int along = p.pick(200 + i, 19) - 9;
            int away = wall + 2 + p.pick(300 + i, 2);
            int high = 1 + p.pick(400 + i, 2);
            for (int b = -3; b < high - (away - wall - 2); b++) {
                p.onSide(side, along, b, away, p.grain(i, b, 1) < 0.4 ? Mat.BRICK_CRACKED : p.grain(i, b, 2) < 0.5 ? Mat.RUBBLE : Mat.COAL);
            }
        }
    }

    /** The great chimney over the roof, its crown gone on one side, smoking, and the crane that still hangs from it. */
    static void stack(Painter p, int from, int top) {
        for (int b = from - 1; b < top; b++) {
            for (int a = -2; a <= 2; a++) {
                for (int c = -2; c <= 2; c++) {
                    int far = Math.max(Math.abs(a), Math.abs(c));
                    boolean corner = Math.abs(a) == 2 && Math.abs(c) == 2;
                    double rim = top - 1.5 + p.grain(a, 1, c) * 2 - (a + c > 2 ? 1.5 : 0);
                    if (corner && b > from + 6) {
                        continue;
                    }
                    if (far < 2) {
                        p.set(a, b, c, b < top - 6 ? Mat.BRICK : Mat.AIR);
                    } else if (b < rim) {
                        boolean crown = b == top - 6 || b == top - 5;
                        // Slits all the way up, and a ring of fire at the top: a light to walk to by night.
                        boolean slit = (b % 6 == 3 || b % 6 == 4 || crown) && (a == 0 || c == 0 || crown && !corner);
                        p.set(a, b, c, b % 6 == 0 ? Mat.PLATE : slit ? Mat.LAMP
                                : p.grain(a, b, c) < 0.2 ? Mat.BRICK_CRACKED : Mat.BRICK);
                    }
                }
            }
        }
        // Its collar.
        for (Side side : Side.values()) {
            for (int along = -2; along <= 2; along++) {
                p.onSide(side, along, top - 4, 3, Cell.top(Mat.BRICK_STAIRS, side.opposite()));
                p.onSide(side, along, top - 3, 3, p.grain(along, 3, side.ordinal()) < 0.3 ? Mat.AIR : Mat.PLATE);
            }
        }
        p.set(0, top - 6, 0, Mat.HAY);
        p.set(0, top - 5, 0, Mat.CAMPFIRE);
        int side = p.pick(5, 2) == 0 ? 1 : -1;
        int arm = from + 3;
        for (int i = 3; i <= 9; i++) {
            p.set(side * i, arm, 0, Mat.PLATE);
        }
        for (int i = 1; i <= 3; i++) {
            p.set(side * (2 + i), arm + 4 - i, 0, Cell.of(Mat.BRICK_STAIRS, side > 0 ? Side.WEST : Side.EAST));
        }
        p.set(side * 3, arm + 2, 0, Mat.PLATE);
        p.set(side * 3, arm + 1, 0, Mat.PLATE);
        p.set(side * 4, arm + 1, 0, Mat.PLATE);
        for (int b = arm - 3; b < arm; b++) {
            p.set(side * 9, b, 0, Mat.CHAIN);
        }
        for (int a = -1; a <= 1; a++) {
            for (int c = -1; c <= 1; c++) {
                p.set(side * 9 + a, arm - 5, c, Mat.PLATE);
                p.set(side * 9 + a, arm - 4, c, a == 0 && c == 0 ? Mat.LAMP : Math.abs(a) + Math.abs(c) == 1 ? Mat.PLATE : Mat.GRATE);
            }
        }
    }
}
