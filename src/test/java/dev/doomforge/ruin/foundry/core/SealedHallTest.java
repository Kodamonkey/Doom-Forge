package dev.doomforge.ruin.foundry.core;

import static org.junit.jupiter.api.Assertions.*;

import dev.doomforge.ruin.foundry.core.Model.Pos;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * No move opens a way to Gorm, whatever it is: with his door shut, not even something that flies and fits through any hole
 * gets from the room before his into his hall.
 */
class SealedHallTest {
    private static final int SEEDS = 2000;

    private static boolean shut(Model model, Pos at) {
        Cell cell = model.cells.get(at);
        return cell != null && (cell.mat().shape == Mat.Shape.FULL || cell.mat().shape == Mat.Shape.PILLAR || cell.mat().shape == Mat.Shape.DOOR
                || cell.mat().shape == Mat.Shape.GRATE);
    }

    private static Room find(FoundryLayout layout, RoomKind kind) {
        return layout.rooms().stream().filter(r -> r.kind() == kind).findFirst().orElseThrow();
    }

    private static Pos middle(Room room) {
        Room.Cell2 cell = room.first();
        return new Pos(cell.x() * Room.PITCH, room.lower() ? -Room.DROP : 0, cell.z() * Room.PITCH);
    }

    /** Whether the air of the room before the hall is the air of the hall. */
    private static boolean leaks(FoundryLayout layout, boolean open) {
        Room before = find(layout, RoomKind.VESTIBULE);
        Room hall = find(layout, RoomKind.HALL);
        Model model = Model.of(before, hall);
        if (open) {
            model.cells.replaceAll((pos, cell) -> cell.mat() == Mat.DOOR ? Cell.AIR : cell);
        }
        Rooms.Box box = Rooms.box(hall);
        Pos from = middle(before).up(1);
        Pos goal = middle(hall).to(hall.ahead(), GormHall.CENTRE).up(1);
        assertFalse(shut(model, from));
        assertFalse(shut(model, goal));
        Set<Pos> seen = new HashSet<>(Set.of(from));
        ArrayDeque<Pos> next = new ArrayDeque<>(seen);
        while (!next.isEmpty()) {
            Pos at = next.poll();
            if (at.equals(goal)) {
                return true;
            }
            List<Pos> around = List.of(at.up(1), at.up(-1), at.to(Side.NORTH, 1), at.to(Side.SOUTH, 1), at.to(Side.EAST, 1), at.to(Side.WEST, 1));
            for (Pos to : around) {
                // What was not drawn is rock, except in the hall, where nothing is taken for granted.
                if (!shut(model, to) && (model.cells.containsKey(to) || box.holds(to.x(), to.y(), to.z())) && seen.add(to)) {
                    next.add(to);
                }
            }
        }
        return false;
    }

    @Test void nothingGetsInWithTheDoorShut() {
        for (long seed = 1; seed <= SEEDS; seed++) {
            assertFalse(leaks(FoundryLayout.of(seed * 7919), false), "seed " + seed * 7919);
        }
    }

    @Test void withItOpenAnybodyDoes() {
        for (long seed = 1; seed <= 20; seed++) {
            assertTrue(leaks(FoundryLayout.of(seed * 7919), true), "seed " + seed * 7919);
        }
    }
}
