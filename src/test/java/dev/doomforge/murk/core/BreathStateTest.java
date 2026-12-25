package dev.doomforge.murk.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class BreathStateTest {
    private static final BreathTuning T = BreathTuning.defaults();

    @Test void lastsFiveMinutesAndThenHurtsOnceASecond() {
        BreathState s = BreathState.full(T);
        int ticks = 0;
        while (s.left() > 0) {
            assertFalse(s.tick(true, T));
            ticks++;
        }
        assertEquals(6000, ticks);
        int wounds = 0;
        for (int i = 0; i < 100; i++) {
            wounds += s.tick(true, T) ? 1 : 0;
        }
        assertEquals(5, wounds);
    }

    @Test void refillsInHalfAMinute() {
        BreathState s = new BreathState(0, 0);
        for (int i = 0; i < 599; i++) {
            assertFalse(s.tick(false, T));
        }
        assertFalse(s.isFull(T));
        s.tick(false, T);
        s.tick(false, T);
        assertTrue(s.isFull(T));
        assertEquals(T.maxTicks(), s.left());
    }

    @Test void aStepOutsideStopsTheWounds() {
        BreathState s = new BreathState(0, 19);
        assertFalse(s.tick(false, T));
        assertEquals(0, s.choking());
        assertTrue(s.left() > 0);
    }

    @Test void readsBrokenData() {
        assertEquals(0, new BreathState(Float.NaN, -3).left());
        BreathState tooMuch = new BreathState(1e9F, 0);
        tooMuch.tick(true, T);
        assertTrue(tooMuch.left() < T.maxTicks());
    }
}
