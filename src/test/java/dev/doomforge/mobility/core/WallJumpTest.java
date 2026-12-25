package dev.doomforge.mobility.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class WallJumpTest {
    private static final Wall EAST = Wall.at(-1, 0, 10);
    private static final Wall WEST = Wall.at(1, 0, 8);
    private static final Wall SOUTH = Wall.at(0, -1, 5);

    @Test void picksTheWallThePlayerGoesTo() {
        assertEquals(EAST, WallJump.pick(List.of(EAST, SOUTH), null, new Dir(1, 0)));
        assertEquals(SOUTH, WallJump.pick(List.of(EAST, SOUTH), null, new Dir(0, 1)));
        assertNull(WallJump.pick(List.of(), null, new Dir(1, 0)));
    }
    @Test void leavesOutTheLastWallWhileThereIsAnother() {
        assertEquals(WEST, WallJump.pick(List.of(EAST, WEST), EAST, new Dir(1, 0)));
        assertEquals(WEST, WallJump.pick(List.of(WEST, EAST), EAST, new Dir(1, 0)));
        assertEquals(EAST, WallJump.pick(List.of(EAST), EAST, new Dir(1, 0)));
    }
    @Test void wallsOneStepApartAreDifferent() {
        assertNotEquals(Wall.at(-1, 0, 10), Wall.at(-1, 0, 11));
        assertEquals(Wall.at(-1, 0, 10), Wall.at(-1, 0, 10.0000001));
    }
    @Test void pushesOutAndKeepsTheSpeedAlongTheWall() {
        Dir v = WallJump.launch(0.2, 0.5, EAST, 0.36);
        assertEquals(-0.36, v.x(), 1e-9); assertEquals(0.5, v.z(), 1e-9);
        assertEquals(-0.6, WallJump.launch(-0.6, 0, EAST, 0.36).x(), 1e-9);
    }
    @Test void theKeyIntoTheWallDoesNotBringThePlayerBack() {
        assertTrue(WallJump.steer(new Dir(1, 0), EAST).isZero());
        assertEquals(new Dir(0, 0.7), WallJump.steer(new Dir(0.7, 0.7), EAST));
        assertEquals(new Dir(-0.7, 0.7), WallJump.steer(new Dir(-0.7, 0.7), EAST));
    }
}
