package dev.doomforge.ruin.foundry.core;

import java.util.ArrayList;
import java.util.List;

/** Where the guardian waits, and the room with the door that keeps him. */
final class GormHall {
    /** Middle of the hall, from the middle of the cell with its door. */
    static final int CENTRE = 7;
    /** Blocks from the middle to the wall. */
    static final int RADIUS = 15;
    static final int HEIGHT = 10;
    /** Where the door stands. */
    static final int DOOR = -Room.HALF;
    private static final int PILLARS = 9;
    private static final int RING = 12;

    private GormHall() {
    }

    static void vestibule(Painter p) {
        Style s = Style.WORKS;
        int w = 7;
        int h = 10;
        Shell.room(p, s, w, -w, Room.HALF - 1, h);
        Shell.way(p, s, Side.NORTH, w + 1, Room.HALF);
        p.worn(-w, -1, -w, w, -1, Room.HALF, Mat.DEEP_POLISHED, Mat.DEEP_BRICK, 0.15);
        // The way to the door, between two lines of light.
        for (int c = -w; c < Room.HALF; c++) {
            for (int side = -1; side <= 1; side += 2) {
                p.set(side * 3, -2, c, Mat.LAVA);
                p.set(side * 3, -1, c, (c & 1) == 0 ? Mat.LAMP : Mat.GRATE);
            }
        }
        // The wall of the door, and the hole for it.
        for (int a = -w - 1; a <= w + 1; a++) {
            for (int b = 0; b <= h; b++) {
                boolean hole = Math.abs(a) <= DoorShape.WIDTH / 2 && b < DoorShape.HEIGHT;
                boolean frame = !hole && Math.abs(a) <= 3 && b <= DoorShape.HEIGHT;
                p.set(a, b, Room.HALF, hole ? Mat.AIR : frame ? Mat.CHISELED : b % 5 == 0 ? Mat.PLATE : Mat.BRICK);
            }
        }
        for (int a = -2; a <= 2; a++) {
            p.set(a, DoorShape.HEIGHT + 1, Room.HALF - 1, Cell.top(Mat.BRICK_STAIRS, Side.SOUTH));
        }
        for (int side = -1; side <= 1; side += 2) {
            p.set(side * 4, 3, Room.HALF, Mat.LAMP);
            p.set(side * 4, 6, Room.HALF, Mat.LAMP);
            smith(p, side * 5, 5, side);
            smith(p, side * 5, -2, side);
            // At the feet of the statues and over them: they are what this room is about.
            for (int c : new int[] {-2, 5}) {
                p.set(side * 7, 1, c - 3, Mat.LAMP);
                Shell.lantern(p, side * 4, c - 2, 6, h);
            }
            p.set(side * 4, h, 1, Mat.LAMP);
        }
        for (int side = -1; side <= 1; side += 2) {
            Shell.lantern(p, side * 2, Room.HALF - 2, 7, h);
        }
        p.set(4, 0, Room.HALF - 1, Cell.of(Mat.STELE, Side.NORTH, 3));
    }

    /** One of the smiths of this house, in stone, leaning on his hammer and looking at whoever comes. */
    private static void smith(Painter p, int a, int c, int side) {
        Side looks = side < 0 ? Side.EAST : Side.WEST;
        p.fill(a - 1, 0, c - 1, a + 1, 0, c + 1, Mat.BLACKSTONE);
        for (int d = -1; d <= 1; d += 2) {
            p.set(a, 1, c + d, Mat.BASALT);
            p.set(a, 2, c + d, Mat.BASALT);
            p.set(a, 4, c + d, Mat.BASALT);
            p.set(a, 5, c + d, Cell.of(Mat.TILE_STAIRS, d < 0 ? Side.SOUTH : Side.NORTH));
        }
        // An apron of iron, a beard and two coals for eyes.
        p.fill(a, 3, c - 1, a, 3, c + 1, Mat.TILE);
        p.set(a, 2, c, Mat.PLATE);
        p.set(a, 4, c, Mat.PLATE);
        p.set(a, 5, c, Mat.TILE);
        p.set(a, 6, c, Mat.CHISELED);
        p.set(a, 7, c, Cell.of(Mat.TILE_SLAB, Side.NORTH));
        int front = a + looks.dx;
        p.set(front, 1, c, Mat.PLATE);
        p.set(front, 2, c, Mat.BRICK_WALL);
        p.set(front, 3, c, Mat.BRICK_WALL);
        p.set(front, 4, c, Cell.of(Mat.TILE_SLAB, Side.NORTH));
        p.set(a - looks.dx, 4, c, Mat.BASALT);
        p.set(a - looks.dx, 5, c, Cell.of(Mat.TILE_SLAB, Side.NORTH));
    }

