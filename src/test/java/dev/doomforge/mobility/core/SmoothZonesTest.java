package dev.doomforge.mobility.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SmoothZonesTest {
    /** Section 5: more than 6.4 blocks from its axis, from 3 up to over the crown. */
    @ParameterizedTest
    @CsvSource({"6,10,false", "6.5,10,true", "12.6,10,true", "20,10,false", "10,2.5,false", "10,3.5,true", "12,40,true", "12,60,false"})
    void theOutsideOfTheTower(double away, double up, boolean smooth) {
        SmoothZones zones = new SmoothZones(List.of(SmoothZones.tower(100, 64, -50)));
        assertEquals(smooth, zones.smooth(100 + away, 64 + up, -50));
        assertEquals(smooth, zones.smooth(100, 64 + up, -50 - away));
    }
    @Test void aRoomWhereSomebodyFightsIsSmoothToItsWalls() {
        SmoothZones zones = new SmoothZones(List.of(SmoothZones.arena(0, 64, 0, 15)));
        assertTrue(zones.smooth(0, 67, 0));
        assertTrue(zones.smooth(15.5, 67, 0));
        assertFalse(zones.smooth(18, 67, 0), "the wall outside is free");
        assertFalse(zones.smooth(0, 50, 0), "what is under it too");
    }
    @Test void withoutZonesEverythingHolds() {
        assertFalse(SmoothZones.NONE.smooth(0, 0, 0));
    }
}
