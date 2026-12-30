package dev.doomforge.foe.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SearchersTest {
    @Test void twoAtMost() {
        Searchers searchers = new Searchers();
        assertTrue(searchers.join(1, 0));
        assertTrue(searchers.join(2, 0));
        assertFalse(searchers.join(3, 0));
        assertTrue(searchers.join(1, 1));
    }

    @Test void whoStopsAskingLeavesItsPlace() {
        Searchers searchers = new Searchers();
        searchers.join(1, 0);
        searchers.join(2, 0);
        for (int now = 1; now <= Searchers.KEEPS; now++) searchers.join(1, now);
        assertFalse(searchers.join(3, Searchers.KEEPS));
        assertTrue(searchers.join(3, Searchers.KEEPS + 1));
        assertFalse(searchers.join(2, Searchers.KEEPS + 1));
    }
}
