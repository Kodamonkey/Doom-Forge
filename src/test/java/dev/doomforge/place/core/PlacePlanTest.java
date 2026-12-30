package dev.doomforge.place.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The held days as they are drawn, and the rooms of the Small Anvil. */
class PlacePlanTest {
    private static final AnvilRoom ROOM = AnvilRoom.ALL.getFirst();
    private static final int TOP = AnvilRoom.FLOOR + 1;

    private static double x(double east) {
        return ROOM.middleX() + 0.5 + east;
    }

    private static double z(double south) {
        return ROOM.middleZ() + 0.5 + south;
    }

    /** These numbers are in worlds that people keep. If this fails, put them back. */
    @Test
    void placesNeverMove() {
        assertEquals(-1152, Cells.middleX(0));
        assertEquals(-1152, Cells.middleZ(0));
        assertEquals(1152, Cells.middleX(15));
        assertEquals(1152, Cells.middleZ(15));
        assertEquals(-384, Cells.middleX(5));
        assertEquals(-384, Cells.middleZ(5));
        assertEquals(384, Cells.middleX(10));
        assertEquals(5, PlaceId.SMALL_ANVIL.cell());
        assertEquals("small_anvil", PlaceId.SMALL_ANVIL.id());
        assertEquals(List.of("-576 -448", "-448 -448", "-320 -448", "-192 -448", "-576 -320", "-448 -320", "-320 -320", "-192 -320"),
                AnvilRoom.ALL.stream().map(room -> room.middleX() + " " + room.middleZ()).toList());
    }

    @Test
    void everyDrawingIsInsideItsOwnCellAndTouchesNoOther() {
        for (PlacePlan plan : Drawing.all()) {
            int cell = plan.place().cell();
            Box all = plan.bounds();
            assertTrue(all.minX() >= Cells.middleX(cell) - Cells.SIZE / 2 && all.maxX() < Cells.middleX(cell) + Cells.SIZE / 2);
            assertTrue(all.minZ() >= Cells.middleZ(cell) - Cells.SIZE / 2 && all.maxZ() < Cells.middleZ(cell) + Cells.SIZE / 2);
            assertTrue(all.minY() >= Drawing.MIN_Y && all.maxY() < Drawing.MIN_Y + Drawing.HEIGHT);
            assertEquals(1, Drawing.all().stream().filter(other -> other.bounds().meets(all)).count());
        }
    }

    @Test
    void nothingIsDrawnOutOfItsBounds() {
        Box all = ROOM.bounds();
        Set<Part> used = EnumSet.noneOf(Part.class);
        for (int x = all.minX() - 3; x <= all.maxX() + 3; x++) {
            for (int z = all.minZ() - 3; z <= all.maxZ() + 3; z++) {
                for (int y = all.minY() - 3; y <= all.maxY() + 3; y++) {
                    Part part = ROOM.at(x, y, z);
                    used.add(part);
                    if (!all.meets(new Box(x, y, z, x, y, z))) {
                        assertEquals(Part.AIR, part, x + " " + y + " " + z);
                    }
                }
            }
        }
        assertEquals(EnumSet.allOf(Part.class), used);
    }

    /** The ground comes chunk by chunk, and has to be all of the drawing and each block once. */
    @Test
    void theChunksTogetherAreTheDrawing() {
        Map<String, Part> drawn = new HashMap<>();
        for (int x = -768; x < 0; x += 16) {
            for (int z = -768; z < 0; z += 16) {
                int left = x;
                int top = z;
                Drawing.chunk(x, z, (bx, by, bz, part) -> {
                    assertTrue(bx >= left && bx < left + 16 && bz >= top && bz < top + 16);
                    assertEquals(null, drawn.put(bx + " " + by + " " + bz, part));
                });
            }
        }
        int blocks = 0;
        for (AnvilRoom room : AnvilRoom.ALL) {
            Box all = room.bounds();
            for (int x = all.minX(); x <= all.maxX(); x++) {
                for (int z = all.minZ(); z <= all.maxZ(); z++) {
                    for (int y = all.minY(); y <= all.maxY(); y++) {
                        Part part = room.at(x, y, z);
                        assertEquals(part, Drawing.at(x, y, z));
                        if (part != Part.AIR) {
                            blocks++;
                            assertEquals(part, drawn.get(x + " " + y + " " + z));
                        }
                    }
                }
            }
        }
        assertEquals(blocks, drawn.size());
        Drawing.chunk(0, 0, (x, y, z, part) -> assertEquals("nothing", x + " " + y + " " + z));
    }

