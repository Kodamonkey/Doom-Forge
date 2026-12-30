package dev.doomforge.foe.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class NoiseTest {
    @Test void aStepIsLessThanABlow() {
        assertEquals(12, Noise.RUN.adds(0, false));
        assertEquals(55, Noise.STEEL.adds(0, false));
    }

    @Test void itFadesWithDistance() {
        assertEquals(55, Noise.STEEL.adds(8, false));
        assertEquals(41.25, Noise.STEEL.adds(12, false), 1e-9);
        assertEquals(27.5, Noise.STEEL.adds(16, false), 1e-9);
        assertEquals(0, Noise.STEEL.adds(16.1, false));
    }

    @Test void aWallTakesPartOfIt() {
        assertEquals(12, Noise.WALK.adds(1.5, true));
        assertTrue(Noise.WALK.adds(3, true) > 0);
        assertEquals(0, Noise.WALK.adds(3.1, true));
        assertTrue(Noise.WALK.wallMatters(2));
        assertTrue(!Noise.WALK.wallMatters(1.5), "full either way");
        assertTrue(!Noise.WALK.wallMatters(5.1), "nothing either way");
    }

    @Test void falls() {
        assertEquals(null, Noise.landing(20, true, false));
        assertEquals(null, Noise.landing(1, false, true));
        assertEquals(Noise.WALK, Noise.landing(1, false, false));
        assertEquals(Noise.WALK, Noise.landing(3, false, false));
        assertEquals(Noise.FALL, Noise.landing(3.1, false, true));
    }

    @Test void radii() {
        assertEquals(2, Noise.CLIMB.radius());
        assertEquals(3, Noise.LOW_MOVE.radius());
        assertEquals(5, Noise.WALK.radius());
        assertEquals(6, Noise.DASH.radius());
        assertEquals(8, Noise.ARROW.radius());
        assertEquals(10, Noise.RUN.radius());
        assertEquals(12, Noise.BOLT.radius());
        assertEquals(14, Noise.SHOUT.radius());
        assertEquals(16, Noise.STEEL.radius());
        assertEquals(32, Noise.EXPLOSION.radius());
    }

    @Test void theHeldBreathTakesTheNoiseOfTheFeet() {
        assertTrue(Noise.WALK.hushed(0));
        assertTrue(Noise.RUN.hushed(0));
        assertTrue(Noise.AIR_JUMP.hushed(0));
        assertTrue(Noise.FALL.hushed(8));
        assertTrue(!Noise.FALL.hushed(8.1));
        for (Noise other : Noise.values()) {
            if (other != Noise.WALK && other != Noise.RUN && other != Noise.AIR_JUMP && other != Noise.FALL) {
                assertTrue(!other.hushed(0), other.name());
            }
        }
    }
}
