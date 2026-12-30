package dev.doomforge.combat.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DelayMeterTest {
    private final DelayMeter meter = new DelayMeter();
    private long now = 1000;

    /** This long with everything taking {@code trip} ticks there and back. */
    private void play(int ticks, int trip) {
        int[] number = new int[ticks + trip + 1];
        for (int i = 0; i < ticks; i++, now++) {
            int asked = meter.ask(now);
            if (asked != DelayMeter.NOTHING) number[i] = asked;
            if (i >= trip && number[i - trip] > 0) assertTrue(meter.heard(number[i - trip], now));
            meter.tick(now);
        }
    }

    @Test void nothingIsKnownAtFirst() {
        assertEquals(0, meter.ticks());
        meter.tick(now);
        assertEquals(0, meter.ticks());
    }
    @Test void itAsksEveryTenTicks() {
        int asked = 0;
        for (int i = 0; i < 100; i++) asked += meter.ask(now + i) != DelayMeter.NOTHING ? 1 : 0;
        assertEquals(10, asked);
    }
    @Test void itIsTheWayThereAndBack() {
        for (int trip = 0; trip <= DelayMeter.AT_MOST; trip++) {
            play(200, trip);
            assertEquals(trip, meter.ticks());
            assertEquals(trip, meter.trip());
        }
    }
    @Test void neverMoreThanFour() {
        play(400, 9);
        assertEquals(4, meter.ticks());
        assertEquals(9, meter.trip());
    }
    @Test void itMovesOneTickASecondAtMost() {
        play(200, 0);
        long changed = Long.MIN_VALUE / 2;
        int last = 0;
        int number = 0;
        for (int i = 0; i < 200; i++, now++) {
            int asked = meter.ask(now);
            if (asked != DelayMeter.NOTHING) number = asked;
            if (i % 10 == 9) meter.heard(number, now + 100);
            meter.tick(now);
            if (meter.ticks() != last) {
                assertEquals(last + 1, meter.ticks());
                assertTrue(now - changed >= 20, "after " + (now - changed));
                changed = now;
                last = meter.ticks();
            }
        }
        assertEquals(4, last);
    }
    @Test void oneSlowAnswerChangesNothing() {
        play(200, 2);
        int asked = DelayMeter.NOTHING;
        while (asked == DelayMeter.NOTHING) asked = meter.ask(now++);
        meter.heard(asked, now + 40);
        for (int i = 0; i < 40; i++) meter.tick(now++);
        assertEquals(2, meter.ticks());
    }
    @Test void onlyWhatWasAskedIsAnsweredAndOnce() {
        int asked = meter.ask(now);
        assertFalse(meter.heard(asked + 1, now));
        assertFalse(meter.heard(DelayMeter.NOTHING, now));
        assertTrue(meter.heard(asked, now));
        assertFalse(meter.heard(asked, now + 50));
        assertEquals(0, meter.trip());
    }
    @Test void itTellsWhenTheAnsweredOneWasAsked() {
        long asked = now;
        meter.heard(meter.ask(now), now + 3);
        assertEquals(asked, meter.answered());
    }
    @Test void whoeverNeverAnswersWaitsForNothingAndFillsNothing() {
        for (int i = 0; i < 10_000; i++) {
            meter.ask(now);
            meter.tick(now++);
        }
        assertEquals(0, meter.ticks());
        assertFalse(meter.heard(1, now), "forgotten long ago");
    }
}
