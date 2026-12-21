package dev.doomforge.sorcery.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class VecTest {
    @Test void normalizesAndGuards() {
        assertEquals(new Vec(0, 0, 1), new Vec(0, 0, 3).normalized());
        assertEquals(Vec.ZERO, Vec.ZERO.normalized());
        assertEquals(Vec.ZERO, new Vec(Double.NaN, 1, 0).normalized());
        assertFalse(new Vec(Double.POSITIVE_INFINITY, 0, 0).isFinite());
    }
}
