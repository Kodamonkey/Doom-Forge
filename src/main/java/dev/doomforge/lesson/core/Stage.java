package dev.doomforge.lesson.core;

import dev.doomforge.place.core.AnvilRoom;
import dev.doomforge.place.core.Part;
import dev.doomforge.progress.core.Ability;
import java.util.LinkedHashMap;
import java.util.Map;

/** What is built in the room for a step or for a node of the tree, on top of its drawing. The room takes it away by itself. */
public final class Stage {
    /** A block, from the one in the middle of the floor. */
    public record Cell(int east, int up, int south) {}

    /** The side of the hole that is nearer to the Mould. */
    private static final int HOLE = 3;
    private static final int HOLE_DEEP = 2;
    private static final int TOWER = 7;

    private Stage() {
    }

    /** Across the whole room, so many blocks wide, with embers at the bottom. */
    public static Map<Cell, Part> hole(int blocks) {
        Map<Cell, Part> cells = new LinkedHashMap<>();
        for (int south = HOLE; south < HOLE + blocks; south++) {
            for (int east = -AnvilRoom.RADIUS; east <= AnvilRoom.RADIUS; east++) {
                if (Math.hypot(east, south) > AnvilRoom.RADIUS) continue;
                for (int down = 0; down < HOLE_DEEP; down++) cells.put(new Cell(east, -down, south), Part.AIR);
                cells.put(new Cell(east, -HOLE_DEEP, south), Part.EMBERS);
            }
        }
        return cells;
    }

    /** @param away blocks to the south of the middle of the room */
    public static boolean overHole(int blocks, double away) {
        return away > HOLE - 0.5 && away < HOLE - 0.5 + blocks;
    }

    /** Where to try it, for whatever moves the body. The rest needs only the floor and the Mould. */
    public static Map<Cell, Part> of(Ability ability) {
        return switch (ability) {
            case DOUBLE_JUMP -> block(new LinkedHashMap<>(), 5, 8, 2, -1, 2);
            case AIR_DASH -> hole(4);
            case WALL_JUMP -> block(block(new LinkedHashMap<>(), 5, 5, TOWER, -3, 3), 9, 9, TOWER, -3, 3);
            case ASH_GLIDE, PLUNGE -> tower();
            default -> Map.of();
        };
    }

    /** From the floor up. */
    private static Map<Cell, Part> block(Map<Cell, Part> cells, int west, int east, int high, int north, int south) {
        for (int x = west; x <= east; x++) {
            for (int z = north; z <= south; z++) {
                for (int up = 1; up <= high; up++) cells.put(new Cell(x, up, z), up == high ? Part.TRIM : Part.BRICK);
            }
        }
        return cells;
    }

    /** Stairs, and at the end of them a floor that comes near the Mould from above. */
    private static Map<Cell, Part> tower() {
        Map<Cell, Part> cells = new LinkedHashMap<>();
        for (int step = 1; step <= TOWER; step++) block(cells, -7, -6, step, TOWER - step, TOWER - step);
        for (int east = -7; east <= -3; east++) {
            for (int south = -3; south <= -1; south++) cells.put(new Cell(east, TOWER, south), Part.TRIM);
        }
        return cells;
    }
}
