package dev.doomforge.mobility.core;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

import static dev.doomforge.mobility.core.Flag.*;
import static dev.doomforge.mobility.core.TestFixtures.*;

class AirControlTest {
    static void assertDir(double x, double z, Dir d) {
        assertEquals(x, d.x(), 1e-4);
        assertEquals(z, d.z(), 1e-4);
    }

    @Test void steeringKeepsSpeed() {
        Dir v = AirControl.steer(0, 0.2, 0.015, 0, 0.35);
        assertEquals(0.2, Math.hypot(v.x(), v.z()), 1e-4); assertTrue(v.x() > 0);
    }
    @Test void brakingSlowsDown()   { assertDir(0, 0.185, AirControl.steer(0, 0.2, 0, -0.015, 0.35)); }
    @Test void neverStartsMotion()  { assertDir(0, 0, AirControl.steer(0, 0, 0.015, 0, 0.35)); }
    @Test void noHelpAboveCap()     { assertDir(0, 0.5, AirControl.steer(0, 0.5, 0.015, 0, 0.35)); }
    @Test void allowedOnlyAirborneWithInput() {
        assertTrue(AirControl.allowed(facts(15f, 0), T, false, true));
        assertFalse(AirControl.allowed(facts(15f, 0, GROUNDED), T, false, true));
        assertFalse(AirControl.allowed(facts(15f, 0, MOVEMENT_LOCKED), T, false, true));
        assertFalse(AirControl.allowed(facts(15f, 0), T, true, true));
        assertFalse(AirControl.allowed(facts(15f, 0), T, false, false));
        assertFalse(AirControl.allowed(facts(15f, 0), T.withRequireBattleMode(true), false, true));
    }
}
