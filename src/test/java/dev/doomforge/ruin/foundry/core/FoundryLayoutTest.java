package dev.doomforge.ruin.foundry.core;

import static org.junit.jupiter.api.Assertions.*;

import dev.doomforge.ruin.foundry.core.FoundryLayout.Link;
import java.util.ArrayDeque;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;

class FoundryLayoutTest {
    private static final int SEEDS = 6000;

    private static void each(Consumer<FoundryLayout> check) {
        for (long seed = 0; seed < SEEDS; seed++) {
            check.accept(FoundryLayout.of(seed * 7919 - 3000));
        }
    }

    private static int count(FoundryLayout layout, RoomKind kind) {
        return (int) layout.rooms().stream().filter(r -> r.kind() == kind).count();
    }

    /** Rooms one walks to from the surface without going through that one. */
    private static Set<Integer> reached(FoundryLayout layout, int shut) {
        Set<Integer> seen = new HashSet<>(Set.of(0));
        ArrayDeque<Integer> next = new ArrayDeque<>(seen);
        while (!next.isEmpty()) {
            int at = next.poll();
            for (Link link : layout.links()) {
                int other = link.from() == at ? link.to() : link.to() == at ? link.from() : -1;
                if (other >= 0 && other != shut && seen.add(other)) {
                    next.add(other);
                }
            }
        }
        return seen;
    }

    private static int find(FoundryLayout layout, RoomKind kind) {
        for (int i = 0; i < layout.rooms().size(); i++) {
            if (layout.rooms().get(i).kind() == kind) {
                return i;
            }
        }
        throw new AssertionError("no " + kind);
    }

    @Test void theSameSeedIsTheSameFoundry() {
        for (long seed = 0; seed < 200; seed++) {
            assertEquals(FoundryLayout.of(seed).rooms(), FoundryLayout.of(seed).rooms());
        }
    }

    @Test void itHasTenToFourteenRoomsAndAllItNeeds() {
        Set<Integer> sizes = new HashSet<>();
        Set<List<RoomKind>> orders = new HashSet<>();
        each(layout -> {
            int size = layout.rooms().size();
            sizes.add(size);
            orders.add(layout.rooms().stream().map(Room::kind).toList());
            assertTrue(size >= 10 && size <= 14, "rooms: " + size);
            assertEquals(2, count(layout, RoomKind.CRUCIBLE));
            for (RoomKind one : List.of(RoomKind.ENTRANCE, RoomKind.JETS, RoomKind.PIT, RoomKind.TREASURE, RoomKind.CHAPEL,
                    RoomKind.STAIRS, RoomKind.VESTIBULE, RoomKind.HALL)) {
                assertEquals(1, count(layout, one), one.name());
            }
            assertTrue(count(layout, RoomKind.GALLERY) >= 1);
            assertTrue(count(layout, RoomKind.BARRACKS) >= 1);
        });
        assertTrue(sizes.size() >= 3, "sizes: " + sizes);
        assertTrue(orders.size() >= 20, "orders: " + orders.size());
    }

    @Test void noTwoRoomsShareABlock() {
        each(layout -> {
            List<Room> rooms = layout.rooms();
            for (int i = 0; i < rooms.size(); i++) {
                for (int j = 0; j < i; j++) {
                    Room a = rooms.get(i);
                    Room b = rooms.get(j);
                    assertFalse(Rooms.box(a).touches(Rooms.box(b)), () -> a + " and " + b);
                }
            }
        });
    }

    @Test void minecraftBuildsItWhole() {
        // It keeps track of a structure for eight chunks around the one it starts in.
        int most = 8 * 16 - 15;
        each(layout -> layout.rooms().forEach(room -> {
            Rooms.Box box = Rooms.box(room);
            assertTrue(box.minX() >= -most && box.maxX() <= most && box.minZ() >= -most && box.maxZ() <= most);
        }));
    }

    @Test void everyRoomIsReachedAndTheDoorsMeet() {
        each(layout -> {
            assertEquals(layout.rooms().size(), reached(layout, -1).size());
            assertEquals(layout.rooms().size() - 1, layout.links().size());
            for (Link link : layout.links()) {
                Room from = layout.rooms().get(link.from());
                Room to = layout.rooms().get(link.to());
                assertTrue(from.exits().contains(link.side()));
                assertEquals(link.side().opposite(), to.in());
                assertEquals(from.last().step(link.side(), 1), to.first());
                assertEquals(from.lower() || from.kind() == RoomKind.STAIRS, to.lower());
            }
            assertEquals(layout.links().size(), layout.rooms().stream().mapToInt(r -> r.exits().size()).sum());
        });
    }

    @Test void bothCruciblesAndTheChapelComeBeforeTheGreatDoor() {
        each(layout -> {
            int hall = find(layout, RoomKind.HALL);
            Set<Integer> before = reached(layout, hall);
            assertEquals(2, before.stream().filter(i -> layout.rooms().get(i).kind() == RoomKind.CRUCIBLE).count());
            assertEquals(layout.rooms().size() - 1, before.size(), "nothing but the hall is behind the door");
            assertFalse(reached(layout, find(layout, RoomKind.CHAPEL)).contains(hall), "the chapel is on the way");
            assertFalse(reached(layout, find(layout, RoomKind.VESTIBULE)).contains(hall));
            assertFalse(reached(layout, find(layout, RoomKind.PIT)).contains(hall), "the pit is on the way");
            assertFalse(reached(layout, find(layout, RoomKind.JETS)).contains(hall), "the fire is on the way");
        });
    }

    @Test void oneCrucibleOnEachFloor() {
        each(layout -> assertEquals(1, layout.rooms().stream()
                .filter(r -> r.kind() == RoomKind.CRUCIBLE && r.lower()).count()));
    }

    @Test void whereTheWayEndsThereIsSomething() {
        each(layout -> layout.rooms().forEach(room -> {
            if (room.exits().isEmpty()) {
                assertTrue(room.kind().rewards, room.kind() + " leads nowhere");
            }
        }));
    }

    @Test void theGateAlwaysHasASide() {
        for (int rise = 10; rise <= 60; rise++) {
            int length = rise;
            for (long seed = 0; seed < 60; seed++) {
                Room entrance = FoundryLayout.of(seed).entrance();
                Map<Side, Boolean> fits = new EnumMap<>(Side.class);
                for (Side side : Side.values()) {
                    fits.put(side, Rooms.gateFits(entrance, side, length));
                }
                assertEquals(3, fits.values().stream().filter(b -> b).count());
            }
        }
    }
}
