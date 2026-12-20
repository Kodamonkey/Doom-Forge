package dev.doomforge.mobility.core;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class DashRunTest {
    @Test void pushesExactlyFourTicksThenExits() {
        var r = new DashRun(); r.start(new Dir(0, 1), 4);
        assertTrue(r.active());
        for (int i = 0; i < 4; i++) assertEquals(DashStep.PUSH, r.step());
        assertEquals(DashStep.EXIT, r.step()); assertEquals(DashStep.IDLE, r.step());
        assertFalse(r.active());
    }
    @Test void zeroTicksNeverStarts() { var r = new DashRun(); r.start(new Dir(0, 1), 0); assertFalse(r.active()); assertEquals(DashStep.IDLE, r.step()); }
    @Test void stopEndsWithExit() {
        var r = new DashRun(); r.start(new Dir(0, 1), 4); r.step(); r.stop();
        assertEquals(DashStep.EXIT, r.step()); assertEquals(DashStep.IDLE, r.step());
    }
    @Test void stopWhileIdleIsNoOp() { var r = new DashRun(); r.stop(); assertEquals(DashStep.IDLE, r.step()); }
    @Test void activeUntilExitConsumed() {
        var r = new DashRun(); r.start(new Dir(0, 1), 1);
        assertEquals(DashStep.PUSH, r.step());
        assertTrue(r.active());
        assertEquals(DashStep.EXIT, r.step());
        assertFalse(r.active());
    }
    @Test void resetLeavesNoPendingExit() {
        var r = new DashRun(); r.start(new Dir(0, 1), 4); r.step(); r.reset();
        assertFalse(r.active()); assertEquals(DashStep.IDLE, r.step());
    }
}
