package dev.doomforge.ruin.foundry.core;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/** A drawing kept in memory, to walk through it. */
final class Model {
    record Pos(int x, int y, int z) {
        Pos to(Side side, int blocks) {
            return new Pos(x + side.dx * blocks, y, z + side.dz * blocks);
        }

        Pos up(int blocks) {
            return new Pos(x, y + blocks, z);
        }
    }

    final Map<Pos, Cell> cells = new HashMap<>();

    static Model of(Room... rooms) {
        Model model = new Model();
        for (Room room : rooms) {
            Rooms.draw(room, (x, y, z, cell) -> model.cells.put(new Pos(x, y, z), cell));
        }
        return model;
    }

    /** A room by itself at the entrance of everything, entered from the north. */
    static Room room(RoomKind kind, long seed, boolean lower, Side... exits) {
        return new Room(kind, lower, 0, 0, Side.NORTH, Set.of(exits), kind == RoomKind.STAIRS ? Room.DROP : 0, seed);
    }

    Mat at(Pos pos) {
        Cell cell = cells.get(pos);
        return cell == null ? null : cell.mat();
    }

    boolean open(Pos pos) {
        Mat mat = at(pos);
        return mat != null && mat.open();
    }

    /** Somebody stands there: floor under the feet and two blocks of air. */
    boolean stands(Pos feet) {
        Mat under = at(feet.up(-1));
        return under != null && under.floor() && open(feet) && open(feet.up(1));
    }

    /** Half blocks and stairs hold the feet inside their own block. */
    boolean standsIn(Pos feet) {
        Cell cell = cells.get(feet);
        return cell != null && cell.data() == 0 && (cell.mat().shape == Mat.Shape.STAIRS || cell.mat().shape == Mat.Shape.SLAB)
                && open(feet.up(1)) && open(feet.up(2));
    }
}
