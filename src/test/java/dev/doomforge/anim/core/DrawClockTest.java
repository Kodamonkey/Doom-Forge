package dev.doomforge.anim.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class DrawClockTest {
    private final DrawClock clock = new DrawClock();

    @Test void withoutImpactsItIsNeverLate() {
        assertEquals(0, clock.delay(0));
        assertEquals(0, clock.delay(1e9));
    }

    @Test void anImpactSlowsItToATenthAndItHurriesAfterwards() {
        clock.hold(100, 2);
        assertEquals(0, clock.delay(100));
        assertEquals(0.9, clock.delay(101), 1e-4);
        assertEquals(1.8, clock.delay(102), 1e-4);
        assertEquals(1.3, clock.delay(103), 1e-4);
        assertEquals(0, clock.delay(200));
    }

    @ParameterizedTest @CsvSource({"0.5,1.4", "1,2.8", "1.5,4.2", "2,5.6", "3,8.4", "4,11.2"})
    void isOnTimeAgainAfterAlmostThreeTimesThePause(float pause, double back) {
        clock.hold(0, pause);
        assertTrue(clock.delay(back - 0.1) > 0);
        assertEquals(0, clock.delay(back + 0.001), 1e-4);
    }

    @Test void whatItShowsNeverGoesBack() {
        clock.hold(10, 3);
        for (double now = 9; now < 25; now += 0.05) {
            assertTrue(now + 0.05 - clock.delay(now + 0.05) > now - clock.delay(now), "at " + now);
        }
    }

    @Test void oneBlowThatTouchesFiveStopsItOnceAndTheLongestPauseCounts() {
        clock.hold(100, 1);
        clock.hold(100, 3);
        clock.hold(100, 1);
        assertEquals(2.7, clock.delay(103), 1e-4);
    }

    @Test void anotherImpactGoesOnFromWhereItWas() {
        clock.hold(100, 2);
        clock.hold(103, 1);
        assertEquals(1.3, clock.delay(103), 1e-4);
        assertEquals(2.2, clock.delay(104), 1e-4);
        assertEquals(0, clock.delay(109), 1e-4);
    }

    /** Whoever follows a little behind, like the second dagger, still looks at the time before the impact. */
    @Test void beforeTheImpactNothingHasHappenedYet() {
        clock.hold(100, 2);
        assertEquals(0, clock.delay(99.25));
    }

    @Test void clearedItIsOnTime() {
        clock.hold(100, 2);
        clock.clear();
        assertEquals(0, clock.delay(101));
    }
}
