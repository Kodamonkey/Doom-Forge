package dev.doomforge.mobility.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class PushTest {
    final Push push = new Push();

    @Test void aSpeedForEachTickThenOneExit() {
        push.start(new Dir(1, 0), List.of(0.8, 0.6));
        assertTrue(push.active()); assertEquals(new Dir(1, 0), push.dir());
        assertEquals(DashStep.PUSH, push.step()); assertEquals(0.8, push.speed());
        assertEquals(DashStep.PUSH, push.step()); assertEquals(0.6, push.speed());
        assertTrue(push.active());
        assertEquals(DashStep.EXIT, push.step()); assertEquals(0, push.speed());
        assertFalse(push.active());
        assertEquals(DashStep.IDLE, push.step());
    }
    @Test void theRollGoesTwoBlocksAndSevenTenths() {
        assertEquals(6, Push.ROLL.size());
        push.start(new Dir(0, 1), Push.ROLL);
        double gone = 0;
        while (push.step() == DashStep.PUSH) gone += push.speed();
        assertEquals(2.7, gone, 1e-9);
    }
    @Test void stoppedItStillExits() {
        push.start(new Dir(1, 0), Push.ROLL); push.step(); push.stop();
        assertEquals(DashStep.EXIT, push.step()); assertEquals(DashStep.IDLE, push.step());
        push.stop();
        assertEquals(DashStep.IDLE, push.step());
    }
    @Test void resetLeavesNothing() {
        push.start(new Dir(1, 0), Push.ROLL); push.step(); push.reset();
        assertFalse(push.active()); assertEquals(DashStep.IDLE, push.step());
    }
    @Test void anotherPushReplacesIt() {
        push.start(new Dir(1, 0), Push.ROLL); push.step();
        push.start(new Dir(0, 1), List.of(0.8));
        assertEquals(DashStep.PUSH, push.step()); assertEquals(0.8, push.speed()); assertEquals(DashStep.EXIT, push.step());
    }
    @Test void itStopsNineTenthsFromTheFoe() {
        assertEquals(0.8, Push.upTo(0.8, 3));
        assertEquals(0.5, Push.upTo(0.8, 1.4), 1e-9);
        assertEquals(0, Push.upTo(0.8, 0.9)); assertEquals(0, Push.upTo(0.8, 0.3));
    }
}