    /** Inside the hall at that place: a square with its corners cut. */
    static boolean inside(int a, int c) {
        int x = Math.abs(a);
        int z = Math.abs(c - CENTRE);
        return x <= RADIUS && z <= RADIUS && x + z <= RADIUS * 3 / 2 + 1;
    }

    /** From the middle, blocks to the nearest wall in that direction, as a square with cut corners counts them. */
    private static double depth(int a, int c) {
        int x = Math.abs(a);
        int z = Math.abs(c - CENTRE);
        return Math.max(Math.max(x, z), (x + z) * RADIUS / (RADIUS * 1.5 + 1));
    }

    static void hall(Painter p) {
        int out = RADIUS + 2;
        for (int a = -out; a <= out; a++) {
            for (int c = CENTRE - out; c <= CENTRE + out; c++) {
                boolean in = inside(a, c);
                boolean inner = in || near(a, c, 1);
                if (!inner && !near(a, c, 2)) {
                    continue;
                }
                for (int b = -3; b <= HEIGHT + 1; b++) {
                    boolean shell = b == -3 || b == HEIGHT + 1 || !inner;
                    p.set(a, b, c, shell ? Mat.SEALED
                            : b < 0 ? floor(p, a, b, c, in)
                            : b == HEIGHT ? roof(p, a, c)
                            : in ? Mat.AIR : wall(p, a, b, c));
                }
            }
        }
        moulding(p);
        for (Side side : new Side[] {Side.EAST, Side.SOUTH, Side.WEST}) {
            falls(p, side);
        }
        for (int[] foot : feet()) {
            pillar(p, foot[0], foot[1]);
        }
        for (int i = 0; i < 6; i++) {
            double turn = Math.toRadians(60 * i);
            int a = (int) Math.round(Math.sin(turn) * 6);
            int c = CENTRE + (int) Math.round(Math.cos(turn) * 6);
            Shell.chain(p, a, c, 8, HEIGHT);
            p.set(a, 7, c, Mat.LAMP);
        }
        doorway(p);
        p.set(0, 0, CENTRE, Cell.of(Mat.TRAP, Side.NORTH, Garrison.GORM.ordinal()));
    }

