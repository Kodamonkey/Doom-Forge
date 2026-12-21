package dev.doomforge.sorcery.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.EnumSet;
import org.junit.jupiter.api.Test;

class BoltMathTest {
    static final SorceryTuning T = SorceryTuning.defaults();

    @Test void costAndDamageScaleWithCharge() {
        assertEquals(15f, BoltMath.cost(0, T), 1e-4);
        assertEquals(25f, BoltMath.cost(10, T), 1e-4);
        assertEquals(35f, BoltMath.cost(20, T), 1e-4);
        assertEquals(35f, BoltMath.cost(30, T), 1e-4);
        assertEquals(5f, BoltMath.damage(0, T), 1e-4);
        assertEquals(8.5f, BoltMath.damage(10, T), 1e-4);
        assertEquals(12f, BoltMath.damage(20, T), 1e-4);
    }

    @Test void effectiveChargeClampsGarbage() {
        assertEquals(12, BoltMath.effectiveCharge(20, 100L, 110L, T));   // 10 real ticks + 2 slack
        assertEquals(0, BoltMath.effectiveCharge(20, -1L, 110L, T));     // never started charging
        assertEquals(0, BoltMath.effectiveCharge(-5, 100L, 110L, T));
        assertEquals(20, BoltMath.effectiveCharge(1000, 0L, 1000L, T));
    }

    @Test void holdingPastThreeSecondsCancels() {
        assertFalse(BoltMath.cancelled(60, T));
        assertTrue(BoltMath.cancelled(61, T));
    }
}
