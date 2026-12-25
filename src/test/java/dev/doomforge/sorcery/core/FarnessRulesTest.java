package dev.doomforge.sorcery.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class FarnessRulesTest {
    static final double R = 3.5;
    static final Box BODY = new Box(new Vec(-0.3, 0, -0.3), new Vec(0.3, 1.8, 0.3));

    @Test void slowsMoreTheCloserItIs() {
        assertEquals(1, FarnessRules.slowdown(R, R));
        assertEquals(1, FarnessRules.slowdown(50, R));
        assertEquals(0, FarnessRules.slowdown(FarnessRules.hold(R), R));
        assertEquals(0, FarnessRules.slowdown(0, R));
        double before = 1;
        for (double d = R; d >= FarnessRules.hold(R); d -= 0.1) {
            double now = FarnessRules.slowdown(d, R);
            assertTrue(now <= before, "at " + d);
            before = now;
        }
    }
    @Test void startsSlowingWithoutAJolt() {
        assertTrue(FarnessRules.slowdown(R - 0.1, R) > 0.98);
    }
    @Test void aTinyRadiusStillHoldsInsideIt() {
        assertTrue(FarnessRules.hold(1) < 1 && FarnessRules.hold(1) > 0);
    }

    @ParameterizedTest
    @ValueSource(doubles = {0.05, 0.25, 1.6, 3.15, 8, 40})
    void nothingThatFliesArrives(double speed) {
        for (Vec dir : new Vec[] {new Vec(1, 0, 0), new Vec(-1, 0, 0), new Vec(0, -1, 0), new Vec(0, 1, 0),
                new Vec(0.6, 0, 0.8), new Vec(1, -1, 1).normalized()}) {
            Vec at = new Vec(0, 0.9, 0).subtract(dir.scale(9));
            for (int tick = 0; tick < 400; tick++) at = at.plus(FarnessRules.hang(at, dir.scale(speed), BODY, R));
            double left = BODY.distance(at);
            assertTrue(left >= FarnessRules.hold(R) - 1e-9, dir + " got to " + left);
            assertTrue(speed < 0.1 || left < 1.5, dir + " never came near: " + left);
        }
    }
    @Test void whatFliesKeepsItsHeading() {
        Vec at = new Vec(2, 1, 1.5);
        Vec motion = new Vec(-1.2, 0.1, -0.7);
        Vec moved = FarnessRules.hang(at, motion, BODY, R);
        assertTrue(moved.length() > 0 && moved.length() < motion.length());
        assertEquals(1, moved.normalized().dot(motion.normalized()), 1e-9);
    }
    @Test void whatFliesAwayIsLeftAlone() {
        Vec motion = new Vec(1.5, 0, 0);
        assertEquals(1.5, FarnessRules.hang(new Vec(1, 1, 0), motion, BODY, R).x(), 1e-9);
    }
    @Test void farThingsAreLeftAlone() {
        Vec motion = new Vec(-1.5, 0, 0);
        assertEquals(-1.5, FarnessRules.hang(new Vec(20, 1, 0), motion, BODY, R).x(), 1e-9);
    }

    @ParameterizedTest
    @ValueSource(doubles = {0.1, 0.25, 0.6, 3.9})
    void nothingThatWalksArrives(double speed) {
        Vec at = new Vec(6, 0, 0);
        for (int tick = 0; tick < 400; tick++) {
            at = at.plus(FarnessRules.holdOff(at, new Vec(-speed, 0, 0), BODY, R));
        }
        assertTrue(BODY.distance(at) >= FarnessRules.hold(R) - 1e-9);
        assertTrue(BODY.distance(at) < 2);
    }
    @Test void walkingAsideOrAwayIsFree() {
        Vec near = new Vec(1.5, 0.5, 0);
        assertEquals(new Vec(0, 0, 0.25), FarnessRules.holdOff(near, new Vec(0, 0, 0.25), new Box(new Vec(-0.3, 0, -9),
                new Vec(0.3, 1.8, 9)), R));
        assertEquals(0.4, FarnessRules.holdOff(near, new Vec(0.4, 0, 0), BODY, R).x(), 1e-9);
    }
    @Test void onlyTheApproachIsTakenFromAStepInDiagonal() {
        Box wall = new Box(new Vec(-0.3, 0, -9), new Vec(0.3, 1.8, 9));
        Vec moved = FarnessRules.holdOff(new Vec(1.5, 0.5, 0), new Vec(-0.2, 0, 0.2), wall, R);
        assertEquals(0.2, moved.z(), 1e-9);
        assertTrue(moved.x() < 0 && moved.x() > -0.05);
    }
    @Test void whatIsAlreadyTouchingMayWalkButNotFly() {
        Vec inside = new Vec(0.1, 1, 0);
        assertEquals(0.2, FarnessRules.holdOff(inside, new Vec(0.2, 0, 0), BODY, R).x(), 1e-9);
        assertEquals(Vec.ZERO, FarnessRules.hang(inside, new Vec(0.2, 0, 0), BODY, R));
    }
    @Test void onlyWhatComesFromOutsideIsStopped() {
        assertTrue(FarnessRules.blocks(false, true, false));
        assertFalse(FarnessRules.blocks(true, true, false));
        assertFalse(FarnessRules.blocks(false, false, false));
        assertFalse(FarnessRules.blocks(false, true, true));
    }
}
