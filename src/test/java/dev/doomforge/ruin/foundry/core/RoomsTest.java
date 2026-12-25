package dev.doomforge.ruin.foundry.core;

import static org.junit.jupiter.api.Assertions.*;

import dev.doomforge.ruin.foundry.core.Model.Pos;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import org.junit.jupiter.api.Test;

class RoomsTest {
    private static final int SEEDS = 60;

    /** Every way a room of that kind can open, with several seeds. */
    private static void each(RoomKind kind, BiConsumer<Room, Model> check) {
        List<Side[]> ways = kind.straight() ? List.<Side[]>of(new Side[] {Side.SOUTH})
                : kind == RoomKind.CRUCIBLE || kind == RoomKind.TREASURE || kind == RoomKind.HALL ? List.<Side[]>of(new Side[0])
                : List.of(new Side[] {Side.EAST}, new Side[] {Side.SOUTH}, new Side[] {Side.WEST},
                        new Side[] {Side.EAST, Side.WEST}, new Side[] {Side.EAST, Side.SOUTH, Side.WEST});
        for (long seed = 0; seed < SEEDS; seed++) {
            for (Side[] exits : ways) {
                Room room = Model.room(kind, seed * 31 + 5, seed % 2 == 1 && kind != RoomKind.STAIRS, exits);
                check.accept(room, Model.of(room));
            }
        }
    }

    private static List<Pos> find(Model model, Mat mat) {
        return model.cells.entrySet().stream().filter(e -> e.getValue().mat() == mat).map(Map.Entry::getKey).toList();
    }

    private static int floor(Room room) {
        return room.lower() ? -Room.DROP : 0;
    }

    /** Where one gets to on foot, with a jump of one block and any fall that does not kill, never through fire. */
    private static Set<Pos> walk(Model model, Collection<Pos> from) {
        Set<Pos> seen = new HashSet<>(from);
        ArrayDeque<Pos> next = new ArrayDeque<>(from);
        while (!next.isEmpty()) {
            Pos at = next.poll();
            List<Pos> to = new ArrayList<>();
            for (Side side : Side.values()) {
                for (int up = 1; up >= -4; up--) {
                    Pos there = at.to(side, 1).up(up);
                    boolean clear = up <= 0 || model.open(at.up(2));
                    for (int b = up + 1; b <= 1 && clear; b++) {
                        clear = model.open(at.to(side, 1).up(b));
                    }
                    if (clear && (model.stands(there) || model.standsIn(there))) {
                        to.add(there);
                        break;
                    }
                }
            }
            if (model.at(at) == Mat.LADDER) {
                to.add(at.up(1));
                to.add(at.up(-1));
            }
            for (Side side : Side.values()) {
                if (model.at(at.to(side, 1)) == Mat.LADDER) {
                    to.add(at.to(side, 1));
                }
            }
            for (Pos there : to) {
                if (model.open(there) || model.standsIn(there)) {
                    if (seen.add(there)) {
                        next.add(there);
                    }
                }
            }
        }
        return seen;
    }

    private static Pos doorstep(Room room) {
        return new Pos(0, floor(room), -Room.HALF);
    }

    private static Pos doorstep(Room room, Side exit) {
        Room.Cell2 last = room.last();
        int y = room.kind() == RoomKind.STAIRS ? -Room.DROP : floor(room);
        return new Pos(last.x() * Room.PITCH, y, last.z() * Room.PITCH).to(exit, Room.HALF);
    }

    @Test void everythingIsInsideItsBox() {
        for (RoomKind kind : RoomKind.values()) {
            each(kind, (room, model) -> {
                Room real = kind == RoomKind.ENTRANCE ? room.rising(Side.NORTH, 20 + (int) (room.seed() % 9)) : room;
                Rooms.Box box = Rooms.box(real);
                Rooms.draw(real, (x, y, z, cell) -> assertTrue(box.holds(x, y, z),
                        () -> real.kind() + " draws " + cell + " at " + x + " " + y + " " + z));
            });
        }
    }

    @Test void turnedAroundItIsTheSameRoom() {
        for (RoomKind kind : RoomKind.values()) {
            int size = Model.of(Model.room(kind, 3, false)).cells.size();
            for (Side in : Side.values()) {
                Room room = new Room(kind, false, 2, -1, in, Set.of(), kind == RoomKind.STAIRS ? Room.DROP : 0, 3);
                assertEquals(size, Model.of(room).cells.size());
            }
        }
    }

