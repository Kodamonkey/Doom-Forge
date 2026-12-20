package dev.doomforge.mobility.core;

import static dev.doomforge.mobility.core.Flag.*;
import static dev.doomforge.mobility.core.MobilityMove.*;
import static dev.doomforge.mobility.core.RejectReason.*;
import static dev.doomforge.mobility.core.Side.*;
import static dev.doomforge.mobility.core.TestFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class MobilityStateTest {
    @Test void dashWindowIncludesItsLastTick() {
        // The request is handled between server ticks; attacks land on the following ticks.
        var s = airborne(5); s.record(AIR_DASH, 100, T);
        assertTrue(s.invulnerableAt(100)); assertTrue(s.invulnerableAt(106)); assertFalse(s.invulnerableAt(107));
    }
    @Test void laterDoubleJumpKeepsDashWindow() {
        var s = airborne(5); s.record(AIR_DASH, 100, T); s.record(DOUBLE_JUMP, 104, T);
        assertTrue(s.invulnerableAt(105));
    }
    @Test void doubleJumpOpensNoWindow() {
        var s = airborne(5); s.record(DOUBLE_JUMP, 100, T);
        assertFalse(s.invulnerableAt(100));
    }
    @Test void freshStateIsNeverTooSoonNorInvulnerable() {
        var s = new MobilityState();
        assertFalse(s.tooSoon(0, T, 0)); assertFalse(s.invulnerableAt(0)); assertNull(s.lastMove());
    }
    @Test void takeOffCountsFlightsAndAirTicks() {
        var s = new MobilityState();
        s.tickGround(false); s.tickGround(false);
        assertEquals(1, s.flight()); assertEquals(2, s.airTicks());
        s.tickGround(true); assertEquals(0, s.airTicks());
        s.tickGround(false); assertEquals(2, s.flight());
    }
    @Test void landResetsBothCounters() {
        var s = airborne(5); s.record(DOUBLE_JUMP, 100, T); s.record(AIR_DASH, 110, T); s.land();
        assertEquals(0, s.airJumpsUsed()); assertEquals(0, s.airDashesUsed());
    }
    @Test void rejectionAdoptsHigherServerCount() {
        var s = airborne(5);
        assertTrue(s.applyRejection(s.flight(), 1, 1));
        assertEquals(1, s.airJumpsUsed()); assertEquals(1, s.airDashesUsed());
    }
    @Test void rejectionNeverRefunds() {
        var s = airborne(5); s.record(DOUBLE_JUMP, 100, T);
        assertTrue(s.applyRejection(s.flight(), 0, 0));
        assertEquals(1, s.airJumpsUsed());
    }
    @Test void rejectionKeepsLaterPrediction() {
        var s = airborne(5); s.record(DOUBLE_JUMP, 100, T); s.record(AIR_DASH, 110, T);
        assertTrue(s.applyRejection(s.flight(), 0, 0));
        assertEquals(1, s.airJumpsUsed()); assertEquals(1, s.airDashesUsed());
    }
    @Test void landThenTickGroundStartsNewFlight() {
        var s = airborne(5); int before = s.flight(); s.record(DOUBLE_JUMP, 100, T);
        s.land(); s.tickGround(false);
        assertEquals(before + 1, s.flight());
        assertEquals(0, s.airJumpsUsed()); assertEquals(0, s.airDashesUsed());
    }
    @Test void staleRejectionIgnored() {
        var s = airborne(5); int old = s.flight(); s.record(AIR_DASH, 100, T);
        s.tickGround(true); s.tickGround(false); s.record(AIR_DASH, 200, T);
        assertFalse(s.applyRejection(old, 0, 0));
        assertEquals(1, s.airDashesUsed());
    }
}
