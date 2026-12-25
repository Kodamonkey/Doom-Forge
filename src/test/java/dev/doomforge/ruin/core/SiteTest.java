package dev.doomforge.ruin.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class SiteTest {
    private static Site of(int... heights) {
        Site site = new Site(heights.length);
        for (int h : heights) {
            site.add(h);
        }
        return site;
    }

    @Test void aLoneHoleDoesNotDecide() {
        assertEquals(70, of(70, 70, 71, 40, 70).level());
        assertEquals(31, of(70, 70, 71, 40, 70).steepness());
    }

    @Test void onASlopeAsMuchIsFilledAsTaken() {
        assertEquals(66, of(68, 64, 66, 65, 67).level());
        assertEquals(4, of(68, 64, 66, 65, 67).steepness());
    }
}