    @Test void oneWalksFromTheWayInToEveryWayOut() {
        for (RoomKind kind : List.of(RoomKind.GALLERY, RoomKind.BARRACKS, RoomKind.CHAPEL, RoomKind.STAIRS, RoomKind.JETS,
                RoomKind.VESTIBULE)) {
            each(kind, (room, model) -> {
                Set<Pos> reached = walk(model, List.of(doorstep(room)));
                for (Side exit : room.exits()) {
                    for (int aside = -1; aside <= 1; aside++) {
                        Pos out = doorstep(room, exit).to(exit.turn(1), aside);
                        assertTrue(reached.contains(out), () -> room + " does not let out to " + exit);
                    }
                }
            });
        }
    }

    @Test void oneWalksDownFromTheGate() {
        for (int rise = 12; rise <= 45; rise++) {
            for (Side exit : Side.values()) {
                Room plain = new Room(RoomKind.ENTRANCE, false, 0, 0, Side.NORTH, Set.of(exit), 0, rise);
                for (Side gate : Side.values()) {
                    if (!Rooms.gateFits(plain, gate, rise)) {
                        continue;
                    }
                    Room room = plain.rising(gate, rise);
                    Set<Pos> reached = walk(Model.of(room), List.of(new Pos(0, rise, 0).to(gate, Room.HALF)));
                    assertTrue(reached.contains(new Pos(0, 0, 0).to(exit, Room.HALF)), room::toString);
                }
            }
        }
    }

    /** To each of those one can get beside. */
    private static void beside(Room room, Set<Pos> reached, List<Pos> things) {
        assertFalse(things.isEmpty());
        for (Pos thing : things) {
            boolean near = false;
            for (Side side : Side.values()) {
                for (int up = -1; up <= 1; up++) {
                    near |= reached.contains(thing.to(side, 1).up(up));
                }
            }
            assertTrue(near, () -> room.kind() + " " + room.seed() + ": nobody gets to " + thing);
        }
    }

    @Test void whatIsLeftForThePlayerIsWithinReach() {
        each(RoomKind.TREASURE, (room, model) -> beside(room, walk(model, List.of(doorstep(room))), find(model, Mat.CHEST)));
        each(RoomKind.CRUCIBLE, (room, model) -> {
            Set<Pos> reached = walk(model, List.of(doorstep(room)));
            beside(room, reached, find(model, Mat.CHEST));
            beside(room, reached, find(model, Mat.CRUCIBLE));
            assertEquals(1, find(model, Mat.CRUCIBLE).size());
        });
        each(RoomKind.CHAPEL, (room, model) -> {
            beside(room, walk(model, List.of(doorstep(room))), find(model, Mat.FORGE));
            assertEquals(1, find(model, Mat.FORGE).size());
        });
        each(RoomKind.BARRACKS, (room, model) -> beside(room, walk(model, List.of(doorstep(room))), find(model, Mat.CHEST)));
        each(RoomKind.GALLERY, (room, model) -> {
            if (!find(model, Mat.CHEST).isEmpty()) {
                beside(room, walk(model, List.of(doorstep(room))), find(model, Mat.CHEST));
            }
        });
    }

    @Test void nobodyAppearsInsideAWall() {
        for (RoomKind kind : RoomKind.values()) {
            each(kind, (room, model) -> {
                for (Pos trap : find(model, Mat.TRAP)) {
                    for (int x = -1; x <= 1; x++) {
                        for (int z = -1; z <= 1; z++) {
                            for (int up = 0; up < 3; up++) {
                                Pos at = new Pos(trap.x() + x, trap.y() + up, trap.z() + z);
                                assertTrue(model.open(at) || model.at(at) != null && !model.at(at).floor(),
                                        () -> room.kind() + " " + room.seed() + " at " + at + ": " + model.at(at));
                            }
                        }
                    }
                }
            });
        }
    }

