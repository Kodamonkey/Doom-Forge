package dev.doomforge.sorcery.core;

import static org.junit.jupiter.api.Assertions.*;

import dev.doomforge.sorcery.core.ConvergenceMath.Phase;
import org.junit.jupiter.api.Test;

class ConvergenceMathTest {
    static final ConvergenceTuning T = SorceryTuning.defaults().convergence();

    @Test void lightsComeOneAfterTheOtherAndThenFuse() {
        assertEquals(Phase.FIRST_LIGHT, ConvergenceMath.phase(0, T));
        assertEquals(Phase.FIRST_LIGHT, ConvergenceMath.phase(9, T));
        assertEquals(Phase.SECOND_LIGHT, ConvergenceMath.phase(10, T));
        assertEquals(Phase.SECOND_LIGHT, ConvergenceMath.phase(19, T));
        assertEquals(Phase.FUSED, ConvergenceMath.phase(20, T));
        assertEquals(Phase.FUSED, ConvergenceMath.phase(500, T));
    }
    @Test void growsFromFusedToFull() {
        assertEquals(0f, ConvergenceMath.power(0, T));
        assertEquals(0f, ConvergenceMath.power(20, T));
        assertEquals(0.5f, ConvergenceMath.power(30, T), 1e-6);
        assertEquals(1f, ConvergenceMath.power(40, T));
        assertEquals(1f, ConvergenceMath.power(90, T));
    }
    @Test void damageGrowsWithPower() {
        assertEquals(T.minDamage(), ConvergenceMath.damage(20, T), 1e-6);
        assertEquals(T.maxDamage(), ConvergenceMath.damage(40, T), 1e-6);
    }
    @Test void equalFuseAndFullIsFullAtOnce() {
        ConvergenceTuning odd = new ConvergenceTuning(80, 20, 20, 100, 400, 30, 40, 1.2, 48, false);
        assertEquals(1f, ConvergenceMath.power(20, odd));
        assertEquals(0f, ConvergenceMath.power(19, odd));
    }
    @Test void heldTicksAreCappedByRealTime() {
        assertEquals(25, ConvergenceMath.effectiveHeld(25, 1000, 1030, 2, T));
        assertEquals(12, ConvergenceMath.effectiveHeld(40, 1000, 1010, 2, T));
        assertEquals(0, ConvergenceMath.effectiveHeld(40, -1, 1010, 2, T));
        assertEquals(0, ConvergenceMath.effectiveHeld(-7, 1000, 1010, 2, T));
        assertEquals(20, ConvergenceMath.effectiveHeld(20, 1000, 1018, 2, T));
    }
    @Test void aHoldTooOldCountsAsNone() {
        assertEquals(100, ConvergenceMath.effectiveHeld(100, 1000, 1000 + 100 + 10, 2, T));
        assertEquals(0, ConvergenceMath.effectiveHeld(100, 1000, 1000 + 100 + ConvergenceMath.LATE_TICKS + 1, 2, T));
    }
    @Test void theSphereGrowsInFlight() {
        assertEquals(ConvergenceMath.START_RADIUS, ConvergenceMath.radius(0, 1), 1e-6);
        assertTrue(ConvergenceMath.radius(5, 1) > ConvergenceMath.radius(2, 1));
        assertEquals(1.6f, ConvergenceMath.radius(200, 1), 1e-6);
        assertTrue(ConvergenceMath.radius(200, 0) < ConvergenceMath.radius(200, 1));
        assertTrue(ConvergenceMath.radius(200, 0) > ConvergenceMath.START_RADIUS);
    }
}
