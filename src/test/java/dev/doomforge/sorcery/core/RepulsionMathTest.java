package dev.doomforge.sorcery.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class RepulsionMathTest {
    static final SorceryTuning T = SorceryTuning.defaults();

    @Test void pushesAwayHorizontallyAndUp() {
        Vec v = RepulsionMath.impulse(new Vec(3, 0, 4), new Vec(1, 0, 0), T);
        assertEquals(0.9, v.x(), 1e-9); assertEquals(0.4, v.y(), 1e-9); assertEquals(1.2, v.z(), 1e-9);
    }

    @Test void targetStraightAboveUsesFacing() {
        Vec v = RepulsionMath.impulse(new Vec(0, 2, 0), new Vec(0, 0.5, 1), T);
        assertEquals(0.0, v.x(), 1e-9); assertEquals(0.4, v.y(), 1e-9); assertEquals(1.5, v.z(), 1e-9);
    }

    @Test void noDirectionPushesUpOnly() {
        assertEquals(new Vec(0, 0.4, 0), RepulsionMath.impulse(Vec.ZERO, Vec.ZERO, T));
    }

    @Test void radiusIsInclusive() {
        assertTrue(RepulsionMath.inRange(new Vec(3, 0, 4), 5));
        assertFalse(RepulsionMath.inRange(new Vec(3, 0, 4.1), 5));
    }
}
