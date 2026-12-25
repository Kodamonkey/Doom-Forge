package dev.doomforge.ruin.core;

import java.util.List;

/**
 * What is left of a smithy: broken walls, the cold hearth under a chimney that is seen from afar, a chest and a
 * stele. Three shapes: a hall, a round forge under iron ribs, and a yard against a wall of arches.
 */
final class FallenForge {
    private static final String LOOT = "doomforge:chests/fallen_forge";
    private static final List<String> WORDS = List.of("forge_1", "forge_2", "forge_3");

    private final Draft d;
    private final Canvas c;

    private FallenForge(long seed) {
        d = new Draft(RuinKind.FALLEN_FORGE, seed);
        c = d.canvas;
    }

    static RuinPlan draw(long seed) {
        FallenForge forge = new FallenForge(seed);
        switch (d(forge).random.nextInt(3)) {
            case 0 -> forge.hall();
            case 1 -> forge.rotunda();
            default -> forge.yard();
        }
        return forge.d.done(null);
    }

    private static Draft d(FallenForge forge) {
        return forge.d;
    }

    // The hall.

    private void hall() {
        int w = d.between(5, 6);
        int l = d.between(6, 7);
        int h = d.between(5, 6);
        floor(-w, -l, w, l);
        for (int x = -w; x <= w; x++) {
            for (int z = -l; z <= l; z++) {
                if (Math.abs(x) == w || Math.abs(z) == l) {
                    int along = Math.abs(x) == w ? z + l : x + w;
                    wall(x, z, h, along % 3 == 0, Math.abs(x) == w && along % 3 == 1 + (z > 0 ? 1 : 0));
                }
            }
        }
        gable(w, l, h);
        for (int side = -1; side <= 1; side += 2) {
            for (int z = -l; z <= l; z += 3) {
                d.column(side * (w + 1), z, 0, h - 2, Mat.POLISHED);
                c.put(side * (w + 1), h - 1, z, Mat.STAIR, side > 0 ? 3 : 1, false);
                c.put(side * (w + 1), -1, z, Mat.POLISHED);
            }
        }
        // Rafters of black iron, some of them broken half way with their chains still hanging.
        for (int z = -l + 3; z < l; z += 3) {
            int reach = d.chance(0.45) ? w : d.between(1, w - 2);
            int from = d.chance(0.5) ? -1 : 1;
            for (int i = 0; i <= w + reach; i++) {
                c.put(from * (w - i), h, z, Mat.IRON);
            }
            int hang = d.between(0, w - 1);
            if (hang <= w + reach) {
                d.column(from * (w - hang), z, h - d.between(1, 2), h - 1, Mat.CHAIN);
            }
        }
        d.breakDown(1, h, (x, z) -> 0.72 - 0.42 * (z + l) / (2.0 * l) + (Math.abs(x) >= w && z % 3 == 0 ? 0.12 : 0));
        chimney(0, -l + 1, h + d.between(5, 7));
        d.open(-1, 0, l, 1, 2, l);
        d.leaveFree(0, 0, l, 2);
        tools(w - 1, -l + 1);
        d.wear(0, 0.12);
        d.rubble(0, 0.42);
        stele(d.chance(0.5) ? 3 : -3, l + 2);
        d.outskirts(l, 13, 0.16);
    }

    private void wall(int x, int z, int h, boolean pier, boolean window) {
        d.column(x, z, 0, h, pier ? Mat.POLISHED : Mat.BRICK);
        c.put(x, 0, z, Mat.POLISHED);
        if (window && !pier) {
            d.column(x, z, 2, 3, Mat.BARS);
        }
        c.put(x, h, z, Mat.TILE);
    }

    /** The back wall ends in a point, or did. */
    private void gable(int w, int l, int h) {
        for (int i = 1; i <= 4; i++) {
            for (int x = -w + i; x <= w - i; x++) {
                c.put(x, h + i, -l, Mat.BRICK);
            }
            c.put(-w + i - 1, h + i, -l, Mat.TILE_STAIR, 1, false);
            c.put(w - i + 1, h + i, -l, Mat.TILE_STAIR, 3, false);
        }
        // A corner of the roof that never came down.
        int side = d.chance(0.5) ? 1 : -1;
        for (int z = -l + 1; z <= -l + 4; z++) {
            for (int i = 0; i < 3; i++) {
                c.put(side * (w - i), h + i + 1, z, Mat.TILE_STAIR, side > 0 ? 3 : 1, false);
                c.put(side * (w - i - 1), h + i + 1, z, Mat.TILE_SLAB, 0, true);
            }
        }
    }

