package dev.doomforge.lesson.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.lesson.core.Stage.Cell;
import dev.doomforge.place.core.AnvilRoom;
import dev.doomforge.place.core.Part;
import dev.doomforge.progress.core.Ability;
import java.util.Map;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/** What is built in the room: everything is inside of what the room puts back, and nobody lands in it. */
class StageTest {
    private static void fits(Map<Cell, Part> stage, String what) {
        AnvilRoom room = AnvilRoom.ALL.getFirst();
        stage.forEach((at, part) -> {
            assertTrue(room.bounds().column(room.middleX() + at.east(), room.middleZ() + at.south()), what + at);
            int y = AnvilRoom.FLOOR + at.up();
            assertTrue(y >= room.bounds().minY() && y <= room.bounds().maxY(), what + at);
            assertTrue(Math.hypot(at.east(), at.south()) <= AnvilRoom.RADIUS || at.up() <= 0, what + at);
            if (at.up() > 0) {
                assertTrue(Math.hypot(at.east(), at.south()) > 2, "the Mould is there: " + what);
                assertFalse(Math.abs(at.east()) <= 1 && at.south() >= 1 && at.south() <= 10, "between the two: " + what);
            }
        });
    }

    @Test
    void theHoleGoesFromSideToSide() {
        Map<Cell, Part> hole = Stage.hole(4);
        fits(hole, "hole");
        for (int south = 3; south <= 6; south++) {
            for (int east = -12; east <= 12; east++) {
                if (Math.hypot(east, south) <= AnvilRoom.RADIUS) assertEquals(Part.AIR, hole.get(new Cell(east, 0, south)));
            }
        }
        assertTrue(hole.keySet().stream().allMatch(at -> at.south() >= 3 && at.south() <= 6));
        assertEquals(5, Stage.hole(3).keySet().stream().mapToInt(Cell::south).max().orElseThrow());
        assertEquals(Map.of(), Stage.hole(0));
        assertTrue(Stage.overHole(4, 4.5) && !Stage.overHole(4, 2.4) && !Stage.overHole(4, 6.6) && !Stage.overHole(3, 6));
    }

    @Test
    void whatMovesTheBodyHasWhereToTryIt() {
        for (Ability ability : Ability.values()) {
            fits(Stage.of(ability), ability.name());
        }
        assertTrue(Stage.of(Ability.BOLT).isEmpty());
        // Steps of one block all the way up, and a floor to run along at the top.
        for (Ability high : new Ability[] {Ability.ASH_GLIDE, Ability.PLUNGE}) {
            Map<Cell, Part> stage = Stage.of(high);
            int top = stage.keySet().stream().mapToInt(Cell::up).max().orElseThrow();
            assertTrue(top >= 6);
            IntStream.rangeClosed(1, top).forEach(up -> assertTrue(stage.keySet().stream().anyMatch(at -> at.up() == up
                    && !stage.containsKey(new Cell(at.east(), up + 1, at.south()))), "a step at " + up));
        }
        // A jump does not reach it, and two do.
        assertEquals(2, Stage.of(Ability.DOUBLE_JUMP).keySet().stream().mapToInt(Cell::up).max().orElseThrow());
    }
}
