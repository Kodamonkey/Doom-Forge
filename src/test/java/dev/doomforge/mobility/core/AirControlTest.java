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
            {0.26, 0.005, -1, 0, 0.196}, {0.3, 0.1, -0.8, -0.6, 0.2}, {0.4, 0, -0.5, 0.1, 0.2},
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
        // Above the target: blends toward T * dir, so the speed along the motion falls, never rises.
        assertDir(0, 0.1, AirControl.steer(0, 0.4, 0, -1, 0.2, R));
        // Below the target: slows and then reverses.
        assertDir(0, -0.05, AirControl.steer(0, 0.1, 0, -1, 0.2, R));
    }

    @Test void brakingSlightlyOffOppositeDoesNotSwingSideways() {
        // Sprint-jump momentum a few degrees off the look axis, holding S: it must brake, not turn 90 degrees.
        double t = 0.196;
        for (double deg : new double[] {1, 3, 10, -3}) {
            double a = Math.toRadians(deg);
            double vx = 0.26 * Math.sin(a);
            double vz = 0.26 * Math.cos(a);
            Dir w = AirControl.steer(vx, vz, 0, -1, t, R);
            assertTrue(Math.abs(w.x()) <= Math.abs(vx) + t * R * 0.2, "sideways kick at " + deg + " deg: " + w);
            assertTrue(w.z() < vz * 0.5, "no braking at " + deg + " deg: " + w);
            assertTrue(len(w) <= Math.hypot(vx, vz) + 1e-12);
        }
    }

    @Test void brakingOverSeveralTicksStaysOnAxis() {
        // Same case with vanilla's air step in between, (v + a) * 0.91: the motion reverses along the
        // input instead of circling round at almost the same speed.
        double t = 0.196;
        double a = Math.toRadians(1);
        double vx = 0.26 * Math.sin(a);
        double vz = 0.26 * Math.cos(a);
        for (int tick = 0; tick < 5; tick++) {
            Dir w = AirControl.steer(vx, vz, 0, -1, t, R);
            assertTrue(Math.abs(w.x()) < 0.01, "tick " + tick + ": " + w);
            vx = w.x() * 0.91;
            vz = (w.z() - 0.0196) * 0.91;
        }
        assertTrue(vz < 0);
    }

    @Test void noJumpAtRightAngle() {
        // Just past 90 degrees the braking weight is near zero, so the result matches the pure turn.
        double eps = 1e-4;
        Dir before = AirControl.steer(0, 0.4, 1, eps, 0.2, R);
        Dir after = AirControl.steer(0, 0.4, 1, -eps, 0.2, R);
        assertEquals(before.x(), after.x(), 1e-3);
        assertEquals(before.z(), after.z(), 1e-3);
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
