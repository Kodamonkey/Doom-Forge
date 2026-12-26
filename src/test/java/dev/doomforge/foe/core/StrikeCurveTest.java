package dev.doomforge.foe.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class StrikeCurveTest {
    @Test
    void theBodyRisesHoldsAndFalls() {
        assertEquals(0, StrikeCurve.raised(0, 14), 1e-6);
        assertTrue(StrikeCurve.raised(3, 14) > 0.5f);
        assertTrue(StrikeCurve.raised(8, 14) >= 1f);
        assertTrue(StrikeCurve.raised(12, 14) > StrikeCurve.raised(8, 14));
        assertEquals(0, StrikeCurve.raised(16, 14), 1e-6);
    }

    @Test
    void itIsInTheMiddleOfTheSwingWhenItLands() {
        for (int windup : new int[] {9, 14, 22}) {
            assertEquals(0.5f, StrikeCurve.struck(windup, windup, 1, 12), 0.01f);
            assertEquals(1f, StrikeCurve.struck(windup + 2, windup, 1, 12), 0.01f);
        }
    }

    @Test
    void itComesBackByTheEndOfTheRest() {
        assertEquals(0, StrikeCurve.struck(14 + 16, 14, 1, 16), 1e-6);
        assertTrue(StrikeCurve.struck(14 + 5, 14, 1, 16) > 0.95f);
    }

    @Test
    void aChainKeepsTheBodyWhereTheBlowLeftIt() {
        assertEquals(1, StrikeCurve.struck(12, 10, 1, 0), 0.01f);
    }

    @Test
    void aStaggeredBodyGivesWayAndStandsUp() {
        assertEquals(0, StrikeCurve.slumped(0, 30), 1e-6);
        assertEquals(1, StrikeCurve.slumped(3, 30), 1e-6);
        assertEquals(1, StrikeCurve.slumped(24, 30), 1e-6);
        assertEquals(0, StrikeCurve.slumped(30, 30), 1e-6);
        assertTrue(StrikeCurve.slumped(5, 10) > 0.8f);
    }

    @Test
    void neverOutOfRange() {
        for (int windup = 1; windup < 30; windup++) {
            for (float t = 0; t < 80; t += 0.25f) {
                float sum = StrikeCurve.raised(t, windup) + StrikeCurve.struck(t, windup, 3, 10);
                assertTrue(sum >= 0 && sum <= 1.1f, windup + " " + t + " " + sum);
            }
        }
    }

    @Test
    void theLegsOpenWhileItStepsAndCloseAfterwards() {
        assertEquals(0, StrikeCurve.stride(7, 11));
        assertEquals(1, StrikeCurve.stride(9, 11));
        assertEquals(1, StrikeCurve.stride(11, 11));
        assertEquals(0, StrikeCurve.stride(14, 11));
    }
}
