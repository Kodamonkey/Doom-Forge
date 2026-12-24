package dev.doomforge.anim.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class RaiseTest {
    @Test void risesOverItsTicksHoweverFastTheClipShows() {
        Raise r = new Raise(4);
        assertEquals(0f, r.follow(1f, 100), 1e-6);
        assertEquals(0.25f, r.follow(1f, 101), 1e-6);
        assertEquals(0.5f, r.follow(1f, 102), 1e-6);
        assertEquals(1f, r.follow(1f, 110), 1e-6);
    }
    @Test void fallsWithTheClip() {
        Raise r = new Raise(4);
        r.follow(1f, 0); r.follow(1f, 10);
        assertEquals(0.4f, r.follow(0.4f, 10.5), 1e-6);
    }
    @Test void aNewGestureLeavesFromWhereTheHandWas() {
        Raise r = new Raise(4);
        r.follow(1f, 0); r.follow(1f, 10); r.follow(0.5f, 11);
        assertEquals(0.75f, r.follow(1f, 12), 1e-6);
    }
    @Test void startsFromBelowAfterItsAbsence() {
        Raise r = new Raise(4);
        r.follow(1f, 0); r.follow(1f, 10); r.drop();
        assertEquals(0f, r.follow(1f, 50), 1e-6);
    }
    @Test void theSameFrameTwiceDoesNotMoveIt() {
        Raise r = new Raise(4);
        r.follow(1f, 0); r.follow(1f, 1);
        assertEquals(0.25f, r.follow(1f, 1), 1e-6);
    }
}
