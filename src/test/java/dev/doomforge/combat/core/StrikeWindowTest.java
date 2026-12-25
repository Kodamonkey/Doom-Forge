package dev.doomforge.combat.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class StrikeWindowTest {
    final StrikeWindow w = new StrikeWindow();

    @Test void itCountsFromTheEndOfTheMovement() {
        assertEquals(StrikeWindow.NEVER, w.since(100));
        w.open(100, 6);
        assertEquals(0, w.since(100)); assertEquals(0, w.since(106)); assertEquals(4, w.since(110)); assertEquals(5, w.since(111));
    }
    @Test void oneStrikePerMovement() {
        w.open(100, 6); w.close();
        assertEquals(StrikeWindow.NEVER, w.since(104));
        w.open(115, 6);
        assertEquals(0, w.since(116));
    }
}
