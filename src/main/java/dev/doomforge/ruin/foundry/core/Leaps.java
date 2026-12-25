package dev.doomforge.ruin.foundry.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Where the things to jump on hang over the hole, and which jumps anybody can make. */
final class Leaps {
    /**
     * Blocks of air between two edges that a running jump crosses without any ability, with room to spare: Minecraft
     * allows 4 on the level and 3 one block up.
     */
    static final int LEVEL_GAP = 3;
    static final int UP_GAP = 2;

    /** @param half blocks from its middle to its edge */
    record Pad(int a, int c, int up, int half, boolean hanging) {
    }

    private Leaps() {
    }

    /** One line of them from the near edge to the far one. */
    static List<Pad> pads(long seed, int kind) {
        Random random = new Random(Grain.mix(seed, 71));
        List<Pad> pads = new ArrayList<>();
        int edge = WayRooms.NEAR_EDGE;
        int a = 0;
        int up = 0;
        // Air left between here and the far edge.
        int left = WayRooms.FAR_EDGE - edge - 1;
        while (left > LEVEL_GAP) {
            int half = 1;
            int size = 2 * half + 1;
            int gap = Math.min(2 + random.nextInt(2), left - size);
            int next = kind == 0 ? 0 : random.nextInt(3) - 1;
            if (up + next < -1 || up + next > 1) {
                next = 0;
            }
            if (left - gap - size <= LEVEL_GAP && up + next < 0) {
                // From the last one nobody has to jump far and up at once.
                next = -up;
            }
            if (next > 0) {
                gap = Math.min(gap, UP_GAP);
            }
            left -= gap + size;
            int c = edge + gap + 1 + half;
            int side = kind == 1 ? 0 : random.nextInt(3) - 1;
            // Sideways it only shifts: the edges still face each other over most of their width.
            a = Math.max(-3, Math.min(3, a + side));
            up += next;
            pads.add(new Pad(a, c, up, half, kind != 1));
            edge = c + half;
        }
        return pads;
    }

    /** Whether that jump can be made: edges {@code gap} blocks apart along the hole, {@code aside} blocks sideways. */
    static boolean reaches(int gap, int aside, int rise) {
        return rise <= 1 && Math.hypot(gap, aside) <= (rise > 0 ? UP_GAP : LEVEL_GAP);
    }
}
