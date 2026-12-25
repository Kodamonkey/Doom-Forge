package dev.doomforge.foe.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class NoWayTest {
    private final NoWay noWay = new NoWay();

    private boolean idle(int ticks) {
        boolean found = false;
        for (int i = 0; i < ticks; i++) found = noWay.tick(false, false, false);
        return found;
    }

    @Test
    void aPathThatFallsShortSaysItAtOnce() {
        assertTrue(noWay.tick(true, false, false));
    }

    @Test
    void whoeverIsOnItsWayHasOne() {
        assertFalse(noWay.tick(true, true, false));
    }

    /** At the foot of a pillar there is no path any more: it has arrived as near as it can. */
    @Test
    void standingAroundOutOfReachForLongMeansThereIsNone() {
        assertFalse(idle(NoWay.IDLE_TICKS));
        assertTrue(idle(1));
        assertTrue(idle(10));
    }

    /** Minecraft's own goal waits up to 20 ticks before it looks for the way again. */
    @Test
    void aPauseOfMinecraftIsNotEnough() {
        assertFalse(idle(20));
        assertFalse(noWay.tick(true, true, false));
        assertFalse(idle(20));
    }

    @Test
    void withinReachItIsForgotten() {
        idle(NoWay.IDLE_TICKS);
        assertFalse(noWay.tick(false, false, true));
        assertFalse(idle(1));
    }
}