    private static boolean near(int a, int c, int blocks) {
        for (int x = -blocks; x <= blocks; x++) {
            for (int z = -blocks; z <= blocks; z++) {
                if (inside(a + x, c + z)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static Mat floor(Painter p, int a, int b, int c, boolean in) {
        int x = a;
        int z = c - CENTRE;
        double far = Math.hypot(x, z);
        long ring = Math.round(depth(a, c));
        boolean canal = in && ring == RING + 1;
        if (b == -2) {
            return canal ? Mat.LAVA : Mat.BRICK;
        }
        if (canal) {
            // From the other side of the hall one only sees what is level with the floor.
            return Math.floorMod(a + c, 3) == 0 ? Mat.LAMP : Mat.GRATE;
        }
        if (far < 1.5) {
            return Mat.PLATE;
        }
        if (Math.abs(far - 4) < 0.5) {
            return x == 0 || z == 0 ? Mat.LAMP : Mat.PLATE;
        }
        if (Math.abs(far - PILLARS) < 0.5) {
            return Mat.BLACKSTONE;
        }
        return p.grain(a, b, c) < 0.12 ? Mat.TILE_CRACKED : far < 4 ? Mat.DEEP_POLISHED : far < PILLARS ? Mat.DEEP_BRICK : Mat.TILE;
    }

    private static Mat roof(Painter p, int a, int c) {
        boolean rib = a % 5 == 0 || (c - CENTRE) % 5 == 0;
        return rib ? Mat.PLATE : p.grain(a, 1, c) < 0.15 ? Mat.BRICK_CRACKED : Mat.BRICK;
    }

    private static Mat wall(Painter p, int a, int b, int c) {
        int along = Math.abs(a) > Math.abs(c - CENTRE) ? c - CENTRE : a;
        if (b == 0 || b == 6) {
            return Mat.PLATE;
        }
        if (along % 5 == 0) {
            return b == 3 ? Mat.LAMP : Mat.BLACKSTONE;
        }
        return p.grain(a, b, c) < 0.14 ? Mat.BRICK_CRACKED : Mat.BRICK;
    }

    /** Under the roof, where it meets the four straight walls. */
    private static void moulding(Painter p) {
        for (Side side : Side.values()) {
            for (int along = -RADIUS; along <= RADIUS; along++) {
                int a = side.dx * RADIUS + side.turn(1).dx * along;
                int c = CENTRE + side.dz * RADIUS + side.turn(1).dz * along;
                if (inside(a, c)) {
                    p.set(a, HEIGHT - 1, c, Cell.top(Mat.BRICK_STAIRS, side));
                }
            }
        }
    }

    /** Metal that never stops falling behind the far walls: the light of the whole hall. */
    private static void falls(Painter p, Side side) {
        for (int along = -5; along <= 5; along++) {
            for (int b = 0; b <= 8; b++) {
                boolean rib = Math.abs(along) == 2 || Math.abs(along) == 5;
                boolean mouth = !rib && b >= 1 && b <= (Math.abs(along) < 2 ? 7 : 5);
                wallBlock(p, side, along, b, RADIUS + 1, mouth ? Mat.GRATE : rib || b == 0 ? Mat.PLATE : Mat.BLACKSTONE);
                wallBlock(p, side, along, b, RADIUS + 2, mouth ? Mat.LAVA : Mat.SEALED);
                wallBlock(p, side, along, b, RADIUS + 3, Mat.SEALED);
            }
        }
    }

    private static void wallBlock(Painter p, Side side, int along, int b, int away, Mat mat) {
        Side right = side.turn(1);
        p.set(side.dx * away + right.dx * along, b, CENTRE + side.dz * away + right.dz * along, mat);
    }

    /** The middle of the foot of each pillar, as {@code a, c}. */
    static List<int[]> feet() {
        List<int[]> feet = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            double turn = Math.toRadians(30 + 60 * i);
            feet.add(new int[] {(int) Math.round(Math.sin(turn) * PILLARS), CENTRE + (int) Math.round(Math.cos(turn) * PILLARS)});
        }
        return feet;
    }

    /** Three by three, all the way up, with nothing else touching it: the guardian brings it down. */
    private static void pillar(Painter p, int a, int c) {
        for (int b = 0; b < HEIGHT; b++) {
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    p.set(a + x, b, c + z, pillar(x, b, z));
                }
            }
        }
    }

    /** @param x,z from its middle, from -1 to 1 */
    static Mat pillar(int x, int b, int z) {
        boolean corner = x != 0 && z != 0;
        return b == 0 || b == HEIGHT - 1 ? Mat.PLATE : b == 5 ? corner ? Mat.PLATE : Mat.LAMP : corner ? Mat.BRICK : Mat.BASALT_PILLAR;
    }

    private static void doorway(Painter p) {
        int half = DoorShape.WIDTH / 2;
        for (int c = DOOR; c < CENTRE - RADIUS; c++) {
            for (int a = -half; a <= half; a++) {
                for (int b = 0; b < DoorShape.HEIGHT; b++) {
                    p.set(a, b, c, c == DOOR
                            ? Cell.of(Mat.DOOR, Side.NORTH, a + half + DoorShape.WIDTH * b) : Cell.AIR);
                }
                p.set(a, -1, c, c == DOOR ? Mat.SEALED : Mat.DEEP_POLISHED);
            }
            for (int b = 0; b <= DoorShape.HEIGHT; b++) {
                if (c > DOOR) {
                    p.set(-half - 1, b, c, Mat.PLATE);
                    p.set(half + 1, b, c, Mat.PLATE);
                }
            }
        }
    }
}
