package dev.doomforge.ruin.foundry.core;

import java.util.List;
import java.util.OptionalInt;
import java.util.function.IntBinaryOperator;

/** How deep a foundry goes: every room with rock over it, the lower ones too, and no more stairs than needed. */
public final class Depth {
    /** Rock left over the highest thing of a room. */
    static final int COVER = 7;
    static final int LEAST_RISE = 12;
    /** Longer than this, going down is a walk. */
    static final int MOST_RISE = 52;

    private Depth() {
    }

    /**
     * Height of the upper floor, or empty if the land is too low somewhere over the rooms.
     *
     * @param ground height at the gate
     * @param land   height of the ground so many blocks east and south of the middle of the entrance
     */
    public static OptionalInt floor(List<Room> rooms, int ground, IntBinaryOperator land) {
        int floor = ground - LEAST_RISE;
        for (Room room : rooms) {
            if (room.kind() == RoomKind.ENTRANCE) {
                continue;
            }
            int top = Rooms.box(room).maxY();
            for (Room.Cell2 cell : room.cells()) {
                for (int i = 0; i < 5; i++) {
                    // Its middle and its corners.
                    int x = cell.x() * Room.PITCH + (i == 0 ? 0 : (i & 1) * 2 - 1) * Room.HALF;
                    int z = cell.z() * Room.PITCH + (i == 0 ? 0 : (i - 1 >> 1) * 2 - 1) * Room.HALF;
                    floor = Math.min(floor, land.applyAsInt(x, z) - 1 - COVER - top);
                    if (ground - floor > MOST_RISE) {
                        return OptionalInt.empty();
                    }
                }
            }
        }
        return OptionalInt.of(floor);
    }
}
