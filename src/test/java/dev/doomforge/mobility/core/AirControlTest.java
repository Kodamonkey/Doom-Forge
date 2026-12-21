package dev.doomforge.mobility.core;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

import static dev.doomforge.mobility.core.Flag.*;
import static dev.doomforge.mobility.core.TestFixtures.*;

class AirControlTest {
    static final double R = 0.5;

    static void assertDir(double x, double z, Dir d) {
        assertEquals(x, d.x(), 1e-4);
        assertEquals(z, d.z(), 1e-4);
    }

    static double len(Dir d) {
        return Math.hypot(d.x(), d.z());
    }

    @Test void risesTowardTarget() {
        Dir v = AirControl.steer(0, 0, 0, 1, 0.2, R);
        assertDir(0, 0.1, v);
        v = AirControl.steer(v.x(), v.z(), 0, 1, 0.2, R);
        assertDir(0, 0.15, v);
    }

    @Test void neverExceedsMaxOfSpeedAndTarget() {
        double[][] cases = {
            {0, 0, 1, 0, 0.2}, {0.1, 0, 0, 1, 0.2}, {-0.15, 0.05, 1, 0, 0.2},
            {0.19, 0, 0, -1, 0.2}, {0.3, 0.1, -0.6, 0.8, 0.2}, {0.05, 0.05, 0.6, 0.8, 0.28},
        };
        for (double[] c : cases) {
            for (double r : new double[] {0.1, 0.5, 1.0}) {
                Dir w = AirControl.steer(c[0], c[1], c[2], c[3], c[4], r);
                assertTrue(len(w) <= Math.max(Math.hypot(c[0], c[1]), c[4]) + 1e-12);
            }
        }
    }

    @Test void aboveTargetNeverAddsSpeed() {
        // Momentum from a sprint-jump or a dash exit, input along it: kept, not raised.
        assertDir(0, 0.5, AirControl.steer(0, 0.5, 0, 1, 0.2, R));
    }

    @Test void turningKeepsSpeed() {
        Dir v = AirControl.steer(0, 0.4, 1, 0, 0.2, R);
        assertEquals(0.4, len(v), 1e-9);
        assertTrue(v.x() > 0);
        // A slow turn from below the target keeps the old behaviour: steering is allowed.
        Dir slow = AirControl.steer(0, 0.2, 1, 0, 0.2, R);
        assertTrue(slow.x() > 0);
    }

    @Test void brakingWithOppositeInput() {
        // Above the target: speed falls toward it, direction kept.
        assertDir(0, 0.3, AirControl.steer(0, 0.4, 0, -1, 0.2, R));
        // Below the target: slows and then reverses.
        assertDir(0, -0.05, AirControl.steer(0, 0.1, 0, -1, 0.2, R));
    }

    @Test void responsivenessZeroGivesNoChange() {
        assertDir(0.1, 0.05, AirControl.steer(0.1, 0.05, 1, 0, 0.2, 0));
        assertDir(0, 0.4, AirControl.steer(0, 0.4, 0, -1, 0.2, 0));
    }

    @Test void noDirectionGivesNoChange() {
        assertDir(0.1, 0.05, AirControl.steer(0.1, 0.05, 0, 0, 0.2, R));
    }

    @Test void targetIsGroundTopSpeedLessAirAcceleration() {
        double walkAccel = 0.98 * GroundMotion.acceleration(0.1F, GroundMotion.DEFAULT_FRICTION);
        assertEquals(0.21585 - 0.0196, AirControl.targetSpeed(walkAccel, 0.0196), 1e-4);
        assertEquals(0, AirControl.targetSpeed(0, 0.02));
    }

    @Test void allowedOnlyAirborneWithInput() {
        assertTrue(AirControl.allowed(facts(15f, 0), T, false, true));
        assertFalse(AirControl.allowed(facts(15f, 0, GROUNDED), T, false, true));
        assertFalse(AirControl.allowed(facts(15f, 0, MOVEMENT_LOCKED), T, false, true));
        assertFalse(AirControl.allowed(facts(15f, 0), T, true, true));
        assertFalse(AirControl.allowed(facts(15f, 0), T, false, false));
        assertFalse(AirControl.allowed(facts(15f, 0), T.withRequireBattleMode(true), false, true));
    }
}
