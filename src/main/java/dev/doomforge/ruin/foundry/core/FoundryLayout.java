package dev.doomforge.ruin.foundry.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Which rooms a foundry has and how they join, from a seed. A main way goes from the surface to the guardian and
 * side rooms hang from it. By construction the great door is the last thing on the main way, with a chapel before it,
 * and one crucible hangs from each floor.
 */
public final class FoundryLayout {
    /** Cells from the entrance to the edge: beyond that Minecraft would not build it whole. */
    public static final int REACH = 4;
    private static final int TRIES = 400;

    /** @param side of {@code from} it leads out of */
    public record Link(int from, int to, Side side) {
    }

    private final List<Room> rooms = new ArrayList<>();
    private final List<Link> links = new ArrayList<>();
    private final Set<Room.Cell2> upper = new HashSet<>();
    private final Set<Room.Cell2> lower = new HashSet<>();
    private final Random random;

    private FoundryLayout(long seed) {
        random = new Random(seed);
    }

    public static FoundryLayout of(long seed) {
        for (int i = 0; i < TRIES; i++) {
            FoundryLayout layout = new FoundryLayout(Grain.mix(seed, i));
            if (layout.build()) {
                return layout;
            }
        }
        throw new IllegalStateException("No foundry fits for " + seed);
    }

    public List<Room> rooms() {
        return Collections.unmodifiableList(rooms);
    }

    public List<Link> links() {
        return Collections.unmodifiableList(links);
    }

    public Room entrance() {
        return rooms.get(0);
    }

    private boolean build() {
        RoomKind first = random.nextBoolean() ? RoomKind.JETS : RoomKind.PIT;
        RoomKind second = first == RoomKind.JETS ? RoomKind.PIT : RoomKind.JETS;
        // Barracks: one or two, on the way or aside.
        boolean above = random.nextBoolean();
        boolean below = !above || random.nextInt(3) == 0;
        List<RoomKind> top = new ArrayList<>(List.of(first));
        List<RoomKind> bottom = new ArrayList<>(List.of(second));
        List<RoomKind> asideTop = new ArrayList<>(List.of(RoomKind.CRUCIBLE));
        List<RoomKind> asideBottom = new ArrayList<>(List.of(RoomKind.CRUCIBLE));
        if (above) {
            (random.nextBoolean() ? top : asideTop).add(RoomKind.BARRACKS);
        }
        if (below) {
            (random.nextBoolean() ? bottom : asideBottom).add(RoomKind.BARRACKS);
        }
        if (random.nextInt(3) > 0) {
            bottom.add(RoomKind.GALLERY);
        }
        (random.nextInt(3) == 0 ? asideTop : asideBottom).add(RoomKind.TREASURE);
        Collections.shuffle(top, random);
        Collections.shuffle(bottom, random);

        int entrance = start();
        int at = grow(entrance, RoomKind.GALLERY);
        at = spine(at, top);
        int stairs = grow(at, RoomKind.STAIRS);
        at = spine(stairs, bottom);
        at = grow(at, RoomKind.CHAPEL);
        at = grow(at, RoomKind.VESTIBULE);
        at = grow(at, RoomKind.HALL);
        return at > 0 && aside(asideTop, false) && aside(asideBottom, true);
    }

    private int spine(int from, List<RoomKind> kinds) {
        int at = from;
        for (RoomKind kind : kinds) {
            at = grow(at, kind);
        }
        return at;
    }

    private boolean aside(List<RoomKind> kinds, boolean low) {
        for (RoomKind kind : kinds) {
            List<Integer> from = new ArrayList<>();
            for (int i = 0; i < rooms.size(); i++) {
                RoomKind k = rooms.get(i).kind();
                if (k.branches && low == (rooms.get(i).lower() || k == RoomKind.STAIRS)) {
                    from.add(i);
                }
            }
            Collections.shuffle(from, random);
            int made = -1;
            for (int i = 0; made < 0 && i < from.size(); i++) {
                made = grow(from.get(i), kind);
            }
            if (made < 0) {
                return false;
            }
        }
        return true;
    }

    private int start() {
        rooms.add(new Room(RoomKind.ENTRANCE, false, 0, 0, Side.NORTH, Set.of(), 0, random.nextLong()));
        upper.add(new Room.Cell2(0, 0));
        return 0;
    }

    /** A new room out of that one, or -1 if there is no place for it. */
    private int grow(int from, RoomKind kind) {
        if (from < 0) {
            return -1;
        }
        Room parent = rooms.get(from);
        boolean low = parent.lower() || parent.kind() == RoomKind.STAIRS;
        List<Side> sides = new ArrayList<>(waysOut(parent));
        Collections.shuffle(sides, random);
        for (Side side : sides) {
            Room.Cell2 at = parent.last().step(side, 1);
            Room room = new Room(kind, low, at.x(), at.z(), side.opposite(), Set.of(),
                    kind == RoomKind.STAIRS ? Room.DROP : 0, random.nextLong());
            if (fits(room)) {
                rooms.set(from, parent.with(side));
                (low ? lower : upper).addAll(room.cells());
                if (kind == RoomKind.STAIRS) {
                    lower.addAll(room.cells());
                }
                links.add(new Link(from, rooms.size(), side));
                rooms.add(room);
                return rooms.size() - 1;
            }
        }
        return -1;
    }

    private static Set<Side> waysOut(Room room) {
        if (room.kind().straight()) {
            return room.exits().isEmpty() ? EnumSet.of(room.ahead()) : Set.of();
        }
        Set<Side> free = EnumSet.allOf(Side.class);
        free.removeAll(room.exits());
        if (room.kind() != RoomKind.ENTRANCE) {
            // Also for the stairs: at their foot, the last flight comes down on that side.
            free.remove(room.in());
        }
        return free;
    }

    private boolean fits(Room room) {
        for (Room.Cell2 cell : room.cells()) {
            if (Math.abs(cell.x()) > REACH || Math.abs(cell.z()) > REACH
                    || (room.lower() ? lower : upper).contains(cell)
                    || room.kind() == RoomKind.STAIRS && lower.contains(cell)) {
                return false;
            }
        }
        return true;
    }
}
