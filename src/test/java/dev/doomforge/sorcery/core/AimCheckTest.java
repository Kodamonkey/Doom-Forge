package dev.doomforge.sorcery.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class AimCheckTest {
    static final Vec EAST = new Vec(1, 0, 0);

    @Test void acceptsClientAimInsideTolerance() {
        Vec aim = new Vec(Math.cos(Math.toRadians(50)), 0, Math.sin(Math.toRadians(50)));
        assertEquals(aim.x(), AimCheck.resolve(aim.scale(5), EAST, 60).x(), 1e-9);
    }

    @Test void fallsBackOutsideTolerance() {
        assertEquals(EAST, AimCheck.resolve(new Vec(0, 0, 1), EAST, 60));
    }

    @Test void nonFiniteFallsBackToServerLook() {
        assertEquals(EAST, AimCheck.resolve(new Vec(Double.NaN, 0, 0), EAST, 60));
        assertEquals(EAST, AimCheck.resolve(Vec.ZERO, EAST, 60));
        assertEquals(EAST, AimCheck.resolve(new Vec(Double.POSITIVE_INFINITY, 0, 0), EAST, 180));
    }
}
