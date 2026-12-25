package dev.doomforge.ruin.foundry.core;

import java.util.ArrayList;
import java.util.List;

/** Draws the rooms and says how much space each one takes. */
public final class Rooms {
    private static final int UNDER = 3;
    private static final int OVER = 11;

    /** Blocks from the middle of the entrance and the floor above, both ends included. */
    public record Box(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        public boolean touches(Box o) {
            return maxX >= o.minX && minX <= o.maxX && maxY >= o.minY && minY <= o.maxY && maxZ >= o.minZ && minZ <= o.maxZ;
        }

        public boolean holds(int x, int y, int z) {
            return x >= minX && x <= maxX && y >= minY && y <= maxY && z >= minZ && z <= maxZ;
        }
    }

    /** What the guardian's part needs to know of his hall, in blocks from the middle of the entrance. */
    public record HallMarks(int[] centre, int radius, int[] outside, List<int[]> pillars) {
    }

    private Rooms() {
    }

    public static void draw(Room room, Canvas out) {
        Painter p = new Painter(room, out);
        switch (room.kind()) {
            case ENTRANCE -> Shafts.entrance(p);
            case GALLERY -> WorkRooms.gallery(p);
            case BARRACKS -> WorkRooms.barracks(p);
            case JETS -> WayRooms.jets(p);
            case PIT -> WayRooms.pit(p);
            case TREASURE -> WorkRooms.treasure(p);
            case CHAPEL -> FireRooms.chapel(p);
            case CRUCIBLE -> FireRooms.crucible(p);
            case STAIRS -> Shafts.stairs(p);
            case VESTIBULE -> GormHall.vestibule(p);
            case HALL -> GormHall.hall(p);
        }
    }

    /** Everything a room draws is inside. Rooms of different floors never touch. */
    public static Box box(Room room) {
        int floor = room.lower() ? -Room.DROP : 0;
        int low = floor - UNDER;
        int high = floor + OVER;
        switch (room.kind()) {
            case ENTRANCE -> high = room.rise() + Shafts.ABOVE;
            case STAIRS -> low = -Room.DROP - UNDER;
            case PIT -> low = floor + WayRooms.PIT_FLOOR - 2;
            default -> {
            }
        }
        int minX = Integer.MAX_VALUE;
        int minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int maxZ = Integer.MIN_VALUE;
        for (Room.Cell2 cell : room.cells()) {
            minX = Math.min(minX, cell.x() * Room.PITCH - Room.HALF);
            maxX = Math.max(maxX, cell.x() * Room.PITCH + Room.HALF);
            minZ = Math.min(minZ, cell.z() * Room.PITCH - Room.HALF);
            maxZ = Math.max(maxZ, cell.z() * Room.PITCH + Room.HALF);
        }
        return new Box(minX, low, minZ, maxX, high, maxZ);
    }

    /** Whether the gate can be on that side with a stair that long: at its foot the stair must not close the way out. */
    public static boolean gateFits(Room entrance, Side gate, int rise) {
        return entrance.rising(gate, rise).exits().stream()
                .noneMatch(exit -> exit == Shafts.foot(rise).turn(gate.turnsFrom(Side.NORTH)));
    }

    public static HallMarks marks(Room hall) {
        List<int[]> pillars = GormHall.feet().stream().map(foot -> at(hall, foot[0], 0, foot[1])).toList();
        return new HallMarks(at(hall, 0, 0, GormHall.CENTRE), GormHall.RADIUS, at(hall, 0, 0, GormHall.DOOR - 2), pillars);
    }

    /** Rows of a pillar of the hall, from its foot to the roof. */
    public static final int PILLAR_HEIGHT = GormHall.HEIGHT;

    /** What a pillar of the hall is made of there. {@code x} and {@code z} go from -1 to 1. */
    public static Mat pillar(int x, int row, int z) {
        return GormHall.pillar(x, row, z);
    }

    /** The crucible of a room that has one. */
    public static int[] crucible(Room room) {
        return at(room, 0, 1, 0);
    }

    /** The middle of each thing to jump on in a pit, where the feet land, and last the far edge. */
    public static List<int[]> leaps(Room pit) {
        List<int[]> all = new ArrayList<>();
        for (Leaps.Pad pad : WayRooms.pads(new Painter(pit, (x, y, z, cell) -> { }))) {
            all.add(at(pit, pad.a(), pad.up(), pad.c()));
        }
        all.add(at(pit, 0, 0, WayRooms.FAR_EDGE + 1));
        return all;
    }

    /** The middle of the top row of the great door. */
    public static int[] doorHeart(Room hall) {
        return at(hall, 0, DoorShape.HEIGHT - 1, GormHall.DOOR);
    }

    /** From the room's own directions to blocks from the middle of the entrance. */
    private static int[] at(Room room, int a, int b, int c) {
        int[][] at = new int[1][];
        new Painter(room, (x, y, z, cell) -> at[0] = new int[] {x, y, z}).set(a, b, c, Mat.AIR);
        return at[0];
    }
}
