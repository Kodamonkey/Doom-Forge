package dev.doomforge.sorcery.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class BoxTest {
    static final Box UNIT = new Box(new Vec(0, 0, 0), new Vec(1, 1, 1));

    @Test void distanceIsToTheNearestPoint() {
        assertEquals(2, UNIT.distance(new Vec(3, 0.5, 0.5)), 1e-9);
        assertEquals(5, UNIT.distance(new Vec(4, 0.5, -4)), 1e-9);
        assertEquals(0, UNIT.distance(new Vec(0.2, 0.9, 1)), 1e-9);
    }
    @Test void outwardsPointsAwayFromTheNearestPoint() {
        assertEquals(new Vec(1, 0, 0), UNIT.outwards(new Vec(3, 0.5, 0.5)));
        assertEquals(new Vec(0, 1, 0), UNIT.outwards(new Vec(0.5, 9, 0.5)));
        assertEquals(Vec.ZERO, UNIT.outwards(new Vec(0.5, 0.5, 0.5)));
    }
    @Test void growingMakesRoomForAnotherBody() {
        assertEquals(1.5, UNIT.grow(0.5, 1, 0.5).distance(new Vec(3, 0.5, 0.5)), 1e-9);
    }
    @Test void aPathIsAsNearAsItsNearestPoint() {
        // Passes beside the box, with both ends far away.
        assertEquals(2, UNIT.distance(new Vec(-50, 0.5, 3), new Vec(70, 0.5, 3)), 1e-3);
        assertEquals(0, UNIT.distance(new Vec(-50, 0.5, 0.5), new Vec(50, 0.5, 0.5)), 1e-3);
        assertEquals(2, UNIT.distance(new Vec(3, 0.5, 0.5), new Vec(9, 0.5, 0.5)), 1e-3);
        assertEquals(2, UNIT.distance(new Vec(3, 0.5, 0.5), new Vec(3, 0.5, 0.5)), 1e-9);
    }
}
