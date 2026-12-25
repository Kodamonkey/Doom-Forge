package dev.doomforge.ruin.foundry.core;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * One room, placed on the grid of its floor. The first cell is the one with the entrance.
 *
 * @param lower whether it is on the lower floor; the stairs belong to the upper one and reach both
 * @param in    side of the first cell it is entered by. For the entrance, the side of the gate on the surface
 * @param exits sides that lead on. For the rooms of two cells and the hall, sides of the last one
 * @param rise  blocks its stair climbs, 0 if it has none
 * @param seed  what is drawn at random inside
 */
public record Room(RoomKind kind, boolean lower, int cx, int cz, Side in, Set<Side> exits, int rise, long seed) {
    /** Blocks from one cell to the next. Odd: every doorway is in the middle of its side. */
    public static final int PITCH = 21;
    public static final int HALF = PITCH / 2;
    /** Blocks between the floors of both levels. */
    public static final int DROP = 20;

    public record Cell2(int x, int z) {
        Cell2 step(Side side, int cells) {
            return new Cell2(x + side.dx * cells, z + side.dz * cells);
        }
    }

    public Room {
        exits = exits.isEmpty() ? Set.of() : Set.copyOf(EnumSet.copyOf(exits));
    }

    /** Where one walks to on entering. */
    public Side ahead() {
        return in.opposite();
    }

    public Cell2 first() {
        return new Cell2(cx, cz);
    }

    /** The cell its exits open from. */
    public Cell2 last() {
        return kind.straight() ? first().step(ahead(), kind.depth - 1) : first();
    }

    /** Every cell it takes, on its own floor. */
    public List<Cell2> cells() {
        List<Cell2> all = new ArrayList<>();
        Side across = in.turn(1);
        for (int d = 0; d < kind.depth; d++) {
            for (int w = -(kind.width / 2); w <= kind.width / 2; w++) {
                all.add(first().step(ahead(), d).step(across, w));
            }
        }
        return all;
    }

    /** Quarter turns from the drawing, which is always entered from the north, to its place. */
    public int turns() {
        return in.turnsFrom(Side.NORTH);
    }

    /** Whether it opens to this side, in the drawing's own directions. */
    public boolean opens(Side drawn) {
        return exits.contains(drawn.turn(turns()));
    }

    Room with(Side exit) {
        Set<Side> more = EnumSet.noneOf(Side.class);
        more.addAll(exits);
        more.add(exit);
        return new Room(kind, lower, cx, cz, in, more, rise, seed);
    }

    /** The same entrance with its gate to that side and its stair that long. */
    public Room rising(Side gate, int blocks) {
        return new Room(kind, lower, cx, cz, gate, exits, blocks, seed);
    }
}
