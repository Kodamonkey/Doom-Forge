package dev.doomforge.foe.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class WaveRingTest {
    private static final WaveRing RING = new WaveRing(5, 0.5);

    @Test
    void reachesItsEdgeAndStops() {
        assertEquals(0.5, RING.radius(1));
        assertEquals(5, RING.radius(10));
        assertEquals(5, RING.radius(40));
        assertFalse(RING.over(10));
        assertTrue(RING.over(11));
    }

    @Test
    void touchesWhoeverItsFrontCrosses() {
        assertTrue(RING.touches(6, 3, 0.3, 0));
        assertFalse(RING.touches(3, 3, 0.3, 0), "it has not arrived");
        assertFalse(RING.touches(9, 3, 0.3, 0), "it has gone by");
    }

    @Test
    void everyoneInsideIsCrossedOnSomeTick() {
        for (double distance = 0; distance <= 5; distance += 0.05) {
            boolean touched = false;
            for (int tick = 1; !RING.over(tick); tick++) {
                touched |= RING.touches(tick, distance, 0.3, 0);
            }
            assertTrue(touched, "at " + distance);
        }
    }

    @Test
    void aJumpGoesOverIt() {
        assertTrue(RING.touches(6, 3, 0.3, 0.4));
        assertFalse(RING.touches(6, 3, 0.3, 0.8));
        assertTrue(RING.touches(6, 3, 0.3, -1), "one step down the slope");
        assertFalse(RING.touches(6, 3, 0.3, -3), "in the cellar");
    }
}
