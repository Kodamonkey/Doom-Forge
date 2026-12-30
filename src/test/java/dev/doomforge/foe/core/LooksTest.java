package dev.doomforge.foe.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

class LooksTest {
    private final Looks<Integer> looks = new Looks<>();

    /** Each looks {@code traces} times through the world whenever it may, and asks again four ticks later. The longest any has waited. */
    private int longest(int mobs, int traces, int ticks) {
        int[] last = new int[mobs];
        int longest = 0;
        for (int now = 1; now <= ticks; now++) {
            looks.begin();
            int spent = 0;
            for (Integer who = looks.next(); who != null; who = looks.next()) {
                longest = Math.max(longest, now - last[who]);
                last[who] = now;
                spent += trace(traces);
            }
            for (int who = 0; who < mobs; who++) {
                if (now - last[who] >= 4 && looks.may(who)) {
                    longest = Math.max(longest, now - last[who]);
                    last[who] = now;
                    spent += trace(traces);
                }
            }
            assertTrue(spent < Looks.PER_TICK + traces, "in one tick: " + spent);
        }
        return Math.max(longest, ticks - Arrays.stream(last).min().orElseThrow());
    }

    private int trace(int times) {
        for (int i = 0; i < times; i++) looks.traced();
        return times;
    }

    @Test void withFewNobodyWaits() {
        assertEquals(4, longest(40, 1, 200));
    }

    /** With four players in sight of a hundred, those who came last would never have looked. */
    @Test void withManyEachHasItsTurn() {
        int longest = longest(100, 4, 400);
        assertTrue(longest <= 4 + 100 * 4 / Looks.PER_TICK, "after " + longest);
    }

    @Test void whoeverWaitsGoesFirstAndIsKeptOnce() {
        looks.begin();
        trace(Looks.PER_TICK);
        assertFalse(looks.may(1));
        assertFalse(looks.may(1));
        assertFalse(looks.may(2));
        assertNull(looks.next(), "not in this tick");
        looks.begin();
        assertFalse(looks.may(3), "the others were here before");
        assertEquals(1, looks.next());
        assertEquals(2, looks.next());
        assertEquals(3, looks.next());
        assertNull(looks.next());
        assertTrue(looks.may(1));
    }

    @Test void nobodyIsLeftFromAnotherWorld() {
        looks.begin();
        trace(Looks.PER_TICK);
        looks.may(1);
        looks.clear();
        looks.begin();
        assertNull(looks.next());
    }
}
