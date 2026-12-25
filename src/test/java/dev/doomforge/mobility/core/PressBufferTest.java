package dev.doomforge.mobility.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class PressBufferTest {
    @Test void waitsThisManyTicksAfterThePress() {
        PressBuffer b = new PressBuffer(2);
        b.tick(false); assertFalse(b.waiting());
        b.tick(true); assertTrue(b.waiting());
        b.tick(false); assertTrue(b.waiting());
        b.tick(false); assertFalse(b.waiting());
    }
    @Test void usedOnce() {
        PressBuffer b = new PressBuffer(5);
        b.tick(true); b.clear(); b.tick(false);
        assertFalse(b.waiting());
    }
}
