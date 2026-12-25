package dev.doomforge.ruin.foundry.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.OptionalInt;
import java.util.function.IntBinaryOperator;
import org.junit.jupiter.api.Test;

class DepthTest {
    private static final int GROUND = 100;

    /** Rock over the roof of every room but the entrance, where there is least. */
    private static int cover(List<Room> rooms, int floor, IntBinaryOperator land) {
        int least = Integer.MAX_VALUE;
        for (Room room : rooms) {
            if (room.kind() == RoomKind.ENTRANCE) {
                continue;
            }
            for (Room.Cell2 cell : room.cells()) {
                int over = land.applyAsInt(cell.x() * Room.PITCH, cell.z() * Room.PITCH);
                least = Math.min(least, over - 1 - floor - Rooms.box(room).maxY());
            }
        }
        return least;
    }

    @Test void onLevelGroundItIsAsShallowAsItsRoofAllows() {
        List<Room> rooms = FoundryLayout.of(3).rooms();
        int floor = Depth.floor(rooms, GROUND, (x, z) -> GROUND).orElseThrow();
        assertEquals(Depth.COVER, cover(rooms, floor, (x, z) -> GROUND));
    }

    /** The land falls away where only the lower floor is under it. */
    @Test void theLowerRoomsHaveRockOverThemToo() {
        int tried = 0;
        for (long seed = 0; seed < 200; seed++) {
            List<Room> rooms = FoundryLayout.of(seed).rooms();
            List<Room.Cell2> upper = rooms.stream().filter(r -> !r.lower()).flatMap(r -> r.cells().stream()).toList();
            for (int drop : new int[] {30, 45, 60}) {
                IntBinaryOperator land = (x, z) -> upper.stream().anyMatch(c -> Math.abs(x - c.x() * Room.PITCH) <= Room.HALF
                        && Math.abs(z - c.z() * Room.PITCH) <= Room.HALF) ? GROUND : GROUND - drop;
                OptionalInt floor = Depth.floor(rooms, GROUND, land);
                if (floor.isPresent()) {
                    tried++;
                    assertTrue(cover(rooms, floor.getAsInt(), land) >= Depth.COVER,
                            seed + ": " + cover(rooms, floor.getAsInt(), land) + " with a drop of " + drop);
                    assertTrue(GROUND - floor.getAsInt() <= Depth.MOST_RISE);
                }
            }
        }
        assertTrue(tried >= 200, tried + " fit");
    }

    @Test void whereTheLandFallsTooFarThereIsNone() {
        List<Room> rooms = FoundryLayout.of(3).rooms();
        assertTrue(Depth.floor(rooms, GROUND, (x, z) -> x == 0 && z == 0 ? GROUND : GROUND - 80).isEmpty());
    }
}
