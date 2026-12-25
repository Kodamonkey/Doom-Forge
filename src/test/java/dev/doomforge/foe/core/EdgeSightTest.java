package dev.doomforge.foe.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class EdgeSightTest {
    private static final double WIDE = 16.0 / 9;

    /** Yaw 0 looks towards +z, and -x is on the right. */
    @Test
    void seesWhatIsAhead() {
        assertTrue(EdgeSight.seen(0, 0, 5, 0, 0, 70, WIDE));
        assertFalse(EdgeSight.seen(0, 0, -5, 0, 0, 70, WIDE));
        assertTrue(EdgeSight.seen(-5, 0, 5, 0, 0, 70, WIDE));
        assertFalse(EdgeSight.seen(-5, 0, 2, 0, 0, 70, WIDE));
        assertTrue(EdgeSight.seen(-5, 0, 0, 90, 0, 70, WIDE));
    }

    @Test
    void lookingAtTheGroundLosesWhatIsAhead() {
        assertFalse(EdgeSight.seen(0, 0, 5, 0, 80, 70, WIDE));
        assertTrue(EdgeSight.seen(0, -5, 1, 0, 80, 70, WIDE));
        assertTrue(EdgeSight.seen(0, 5, 1, 0, -80, 70, WIDE));
    }

    @Test
    void bearingsGoClockwise() {
        assertEquals(0, EdgeSight.bearing(0, 5, 0), 1e-4);
        assertEquals(90, EdgeSight.bearing(-5, 0, 0), 1e-4);
        assertEquals(-90, EdgeSight.bearing(5, 0, 0), 1e-4);
        assertEquals(180, Math.abs(EdgeSight.bearing(0, -5, 0)), 1e-4);
        assertEquals(0, EdgeSight.bearing(-5, 0, 90), 1e-4);
    }
}
