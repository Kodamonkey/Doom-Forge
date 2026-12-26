package dev.doomforge.mobility.core;

import static org.junit.jupiter.api.Assertions.*;

import dev.doomforge.foe.core.BlowShape;
import dev.doomforge.foe.core.BlowShape.Spot;
import org.junit.jupiter.api.Test;

class PerfectStepTest {
    private static final BlowShape CUT = BlowShape.cone(3, 120);
    private static final Spot IN_FRONT = new Spot(2, 0, 0, 1.8, 0.3), FAR = new Spot(5, 0, 0, 1.8, 0.3);

    private static boolean perfect(long start, long contact, Spot from) {
        return PerfectStep.dodged(start, contact, CUT, from, 1.95);
    }

    /** Measure 11: the dash that begins 0 to 3 ticks before the contact. */
    @Test void upToThreeTicksBeforeTheContact() {
        for (int t = 0; t <= 3; t++) assertTrue(perfect(100, 100 + t, IN_FRONT), "tick " + t);
        assertFalse(perfect(100, 104, IN_FRONT));
        assertFalse(perfect(101, 100, IN_FRONT));
    }
    @Test void farFromTheBlowThereWasNothingToDodge() { assertFalse(perfect(100, 101, FAR)); }
    @Test void withoutADashThereIsNone() { assertFalse(perfect(Long.MIN_VALUE, 100, IN_FRONT)); }

    @Test void goingForTheAttackerIsGoingAtMostHalfAQuarterTurnAway() {
        assertTrue(PerfectStep.towards(new Dir(0, 1), 0, 3));
        assertTrue(PerfectStep.towards(new Dir(0, 1), 2.9, 3));
        assertFalse(PerfectStep.towards(new Dir(0, 1), 3.1, 3));
        assertFalse(PerfectStep.towards(new Dir(0, -1), 0, 3));
        assertFalse(PerfectStep.towards(Dir.ZERO, 0, 3));
    }
}