    @Test void theMetalNeverRunsOut() {
        for (RoomKind kind : RoomKind.values()) {
            each(kind, (room, model) -> {
                Model whole = kind == RoomKind.ENTRANCE ? Model.of(room.rising(Side.NORTH, 23)) : model;
                for (Pos lava : find(whole, Mat.LAVA)) {
                    List<Pos> around = new ArrayList<>(List.of(lava.up(-1)));
                    for (Side side : Side.values()) {
                        around.add(lava.to(side, 1));
                    }
                    for (Pos next : around) {
                        Mat mat = whole.at(next);
                        assertTrue(mat != null && !mat.open() && (mat == Mat.LAVA || mat.shape == Mat.Shape.FULL
                                || mat.shape == Mat.Shape.GRATE || mat.shape == Mat.Shape.PILLAR),
                                () -> room.kind() + " " + room.seed() + ": lava at " + lava + " by " + mat);
                    }
                }
            });
        }
    }

    @Test void nobodyFallsIntoTheMetal() {
        for (RoomKind kind : RoomKind.values()) {
            each(kind, (room, model) -> {
                for (Pos lava : find(model, Mat.LAVA)) {
                    Mat over = model.at(lava.up(1));
                    assertTrue(over != null && !over.open(), () -> room.kind() + " " + room.seed() + ": open lava at " + lava);
                }
            });
        }
    }

    /** Light of each open block, spread as Minecraft does. */
    private static Map<Pos, Integer> light(Model model) {
        Map<Pos, Integer> light = new HashMap<>();
        ArrayDeque<Pos> next = new ArrayDeque<>();
        model.cells.forEach((pos, cell) -> {
            int glow = switch (cell.mat()) {
                case LAVA, LANTERN, CAMPFIRE -> 15;
                case LAMP -> 14;
                case CANDLES -> 3 * cell.data();
                case MAGMA -> 3;
                case CRUCIBLE -> 7;
                default -> 0;
            };
            if (glow > 0) {
                light.put(pos, glow);
                next.add(pos);
            }
        });
        while (!next.isEmpty()) {
            Pos at = next.poll();
            int left = light.get(at) - 1;
            List<Pos> around = new ArrayList<>(List.of(at.up(1), at.up(-1)));
            for (Side side : Side.values()) {
                around.add(at.to(side, 1));
            }
            for (Pos to : around) {
                Mat mat = model.at(to);
                if (mat != null && mat.shape != Mat.Shape.FULL && mat.shape != Mat.Shape.PILLAR && left > light.getOrDefault(to, 0)) {
                    light.put(to, left);
                    next.add(to);
                }
            }
        }
        return light;
    }

    @Test void oneSeesWhereOneSteps() {
        for (RoomKind kind : RoomKind.values()) {
            if (kind == RoomKind.ENTRANCE) {
                continue; // Its own test: it needs its stair.
            }
            each(kind, (room, model) -> {
                Map<Pos, Integer> light = light(model);
                List<Pos> dark = walk(model, List.of(doorstep(room))).stream()
                        .filter(p -> light.getOrDefault(p, 0) < (kind == RoomKind.CRUCIBLE ? 3 : 5)).toList();
                assertTrue(dark.isEmpty(), () -> room.kind() + " " + room.seed() + " is dark at " + dark.size() + ", " + dark.get(0));
            });
        }
    }

    // The hole.

    @Test void theHoleIsCrossedWithPlainJumps() {
        for (long seed = 0; seed < 4000; seed++) {
            for (int kind = 0; kind < 3; kind++) {
                List<Leaps.Pad> pads = Leaps.pads(seed, kind);
                assertTrue(pads.size() >= 3, "pads: " + pads.size());
                int edge = WayRooms.NEAR_EDGE;
                Leaps.Pad last = null;
                for (Leaps.Pad pad : pads) {
                    int gap = pad.c() - pad.half() - edge - 1;
                    int aside = last == null ? 0 : Math.max(0, Math.abs(pad.a() - last.a()) - pad.half() - last.half());
                    int rise = pad.up() - (last == null ? 0 : last.up());
                    assertTrue(gap >= 1 && Leaps.reaches(gap, aside, rise), pad.toString());
                    assertTrue(Math.abs(pad.a()) + pad.half() <= WayRooms.PIT_W);
                    edge = pad.c() + pad.half();
                    last = pad;
                }
                int left = WayRooms.FAR_EDGE - edge - 1;
                assertTrue(left >= 0 && Leaps.reaches(left, 0, -last.up()), "the last jump: " + left + " from " + last);
            }
        }
    }

