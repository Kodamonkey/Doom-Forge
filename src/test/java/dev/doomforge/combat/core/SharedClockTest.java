package dev.doomforge.combat.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SharedClockTest {
    /** The server's clock when something happens, less the player's when they see it. */
    private static final long APART = 5000;
    private static final int DELAY = 3;

    private final SharedClock clock = new SharedClock();

    /** What they were asked was seen this much later than usual. */
    private void answers(long... late) {
        for (int i = 0; i < late.length; i++) clock.heard(100 + 10L * i + late[i], 100 + 10L * i + APART);
    }

    /** One made at 300 by the player's clock that is heard this much later than usual: 300 if it counts as any other. */
    private long pressed(long late) {
        return clock.pressed(300, 300 + APART + DELAY + late, DELAY, 0) - APART - DELAY;
    }

    @Test void withoutAnswersItIsWhenItIsHeard() {
        assertEquals(700, clock.pressed(3, 700, DELAY, 0));
    }
    @Test void oneThatComesOnTimeIsWhenItIsHeard() {
        answers(0, 0, 0, 0);
        assertEquals(300, pressed(0));
    }
    @Test void theConnectionStumbles() {
        answers(0, 1, 0, -1, 0, 0, 4, 0);
        assertEquals(300, pressed(1));
        assertEquals(300, pressed(2));
        assertEquals(300, pressed(-1));
    }
    /** What the wait is counts, and not how long this one took to come: or a parry would be judged by two measures. */
    @Test void itIsMeasuredFromWhatTheBlowWaits() {
        answers(0, 0, 0, 0);
        long heard = 300 + APART + DELAY;
        assertEquals(heard - 1, clock.pressed(300, heard, DELAY - 1, 0));
        assertEquals(heard + 1, clock.pressed(300, heard, DELAY + 1, 0));
    }
    /** Whoever is further than what is waited for has to press that much earlier. */
    @Test void whatIsNotWaitedForIsLost() {
        answers(0, 0, 0, 0);
        long heard = 300 + APART + 9;
        assertEquals(heard, clock.pressed(300, heard, 4, 5));
        assertEquals(heard, clock.pressed(300, heard + 1, 4, 5));
    }
    @Test void outOfTheMarginItIsWhenItIsHeard() {
        answers(0, 0, 0, 0);
        assertEquals(303, pressed(3), "too long ago");
        assertEquals(300, pressed(-DELAY), "seen just as it is heard");
        assertEquals(300 - DELAY - 1, pressed(-DELAY - 1), "it cannot have been made after it was heard");
    }
    /** Whatever somebody says: from two ticks before what the delay explains, to now. */
    @Test void aLieIsWorthNoMoreThanTheMargin() {
        answers(0, 0, 0, 0);
        long heard = 9000;
        long[] lies = {Long.MIN_VALUE, Long.MAX_VALUE, 0, -1, heard, heard * 2};
        for (long lie : lies) trimmed(clock.pressed(lie, heard, DELAY, 0), heard);
        for (long lie = heard - APART - 50; lie < heard - APART + 50; lie++) trimmed(clock.pressed(lie, heard, DELAY, 0), heard);
        SharedClock liar = new SharedClock();
        liar.heard(Long.MIN_VALUE, 10);
        for (long lie : lies) trimmed(liar.pressed(lie, heard, DELAY, 0), heard);
    }
    private static void trimmed(long pressed, long heard) {
        long seen = pressed - DELAY;
        assertTrue(seen >= heard - DELAY - 2 && seen <= heard, "seen at " + seen + ", heard at " + heard);
    }
    @Test void onlyTheLastAnswersCount() {
        answers(50, 50, 50, 50, 0, 0, 0, 0, 0, 0, 0, 0);
        assertEquals(300, pressed(1));
    }
}