    @Test
    void theFloorIsWholeFlatAndEmpty() {
        Set<Integer> across = new HashSet<>();
        for (int east = -AnvilRoom.RADIUS; east <= AnvilRoom.RADIUS; east++) {
            for (int south = -AnvilRoom.RADIUS; south <= AnvilRoom.RADIUS; south++) {
                if (Math.hypot(east, south) > AnvilRoom.RADIUS) continue;
                across.add(east);
                int x = ROOM.middleX() + east;
                int z = ROOM.middleZ() + south;
                assertNotEquals(Part.AIR, ROOM.at(x, AnvilRoom.FLOOR, z));
                assertNotEquals(Part.EMBERS, ROOM.at(x, AnvilRoom.FLOOR, z), "only the rim glows");
                for (int up = 1; up < 40; up++) {
                    assertEquals(Part.AIR, ROOM.at(x, AnvilRoom.FLOOR + up, z));
                }
            }
        }
        assertEquals(2 * AnvilRoom.RADIUS + 1, across.size());
    }

    /** All around, with no gap through which somebody could step off without having seen it. */
    @Test
    void theRimGoesAllAround() {
        for (double degree = 0; degree < 360; degree += 0.5) {
            double way = Math.toRadians(degree);
            boolean rim = false;
            for (double away = 11.5; away < 14 && !rim; away += 0.05) {
                int x = (int) Math.floor(x(Math.cos(way) * away));
                int z = (int) Math.floor(z(Math.sin(way) * away));
                Part part = ROOM.at(x, AnvilRoom.FLOOR, z);
                assertNotEquals(Part.AIR, part, "at " + degree);
                rim = part == Part.EMBERS;
            }
            assertTrue(rim, "at " + degree);
        }
    }

    @Test
    void theyArriveOnTheFloor() {
        assertTrue(ROOM.holds(x(0), TOP, z(AnvilRoom.ARRIVAL)));
        assertEquals(0, ROOM.onRim(0, x(0), TOP, z(AnvilRoom.ARRIVAL), true));
    }

    @Test
    void standingOnTheRimLeaves() {
        int on = 0;
        for (int tick = 1; tick <= AnvilRoom.ON_RIM; tick++) {
            assertFalse(AnvilRoom.leaves(on), "after " + (tick - 1));
            on = ROOM.onRim(on, x(12.6), TOP, z(0), true);
        }
        assertTrue(AnvilRoom.leaves(on));
    }

    @Test
    void crossingItDoesNot() {
        int on = 0;
        for (int tick = 0; tick < AnvilRoom.ON_RIM - 1; tick++) {
            on = ROOM.onRim(on, x(0), TOP, z(-12.6), true);
        }
        assertFalse(AnvilRoom.leaves(on));
        assertEquals(0, ROOM.onRim(on, x(0), TOP, z(-11), true), "back on the floor it starts again");
        assertEquals(0, ROOM.onRim(on, x(0), TOP + 0.5, z(-12.6), false), "so it does in the air");
    }

    /** What glows and what counts are the same blocks. */
    @Test
    void itIsTheEmbersThatCount() {
        for (int east = -14; east <= 14; east++) {
            for (int south = -14; south <= 14; south++) {
                Part part = ROOM.at(ROOM.middleX() + east, AnvilRoom.FLOOR, ROOM.middleZ() + south);
                if (part == Part.AIR) continue;
                assertEquals(part == Part.EMBERS ? 1 : 0, ROOM.onRim(0, x(east), TOP, z(south), true), east + " " + south);
                assertEquals(part != Part.EMBERS, ROOM.holds(x(east), TOP, z(south)), east + " " + south);
            }
        }
    }

    @Test
    void fallingOffLeavesAtOnce() {
        assertFalse(AnvilRoom.leaves(ROOM.onRim(0, x(16), TOP - 1, z(0), false)));
        assertTrue(AnvilRoom.leaves(ROOM.onRim(0, x(16), TOP - 2.1, z(0), false)));
        assertTrue(AnvilRoom.leaves(ROOM.onRim(0, x(0), 3, z(0), false)));
    }

    @Test
    void eachRoomHasItsOwnGround() {
        for (AnvilRoom room : AnvilRoom.ALL) {
            assertEquals(room, Drawing.around(room.middleX() + 0.5, room.middleZ() + 0.5).orElseThrow());
        }
        assertTrue(Drawing.around(0, 0).isEmpty());
        assertTrue(Drawing.around(ROOM.middleX() + AnvilRoom.APART / 2.0, ROOM.middleZ()).isEmpty());
    }
}
