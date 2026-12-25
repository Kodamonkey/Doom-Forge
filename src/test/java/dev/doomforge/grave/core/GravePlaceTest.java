package dev.doomforge.grave.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class GravePlaceTest {
    @Test
    void onlyLavaAndTheVoidMoveIt() {
        assertEquals(GravePlace.HERE, GravePlace.of(false, false, false));
        assertEquals(GravePlace.LAST_GROUND, GravePlace.of(true, false, true));
        assertEquals(GravePlace.LAST_GROUND, GravePlace.of(false, true, true));
        assertEquals(GravePlace.WORLD_SPAWN, GravePlace.of(false, true, false));
    }
}
