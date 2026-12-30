package dev.doomforge.combat.core;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class StreakStateTest {
    static final CriticalTuning T = CriticalTuning.defaults();
    final StreakState s = new StreakState();

    @Test void threeHitsChargeIt() {
        s.connect(100, T); s.connect(108, T);
        assertFalse(s.charged(T));
        s.connect(116, T);
        assertTrue(s.charged(T)); assertEquals(3, s.hits());
    }
    @Test void itNeverGoesPastFull() {
        for (int i = 0; i < 9; i++) s.connect(100 + i, T);
        assertEquals(3, s.hits());
    }
    @Test void aParryChargesItAtOnceAndStartsTheClockOver() {
        s.connect(100, T); s.charge(139, T); s.tick(179, T);
        assertTrue(s.charged(T));
        s.tick(180, T);
        assertEquals(0, s.hits());
    }
    @Test void twoSecondsWithoutConnectingLoseIt() {
        s.connect(100, T); s.tick(140, T);
        assertEquals(1, s.hits());
        s.tick(141, T);
        assertEquals(0, s.hits());
    }

    @Test void aPerfectLandingRollStartsTheClockOverAndNoMore() {
        s.keep(100);
        assertEquals(0, s.hits());
        s.connect(100, T); s.keep(140); s.tick(180, T);
        assertEquals(1, s.hits());
        s.tick(181, T);
        assertEquals(0, s.hits());
    }
}
