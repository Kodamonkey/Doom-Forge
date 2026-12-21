package dev.doomforge.mobility.core;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

import static dev.doomforge.mobility.core.Flag.*;
import static dev.doomforge.mobility.core.TestFixtures.*;

class GroundMotionTest {
    static final float WALK = 0.1F;
    static final float SPRINT = 0.13F;
    static final double F = GroundMotion.drag(GroundMotion.DEFAULT_FRICTION);

    /** Vanilla's acceleration for a forward impulse of 1, facing +Z. */
    static Dir forward(float speed) {
        return GroundMotion.inputVector(0, 0, 0.98, GroundMotion.acceleration(speed, GroundMotion.DEFAULT_FRICTION), 0, 1);
    }

    static boolean ok(MobilityFacts facts, boolean dash, boolean hurt, boolean stuck, float friction, float speedFactor) {
        return GroundMotion.allowed(facts, dash, hurt, stuck, false, friction, speedFactor);
    }

    @Test void steadyStateIsFixedPointOfVanillaFriction() {
        Dir a = new Dir(0.03, 0.09);
        Dir v = GroundMotion.steadyState(a, F);
        assertEquals(v.x(), (v.x() + a.x()) * F, 1e-12);
        assertEquals(v.z(), (v.z() + a.z()) * F, 1e-12);
    }

    @Test void instantStartReachesSteadyStateInOneCall() {
        Dir a = forward(WALK);
        Dir v = GroundMotion.respond(0, 0, a, WALK).orElseThrow();
        Dir steady = GroundMotion.steadyState(a, F);
        assertEquals(steady.x(), v.x(), 1e-12);
        assertEquals(steady.z(), v.z(), 1e-12);
        // This tick moves at vanilla's top walking speed (about 4.317 m/s).
        assertEquals(0.21585, Math.hypot(v.x() + a.x(), v.z() + a.z()), 1e-4);
        assertEquals(GroundMotion.topSpeed(Math.hypot(a.x(), a.z()), F), Math.hypot(v.x() + a.x(), v.z() + a.z()), 1e-12);
    }

    @Test void sprintTopSpeedIsVanilla() {
        Dir a = forward(SPRINT);
        Dir v = GroundMotion.respond(0, 0, a, SPRINT).orElseThrow();
        assertEquals(0.2806, Math.hypot(v.x() + a.x(), v.z() + a.z()), 1e-4);
    }

    @Test void upwardLaunchIsLeftAlone() {
        // A mostly vertical wind charge with a small horizontal push, while still on the ground.
        assertTrue(GroundMotion.respond(0.05, 0.6, 0.02, forward(WALK), WALK).isEmpty());
        assertTrue(GroundMotion.respond(0.05, 0.6, 0.02, Dir.ZERO, WALK).isEmpty());
        // Ordinary ground contact (gravity after the last move) still responds.
        assertTrue(GroundMotion.respond(0, -0.0784, 0, forward(WALK), WALK).isPresent());
        assertTrue(GroundMotion.respond(0.1, -0.0784, 0, Dir.ZERO, WALK).orElseThrow().isZero());
    }

    @Test void instantStop() {
        Dir v = GroundMotion.respond(0.11, -0.05, Dir.ZERO, WALK).orElseThrow();
        assertTrue(v.isZero());
    }

    @Test void fastExternalVelocityIsLeftAlone() {
        // A wind charge, an explosion or the exit of a dash.
        assertTrue(GroundMotion.respond(0.5, 0, forward(WALK), WALK).isEmpty());
        assertTrue(GroundMotion.respond(0, 0.25, Dir.ZERO, SPRINT).isEmpty());
        // Ordinary sprinting momentum is not external.
        Dir steadySprint = GroundMotion.steadyState(forward(SPRINT), F);
        assertTrue(GroundMotion.respond(steadySprint.x(), steadySprint.z(), Dir.ZERO, SPRINT).isPresent());
    }

    @Test void knockbackIsLeftAlone() {
        assertTrue(ok(facts(15f, 0, GROUNDED), false, false, false, 0.6F, 1.0F));
        assertFalse(ok(facts(15f, 0, GROUNDED), false, true, false, 0.6F, 1.0F));
    }

    @Test void slipperyOrSlowBlocksAreLeftAlone() {
        assertFalse(ok(facts(15f, 0, GROUNDED), false, false, false, 0.98F, 1.0F), "ice");
        assertFalse(ok(facts(15f, 0, GROUNDED), false, false, false, 0.8F, 1.0F), "slime");
        assertFalse(ok(facts(15f, 0, GROUNDED), false, false, false, 0.6F, 0.4F), "soul sand, honey");
        assertFalse(ok(facts(15f, 0, GROUNDED), false, false, true, 0.6F, 1.0F), "cobweb, berry bush");
        assertFalse(GroundMotion.allowed(facts(15f, 0, GROUNDED), false, false, false, true, 0.6F, 1.0F), "no friction");
    }

    @Test void onlyOnPlainGroundWithoutDashOrLock() {
        assertFalse(ok(facts(15f, 0), false, false, false, 0.6F, 1.0F), "airborne");
        assertFalse(ok(facts(15f, 0, GROUNDED), true, false, false, 0.6F, 1.0F), "dash");
        for (Flag flag : new Flag[] {IN_FLUID, CLIMBING, RIDING, FLYING, GLIDING, SPECTATOR, MOVEMENT_LOCKED}) {
            assertFalse(ok(facts(15f, 0, GROUNDED, flag), false, false, false, 0.6F, 1.0F), flag.name());
        }
    }

    @Test void inputVectorMatchesVanilla() {
        // Diagonal input is normalised, so it is not faster than straight input.
        Dir d = GroundMotion.inputVector(0.98, 0, 0.98, 0.1, 0, 1);
        assertEquals(0.1, Math.hypot(d.x(), d.z()), 1e-12);
        // Partial input (sneaking: 0.3) is not normalised.
        Dir s = GroundMotion.inputVector(0, 0, 0.3 * 0.98, 0.1, 0, 1);
        assertEquals(0.0294, s.z(), 1e-12);
        // Yaw 90 (sin 1, cos 0) faces -X; strafe left (+) then points to -Z.
        Dir w = GroundMotion.inputVector(0, 0, 1, 0.1, 1, 0);
        assertEquals(-0.1, w.x(), 1e-12);
        assertEquals(0, w.z(), 1e-12);
        Dir l = GroundMotion.inputVector(1, 0, 0, 0.1, 1, 0);
        assertEquals(0, l.x(), 1e-12);
        assertEquals(0.1, l.z(), 1e-12);
        assertTrue(GroundMotion.inputVector(0, 0, 0, 0.1, 0, 1).isZero());
    }

    @Test void vanillaConstants() {
        assertEquals(0.54600006F, GroundMotion.drag(0.6F));
        assertEquals(0.1F, GroundMotion.acceleration(0.1F, 0.6F), 1e-6);
    }
}
