package dev.doomforge.foe.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.foe.core.BlowShape.Spot;
import org.junit.jupiter.api.Test;

class BlowShapeTest {
    private static final double TALL = 1.95;

    private static Spot at(double ahead, double aside) { return new Spot(ahead, aside, 0, 1.8, 0.3); }

    @Test
    void aConeReachesAheadAndNotBehind() {
        BlowShape cone = BlowShape.cone(1.5, 90);
        assertTrue(cone.catches(at(1.4, 0), TALL));
        assertFalse(cone.catches(at(1.6, 0), TALL));
        assertFalse(cone.catches(at(-1, 0), TALL));
    }

    @Test
    void itsSidesAreAtHalfItsDegrees() {
        BlowShape cone = BlowShape.cone(2, 90);
        assertTrue(cone.catches(at(1, 0.98), TALL));
        assertFalse(cone.catches(at(1, 1.05), TALL));
        assertTrue(cone.catches(at(1, -0.98), TALL));
    }

    @Test
    void whoeverIsOnTopOfItIsHit() {
        assertTrue(BlowShape.cone(1.5, 90).catches(at(-0.1, 0), TALL));
    }

    @Test
    void allAroundReachesBehind() { assertTrue(BlowShape.around(2).catches(at(-1.5, 0.5), TALL)); }

    @Test
    void aWideTargetIsReachedFromFurther() {
        assertTrue(BlowShape.cone(1.5, 90).catches(new Spot(1.8, 0, 0, 2, 0.7), TALL));
    }

    @Test
    void aLineIsNarrowAndLong() {
        BlowShape line = BlowShape.line(6, 1);
        assertTrue(line.catches(at(5.5, 0.7), TALL));
        assertFalse(line.catches(at(5.5, 0.9), TALL));
        assertFalse(line.catches(at(6.2, 0), TALL));
        assertFalse(line.catches(at(-0.5, 0), TALL));
    }

    @Test
    void heightCounts() {
        BlowShape cone = BlowShape.cone(2, 90);
        assertFalse(cone.catches(new Spot(1, 0, 2, 1.8, 0.3), TALL));
        assertFalse(cone.catches(new Spot(1, 0, -1.8, 1.8, 0.3), TALL));
        assertTrue(cone.catches(new Spot(1, 0, 1.2, 1.8, 0.3), TALL));
    }

    /** What it misses only because they are low, and not what would have missed them anyway. */
    @Test
    void itIsKnownWhomItGoesOver() {
        BlowShape high = BlowShape.cone(2, 120).above(1.2);
        assertTrue(high.goesOver(new Spot(1, 0, 0, 0.6, 0.3), TALL, 1.8));
        assertFalse(high.goesOver(new Spot(1, 0, 0, 1.8, 0.3), TALL, 1.8));
        assertFalse(high.goesOver(new Spot(5, 0, 0, 0.6, 0.3), TALL, 1.8));
        assertFalse(BlowShape.cone(2, 120).goesOver(new Spot(1, 0, 0, 0.6, 0.3), TALL, 1.8));
        assertFalse(BlowShape.cone(2, 120).goesOver(new Spot(5, 0, 0, 0.6, 0.3), TALL, 1.8));
    }

    @Test
    void aLowOneCanBeJumpedOver() {
        BlowShape low = BlowShape.line(6, 1.6).upTo(0.6);
        assertTrue(low.catches(new Spot(3, 0, 0.4, 1.8, 0.3), TALL));
        assertFalse(low.catches(new Spot(3, 0, 0.8, 1.8, 0.3), TALL));
    }

    /** Measure 12, as far as the shape decides it: who rolls is 0.6 tall, who crouches 1.5. */
    @Test
    void aHighSweepPassesOverWhoeverRolls() {
        BlowShape high = BlowShape.cone(2, 120).above(1.2);
        assertFalse(high.catches(new Spot(1, 0, 0, 0.6, 0.3), TALL));
        assertFalse(high.catches(new Spot(1, 0, 0, 1.2, 0.3), TALL));
        assertTrue(high.catches(new Spot(1, 0, 0, 1.5, 0.3), TALL));
        assertTrue(high.catches(new Spot(1, 0, 0, 1.8, 0.3), TALL));
        assertTrue(high.catches(new Spot(1, 0, 1.0, 1.8, 0.3), TALL));
        assertTrue(BlowShape.cone(2, 120).catches(new Spot(1, 0, 0, 0.6, 0.3), TALL));
    }

    @Test
    void itsLimitsAreKeptTogether() {
        BlowShape band = BlowShape.cone(2, 120).above(1.2).upTo(1.6);
        assertEquals(band, BlowShape.cone(2, 120).upTo(1.6).above(1.2));
        assertEquals(1.2, band.from());
        assertEquals(new BlowShape(BlowShape.Kind.CONE, 3, 120, 1.6, 1.2), band.withReach(3));
        assertEquals(0, BlowShape.cone(2, 120).from());
    }

    @Test
    void aLeapComesDownWhereItAimed() {
        Lunge leap = new Lunge(0.8, 0.4);
        assertTrue(leap.leaps());
        assertEquals(3 / 4.7, leap.leapSpeed(3), 1e-9);
        assertEquals(0.8, leap.leapSpeed(9), 1e-9);
        assertEquals(0.3, leap.leapSpeed(0.5), 1e-9);
        assertTrue(new Lunge(0.6, 0).charges());
        assertFalse(Lunge.NONE.charges() || Lunge.NONE.leaps());
    }
}