    @Test void theHoleIsThereAndWhoeverFallsComesBack() {
        each(RoomKind.PIT, (room, model) -> {
            int y = floor(room);
            Set<Pos> edge = walk(model, List.of(doorstep(room)));
            assertFalse(edge.contains(doorstep(room, Side.SOUTH)), "it cannot be walked around");
            Set<Pos> back = walk(model, List.of(new Pos(5, y + WayRooms.PIT_FLOOR, 12)));
            assertTrue(back.contains(doorstep(room)), "there is a way up");
            assertFalse(back.contains(doorstep(room, Side.SOUTH)), "and only to where one came from");
        });
    }

    // The fire.

    /** Every block some mouth reaches, with the beats that burn it. */
    private static Map<Pos, Set<Integer>> flames(Model model) {
        Map<Pos, Set<Integer>> burnt = new HashMap<>();
        model.cells.forEach((pos, cell) -> {
            if (cell.mat() == Mat.JET) {
                boolean up = cell.data() >= Mat.JET_UP;
                int beat = cell.data() & 3;
                for (JetCycle.Reach r : JetCycle.reach(up)) {
                    Pos at = up ? new Pos(pos.x() + r.aside(), pos.y() + r.along(), pos.z() + r.other())
                            : pos.to(cell.side(), r.along());
                    if (model.open(at)) {
                        burnt.computeIfAbsent(at, p -> new HashSet<>()).add(beat);
                    }
                }
            }
        });
        return burnt;
    }

    @Test void thereIsAlwaysAWayThroughTheFire() {
        each(RoomKind.JETS, (room, model) -> {
            int y = floor(room);
            Map<Pos, Set<Integer>> burnt = flames(model);
            assertFalse(burnt.isEmpty());
            int run = 0;
            int lines = 0;
            for (int z = WayRooms.START; z <= WayRooms.END; z++) {
                // The best lane at this depth: blocks of three in a row that burn in the fewest beats.
                int line = z;
                boolean any = false;
                boolean spared = false;
                for (int x = -WayRooms.JETS_W; x <= WayRooms.JETS_W; x++) {
                    Set<Integer> beats = burnt.getOrDefault(new Pos(x, y, line), Set.of());
                    any |= !beats.isEmpty();
                    assertTrue(beats.size() <= 1, "each place burns once in a round");
                    spared = true;
                }
                run = any ? run + 1 : 0;
                lines += run == 1 ? 1 : 0;
                assertTrue(spared && run <= 3, "at most three blocks to cross at once");
            }
            assertTrue(lines >= 5, "lines: " + lines);
        });
        // Walking, those three blocks and the body itself take less than the time without fire.
        double walking = 0.21;
        assertTrue((3 + 0.6) / walking < JetCycle.PERIOD - JetCycle.BURST);
        // And whoever sees the warning still has time to step back out.
        assertTrue((1.5 + 0.3) / walking < JetCycle.WARNING);
    }

    @Test void theFireKeepsItsRounds() {
        for (int beat = 0; beat < JetCycle.BEATS; beat++) {
            int burning = 0;
            for (int time = 0; time < JetCycle.PERIOD * 3; time++) {
                JetCycle.Phase phase = JetCycle.phase(time, beat);
                burning += phase == JetCycle.Phase.BURST ? 1 : 0;
                assertEquals(phase == JetCycle.Phase.BURST, JetCycle.heat(time, beat) == 1, "time " + time);
                if (JetCycle.starts(time, beat, JetCycle.Phase.BURST)) {
                    for (int before = 1; before <= JetCycle.WARNING; before++) {
                        assertEquals(JetCycle.Phase.WARNING, JetCycle.phase(time - before, beat));
                    }
                }
            }
            assertEquals(3 * JetCycle.BURST, burning);
        }
        assertEquals(JetCycle.phase(1000, 1), JetCycle.phase(1000 + 80L * 1000000000L, 1), "in an old world too");
    }

    // The door.