    /** The hearth in its alcove, open to the south, and the flue over it. */
    private void chimney(int x, int z, int top) {
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                boolean flue = i == 0 && j == 0;
                boolean corner = i != 0 && j != 0;
                int ragged = top - (corner ? 0 : d.between(0, 2)) - (j > 0 ? 1 : 0);
                for (int y = 0; y <= ragged; y++) {
                    boolean mouth = i == 0 && j == 1 && y <= 2;
                    c.put(x + i, y, z + j, flue || mouth ? Mat.AIR : corner ? Mat.POLISHED : Mat.BRICK);
                    c.keep(x + i, y, z + j);
                }
                c.put(x + i, -1, z + j, Mat.POLISHED);
                if (!flue) {
                    c.put(x + i, 4, z + j, Mat.IRON);
                    c.put(x + i, Math.min(top - 3, 9), z + j, corner ? Mat.IRON : Mat.BRICK);
                }
            }
        }
        // Something still glows in there: behind the hearth, and high up, where it is seen by night from afar.
        c.put(x, 1, z - 1, Mat.FIRE);
        for (int side = 0; side < 4; side++) {
            for (int y = top - 5; y <= top - 4; y++) {
                c.put(x + Cell.stepX(side), y, z + Cell.stepZ(side), Mat.FIRE);
            }
        }
        c.put(x, 3, z + 1, Mat.RUNE);
        c.put(x - 1, 3, z + 1, Mat.IRON);
        c.put(x + 1, 3, z + 1, Mat.IRON);
        c.put(x - 2, 0, z + 1, Mat.STAIR, 1, false);
        c.put(x + 2, 0, z + 1, Mat.STAIR, 3, false);
        d.mark(Mark.of(Mark.Kind.FORGE, x, 0, z, 2));
        d.open(x, 0, z + 1, x, 2, z + 1);
        d.leaveFree(x, 0, z + 3, 1);
    }

    // The round one.

    private void rotunda() {
        double edge = 8.6;
        for (int x = -9; x <= 9; x++) {
            for (int z = -9; z <= 9; z++) {
                double r = Math.hypot(x, z);
                if (r <= edge) {
                    d.pave(x, z, Math.abs(r - 5) < 0.55 ? Mat.POLISHED : Mat.TILE);
                }
                if (r <= 3.6) {
                    c.put(x, 0, z, r <= 2.4 ? Mat.POLISHED : Mat.STAIR, Cell.sideOf(-x, -z), false);
                    c.keep(x, 0, z);
                }
            }
        }
        int[][] feet = {{7, 0}, {5, 5}, {0, 7}, {-5, 5}, {-7, 0}, {-5, -5}, {0, -7}, {5, -5}};
        int whole = d.one(List.of(0, 1, 3)); // This one and the one across it still meet at the top.
        for (int i = 0; i < 8; i++) {
            int x = feet[i][0];
            int z = feet[i][1];
            if (i == 2) {
                continue; // The way in.
            }
            int height = i == whole || i == (whole + 4) % 8 || d.chance(0.5) ? 7 : d.between(2, 5);
            d.column(x, z, 0, height, Mat.PILLAR);
            c.put(x, 0, z, Mat.POLISHED);
            for (int s = 0; s < 4; s++) {
                c.put(x + Cell.stepX(s), 0, z + Cell.stepZ(s), Mat.STAIR, s + 2, false);
            }
            if (height == 7) {
                c.put(x, 7, z, Mat.CHISELED);
                rib(x, z, i == whole || i == (whole + 4) % 8);
            }
        }
        // Low walls between some of the columns.
        int gone = d.random.nextInt(8);
        for (int x = -8; x <= 8; x++) {
            for (int z = -8; z <= 8; z++) {
                double r = Math.hypot(x, z);
                int part = (int) Math.floor((Math.atan2(z, x) + Math.PI * 2) / (Math.PI / 4)) % 8;
                if (r > 6.6 && r <= 7.7 && part != 1 && part != 2 && part != gone && part != (gone + 3) % 8
                        && !c.solid(x, 0, z)) {
                    d.column(x, z, 0, 3, Mat.BRICK);
                    c.put(x, 0, z, Mat.POLISHED);
                }
            }
        }
        d.breakDown(1, 3, (x, z) -> Math.hypot(x, z) <= 6.4 || c.mat(x, 1, z) != Mat.BRICK ? Draft.WHOLE : 0.62);
        d.mark(Mark.of(Mark.Kind.FORGE, 0, 1, 0, 2));
        for (int side = -1; side <= 1; side += 2) {
            c.put(side * 2, 1, -1, Mat.BRAZIER);
            c.keep(side * 2, 1, -1);
        }
        d.leaveFree(0, 0, 5, 2);
        d.leaveFree(0, 0, 7, 2);
        d.mark(Mark.of(Mark.Kind.CHEST, 0, 0, -5, 2, LOOT));
        d.leaveFree(0, 0, -4, 1);
        c.put(4, 0, -3, Mat.ANVIL, d.random.nextInt(4), false);
        c.put(-4, 0, -3, Mat.CAULDRON);
        coal(-5, 2);
        d.wear(0, 0.05);
        d.rubble(0, 0.36);
        stele(d.chance(0.5) ? 4 : -4, 9);
        d.outskirts(8, 13, 0.16);
    }

    /** One rib of the iron dome, from its column towards the middle, as far as it still reaches. */
    private void rib(int x, int z, boolean whole) {
        double length = Math.hypot(x, z);
        double end = whole ? 0 : 1.5 + d.random.nextDouble() * 4;
        for (double r = length; r >= end; r -= 0.35) {
            int bx = (int) Math.round(x / length * r);
            int bz = (int) Math.round(z / length * r);
            int by = 7 + (int) Math.round(5.5 * Math.sqrt(Math.max(0, 1 - r * r / 58)));
            c.put(bx, by, bz, Mat.IRON);
            c.fill(bx, by - 1, bz, Mat.IRON);
        }
        if (end > 2 && d.chance(0.6)) {
            int bx = (int) Math.round(x / length * end);
            int bz = (int) Math.round(z / length * end);
            for (int y = c.high(); y > 4; y--) {
                if (c.solid(bx, y, bz) && !c.solid(bx, y - 1, bz)) {
                    d.column(bx, bz, y - d.between(1, 3), y - 1, Mat.CHAIN);
                    break;
                }
            }
        }
    }

    // The yard.

    private void yard() {
        int w = d.between(8, 9);
        int h = d.between(6, 7);
        int back = -6;
        floor(-w, back - 1, w, 6);
        for (int x = -w; x <= w; x++) {
            boolean pier = Math.floorMod(x, 5) == 2 || Math.floorMod(x, 5) == 3;
            for (int y = 0; y <= h; y++) {
                c.put(x, y, back - 1, y == 0 || y == h ? Mat.POLISHED : Mat.BRICK);
                // Blind arches between the piers.
                boolean arch = pier || y >= 5;
                c.put(x, y, back, arch ? y == 5 ? Mat.IRON : pier ? Mat.POLISHED : Mat.BRICK : Mat.AIR);
            }
            if (!pier && Math.floorMod(x, 5) != 0) {
                c.put(x, 4, back, Mat.STAIR, Math.floorMod(x, 5) == 1 ? 1 : 3, true);
            }
        }
        int side = d.chance(0.5) ? 1 : -1;
        store(side * w, side * (w - 5), back + 1, 1);
        for (int i = 0; i < 3; i++) {
            int z = -3 + 3 * i;
            int height = d.chance(0.55) ? 5 : d.between(1, 3);
            d.column(-side * w, z, 0, height, Mat.PILLAR);
            c.put(-side * w, 0, z, Mat.POLISHED);
            if (height == 5) {
                c.put(-side * w, 5, z, Mat.CHISELED);
                d.column(-side * w, z, 0, 5, Mat.PILLAR);
                c.put(-side * w, 6, z, Mat.TILE);
            }
        }
        d.breakDown(1, h, (x, z) -> z >= back + 1 ? Math.abs(x) >= w && Integer.signum(x) != side ? Draft.WHOLE : 0.62
                : 0.95 - 0.55 * Math.abs(x) / (double) w);
        chimney(0, back, h + d.between(4, 6));
        // One of the columns lies where it fell.
        int lying = d.between(2, 4);
        for (int i = 0; i < 4; i++) {
            c.put(-side * (w - 2 - i), 0, lying, Mat.PILLAR, 1, false);
        }
        if (d.chance(0.6)) {
            d.mark(Mark.of(d.chance(0.6) ? Mark.Kind.BROKEN_KNIGHT : Mark.Kind.KNIGHT, -side * 5, 0, back + 1, 2));
        }
        tools(-side * 3, back + 1);
        d.leaveFree(0, 0, 5, 2);
        d.wear(0, 0.1);
        d.rubble(0, 0.38);
        stele(side * 3, 8);
        d.outskirts(8, 13, 0.16);
    }

    /** The store at one end of the yard, with what is left of its roof and the chest under it. */
    private void store(int outer, int inner, int z1, int z2) {
        int in = outer > inner ? -1 : 1;
        for (int z = z1; z <= z2; z++) {
            wall(outer, z, 3, (z - z1) % 3 == 0, (z - z1) % 3 == 1);
            wall(inner, z, 3, z == z1 || z == z2, false);
        }
        for (int x = Math.min(outer, inner); x <= Math.max(outer, inner); x++) {
            wall(x, z2, 3, false, false);
            for (int z = z1; z <= z2; z++) {
                if (x != outer && x != inner && z != z2) {
                    c.put(x, 3, z, Mat.TILE_SLAB, 0, true);
                }
            }
        }
        for (int y = 0; y < 3; y++) {
            for (int z = z1; z < z1 + 2; z++) {
                c.keep(outer, y, z);
            }
        }
        d.open(inner, 0, z2 - 3, inner, 2, z2 - 2);
        d.mark(Mark.of(Mark.Kind.CHEST, outer + in, 0, z1 + 1, in > 0 ? 1 : 3, LOOT));
        d.leaveFree(outer + 2 * in, 0, z1 + 2, 1);
        c.put(outer + in, 0, z2 - 1, Mat.BARREL);
    }

    // What they share.

    private void floor(int x1, int z1, int x2, int z2) {
        for (int x = x1; x <= x2; x++) {
            for (int z = z1; z <= z2; z++) {
                boolean edge = x == x1 || x == x2 || z == z1 || z == z2;
                double gone = d.grain.at(x / 3.0, 60, z / 3.0) + (z > z2 - 3 ? 0.12 : 0);
                d.pave(x, z, edge || Math.floorMod(x, 4) == 0 && Math.floorMod(z, 4) == 0 ? Mat.POLISHED
                        : gone > 0.8 ? Mat.EARTH : gone > 0.72 ? Mat.GRAVEL : Mat.TILE);
            }
        }
    }

    /** Anvil, trough and coal around the hearth; the chest too when it has no room of its own. */
    private void tools(int corner, int z) {
        c.put(corner > 0 ? 2 : -2, 0, z + 2, Mat.ANVIL, d.between(0, 3), false);
        c.put(corner > 0 ? -3 : 3, 0, z + 1, Mat.CAULDRON);
        coal(corner, z);
        if (Math.abs(corner) > 3) {
            d.mark(Mark.of(Mark.Kind.CHEST, -corner, 0, z, 2, LOOT));
            d.leaveFree(-corner, 0, z + 1, 1);
            c.put(-corner, 0, z + 3, Mat.BARREL);
            if (d.chance(0.5)) {
                c.put(-corner, 1, z + 3, Mat.GRINDSTONE, corner > 0 ? 1 : 3, false);
            }
        }
    }

    private void coal(int x, int z) {
        c.fill(x, 0, z, Mat.COAL);
        for (int i = 0; i < 4; i++) {
            int bx = x + Cell.stepX(i);
            int bz = z + Cell.stepZ(i);
            if (c.get(bx, 0, bz) != Cell.NOTHING && !c.solid(bx, 0, bz) && d.chance(0.55)) {
                c.put(bx, 0, bz, d.chance(0.5) ? Mat.COAL : Mat.GRAVEL);
            }
        }
        if (d.chance(0.6)) {
            c.fill(x, 1, z, Mat.COAL);
        }
    }

    private void stele(int x, int z) {
        d.pave(x, z, Mat.POLISHED);
        d.pave(x, z + 1, Mat.TILE_CRACKED);
        d.pave(x + 1, z, Mat.TILE_CRACKED);
        d.pave(x - 1, z, Mat.TILE_CRACKED);
        d.mark(Mark.of(Mark.Kind.STELE, x, 0, z, 2, d.one(WORDS)));
        c.put(x, 1, z, Mat.AIR);
        d.leaveFree(x, 0, z + 1, 1);
    }
}
