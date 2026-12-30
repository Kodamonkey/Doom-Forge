package dev.doomforge.foe.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class OpeningTest {
    private final Opening o = new Opening();

    @Test void nobodyIsOpenFromTheStart() {
        assertFalse(o.grants(0, 0));
    }
    @Test void itIsWorthOneCritical() {
        o.open(100, 130);
        assertTrue(o.grants(100, 100));
        o.close(100);
        assertFalse(o.grants(100, 101));
    }
    @Test void itRemembersWhetherAParryMadeIt() {
        o.open(100, 130, true); o.open(110, 140, false);
        assertTrue(o.byParry(100));
        assertFalse(o.byParry(110));
        assertFalse(o.byParry(120));
        o.close(100);
        assertFalse(o.byParry(100));
    }
    @Test void whoeverIsFarAwayStillGetsIt() {
        o.open(100, 130);
        assertTrue(o.grants(100, 143));
        assertFalse(o.grants(100, 144));
    }
    @Test void theNextOneIsAnother() {
        o.open(100, 130); o.open(110, 140);
        o.close(100);
        assertFalse(o.grants(100, 111));
        assertTrue(o.grants(110, 111));
    }
    @Test void theOneBeforeIsStillOwedToWhoeverSawIt() {
        o.open(100, 130); o.open(110, 140);
        o.close(110);
        assertTrue(o.grants(100, 111));
        assertFalse(o.grants(105, 111));
    }
}