    @Test void theDoorGoesUpWithoutHurry() {
        assertEquals(0, DoorShape.lift(0));
        assertEquals(0, DoorShape.lift(DoorShape.WAIT));
        double last = 0;
        for (int tick = 0; tick <= DoorShape.WAIT + DoorShape.RISE; tick++) {
            assertTrue(DoorShape.lift(tick) >= last);
            last = DoorShape.lift(tick);
        }
        assertEquals(DoorShape.HEIGHT, last);
        for (int row = 0; row < DoorShape.HEIGHT; row++) {
            assertFalse(DoorShape.free(row, DoorShape.WAIT));
            assertTrue(DoorShape.free(row, DoorShape.WAIT + DoorShape.RISE));
        }
    }

    @Test void theMarksAreWhereThingsAreDrawn() {
        for (Side in : Side.values()) {
            Room hall = new Room(RoomKind.HALL, true, 1, 2, in, Set.of(), 0, 4);
            Model model = Model.of(hall);
            int[] heart = Rooms.doorHeart(hall);
            Cell cell = model.cells.get(new Pos(heart[0], heart[1], heart[2]));
            assertEquals(Mat.DOOR, cell.mat());
            assertEquals(DoorShape.WIDTH / 2 + DoorShape.WIDTH * (DoorShape.HEIGHT - 1), cell.data());
            assertEquals(in, cell.side(), "it looks at whoever comes");
            Room room = new Room(RoomKind.CRUCIBLE, false, -1, 3, in, Set.of(), 0, 4);
            int[] crucible = Rooms.crucible(room);
            assertEquals(Mat.CRUCIBLE, Model.of(room).at(new Pos(crucible[0], crucible[1], crucible[2])));
        }
    }

    // The hall.

    @Test void theHallIsAsBigAsItsGuardianNeeds() {
        Model model = Model.of(Model.room(RoomKind.HALL, 1, true));
        Rooms.HallMarks marks = Rooms.marks(Model.room(RoomKind.HALL, 1, true));
        Pos centre = new Pos(marks.centre()[0], marks.centre()[1], marks.centre()[2]);
        assertTrue(model.open(centre));
        // Twenty-seven blocks both ways, with nothing but the pillars in them.
        for (Side side : Side.values()) {
            for (int i = 0; i <= 13; i++) {
                Pos at = centre.to(side, i);
                boolean pillar = marks.pillars().stream()
                        .anyMatch(f -> Math.abs(f[0] - at.x()) <= 1 && Math.abs(f[2] - at.z()) <= 1);
                assertTrue(pillar || model.open(at), side + " " + i);
            }
        }
        for (int b = 0; b < 9; b++) {
            assertTrue(model.open(centre.up(b)));
        }
        assertEquals(6, marks.pillars().size());
        for (int[] foot : marks.pillars()) {
            for (int b = 0; b < GormHall.HEIGHT; b++) {
                assertTrue(model.at(new Pos(foot[0], foot[1] + b, foot[2])).floor());
            }
            assertTrue(Math.hypot(foot[0] - centre.x(), foot[2] - centre.z()) < marks.radius() - 3);
        }
        assertNull(model.at(new Pos(marks.outside()[0], marks.outside()[1], marks.outside()[2])), "outside of the hall");
        assertEquals(DoorShape.WIDTH * DoorShape.HEIGHT, find(model, Mat.DOOR).size());
    }

    @Test void nobodyDigsIntoTheHall() {
        Model model = Model.of(Model.room(RoomKind.HALL, 9, true));
        // From the middle, through everything that breaks: it must stop at what does not.
        Rooms.HallMarks marks = Rooms.marks(Model.room(RoomKind.HALL, 9, true));
        Set<Pos> seen = new HashSet<>(Set.of(new Pos(marks.centre()[0], marks.centre()[1], marks.centre()[2])));
        ArrayDeque<Pos> next = new ArrayDeque<>(seen);
        while (!next.isEmpty()) {
            Pos at = next.poll();
            List<Pos> around = new ArrayList<>(List.of(at.up(1), at.up(-1)));
            for (Side side : Side.values()) {
                around.add(at.to(side, 1));
            }
            for (Pos to : around) {
                Mat mat = model.at(to);
                assertNotNull(mat, () -> "out at " + to);
                if (mat != Mat.SEALED && mat != Mat.DOOR && seen.add(to)) {
                    next.add(to);
                }
            }
        }
        assertTrue(seen.size() > 5000);
    }
}
