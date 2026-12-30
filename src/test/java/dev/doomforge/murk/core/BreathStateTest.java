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

    // Holding it and blowing.

    private static int holds(BreathState s, boolean inside, BreathTuning t) {
        int ticks = 0;
        while (s.holding()) {
            assertFalse(s.tick(inside, t));
            ticks++;
        }
        return ticks;
    }

    @Test void aFullOneIsHeldForTwelveSeconds() {
        BreathState s = BreathState.full(T);
        assertTrue(s.hold(false, T));
        s.tick(false, T);
        assertEquals(5975, s.left());
        assertEquals(239, holds(s, false, T));
        assertEquals(0, s.left());
        assertFalse(s.hold(false, T));
    }

    @Test void itComesBackOnlyOnceItIsLetGo() {
        BreathState s = BreathState.full(T);
        s.hold(false, T);
        for (int i = 0; i < 40; i++) {
            s.tick(false, T);
        }
        s.letGo();
        assertEquals(5000, s.left());
        s.tick(false, T);
        assertEquals(5010, s.left());
    }

    @Test void inTheFogTheLastMinuteIsNotSpent() {
        BreathState s = BreathState.full(T);
        assertTrue(s.hold(true, T));
        assertEquals(192, holds(s, true, T));
        assertEquals(1200, s.left());
        assertFalse(s.hold(true, T));
        assertFalse(s.blow(true, T));
        assertEquals(1200, s.left());
        assertFalse(s.tick(true, T));
        assertEquals(1199, s.left());
    }

    @Test void walkingIntoTheFogWithLittleLeftLetsItGo() {
        BreathState s = new BreathState(700, 0);
        s.hold(false, T);
        assertFalse(s.tick(true, T));
        assertFalse(s.holding());
        assertEquals(699, s.left());
    }

    @Test void aBlowTakesAQuarter() {
        BreathState s = BreathState.full(T);
        for (int i = 3; i >= 0; i--) {
            assertTrue(s.blow(false, T));
            assertEquals(1500 * i, s.left());
        }
        assertFalse(s.blow(false, T));
        BreathState foggy = new BreathState(2700, 0);
        assertTrue(foggy.blow(true, T));
        assertEquals(1200, foggy.left());
        BreathState less = new BreathState(2699, 0);
        assertFalse(less.blow(true, T));
        assertEquals(2699, less.left());
    }

    @Test void blowingLetsItGo() {
        BreathState s = BreathState.full(T);
        s.hold(false, T);
        assertTrue(s.blow(false, T));
        assertFalse(s.holding());
        BreathState short_ = new BreathState(1000, 0);
        short_.hold(false, T);
        assertFalse(short_.blow(false, T));
        assertTrue(short_.holding());
    }

    @Test void nobodyDiesOfIt() {
        for (int max : new int[] {100, 300, 1200, 3600, 6000, 144000}) {
            BreathTuning t = new BreathTuning(max, 600, 20);
            for (boolean blows : new boolean[] {false, true}) {
                BreathState s = BreathState.full(t);
                for (int i = 0; i < max && s.left() > t.reserve() + 1; i++) {
                    if (blows) s.blow(true, t);
                    s.hold(true, t);
                    float before = s.left();
                    s.tick(true, t);
                    assertTrue(s.left() <= before - 1, "it never costs less than breathing");
                    assertTrue(s.left() >= t.reserve() - 1, max + " " + s.left());
                }
            }
        }
    }

    @Test void whatIsSpentHeldNeverEatsTheReserve() {
        BreathState s = BreathState.full(T);
        s.hold(false, T);
        s.spendHeld(20, false, T);
        assertEquals(5500, s.left());
        assertTrue(s.holding());
        BreathState foggy = new BreathState(1400, 0);
        foggy.hold(true, T);
        foggy.spendHeld(20, true, T);
        assertEquals(1200, foggy.left());
        assertFalse(foggy.holding());
        BreathState idle = BreathState.full(T);
        idle.spendHeld(20, false, T);
        assertTrue(idle.isFull(T));
    }

    @Test void theReserveIsAMinuteOrAThird() {
        assertEquals(1200, T.reserve());
        assertEquals(200, new BreathTuning(600, 600, 20).reserve());
    }
}
