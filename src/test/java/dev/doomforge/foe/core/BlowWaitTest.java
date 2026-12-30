package dev.doomforge.foe.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.doomforge.foe.core.BlowWait.Near;
import java.util.List;
import org.junit.jupiter.api.Test;

class BlowWaitTest {
    @Test void withNobodyInReachItDoesNotWait() {
        assertEquals(0, BlowWait.ticks(List.of()));
        assertEquals(0, BlowWait.ticks(List.of(new Near(0, 0, 4, false))));
    }
    @Test void itWaitsForTheSlowestOfThoseInReach() {
        assertEquals(3, BlowWait.ticks(List.of(new Near(0, 0, 1, true), new Near(2, 0, 3, true))));
        assertEquals(0, BlowWait.ticks(List.of(new Near(0, 0, 0, true))));
    }
    @Test void andForWhoeverIsBesideThem() {
        assertEquals(4, BlowWait.ticks(List.of(new Near(0, 0, 1, true), new Near(0, 4, 4, false))));
        assertEquals(1, BlowWait.ticks(List.of(new Near(0, 0, 1, true), new Near(0, 4.1, 4, false))));
    }
}
