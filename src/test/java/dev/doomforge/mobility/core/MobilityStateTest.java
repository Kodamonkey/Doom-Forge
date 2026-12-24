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
        var s = airborne(5); s.record(DASH, 100, T, false);
        assertTrue(s.invulnerableAt(100)); assertTrue(s.invulnerableAt(108)); assertFalse(s.invulnerableAt(109));
    }
    @Test void laterDoubleJumpKeepsDashWindow() {
        var s = airborne(5); s.record(DASH, 100, T, false); s.record(DOUBLE_JUMP, 104, T, false);
        assertTrue(s.invulnerableAt(105));
    }
    @Test void doubleJumpOpensNoWindow() {
        var s = airborne(5); s.record(DOUBLE_JUMP, 100, T, false);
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
        var s = airborne(5); s.record(DOUBLE_JUMP, 100, T, false); s.record(DASH, 110, T, false); s.land();
        assertEquals(0, s.airJumpsUsed()); assertEquals(0, s.airDashesUsed());
    }
    @Test void rejectionAdoptsHigherServerCount() {
        var s = airborne(5);
        assertTrue(s.applyRejection(s.flight(), 1, 1));
        assertEquals(1, s.airJumpsUsed()); assertEquals(1, s.airDashesUsed());
    }
    @Test void rejectionNeverRefunds() {
        var s = airborne(5); s.record(DOUBLE_JUMP, 100, T, false);
        assertTrue(s.applyRejection(s.flight(), 0, 0));
        assertEquals(1, s.airJumpsUsed());
    }
    @Test void rejectionKeepsLaterPrediction() {
        var s = airborne(5); s.record(DOUBLE_JUMP, 100, T, false); s.record(DASH, 110, T, false);
        assertTrue(s.applyRejection(s.flight(), 0, 0));
        assertEquals(1, s.airJumpsUsed()); assertEquals(1, s.airDashesUsed());
    }
    @Test void landThenTickGroundStartsNewFlight() {
        var s = airborne(5); int before = s.flight(); s.record(DOUBLE_JUMP, 100, T, false);
        s.land(); s.tickGround(false);
        assertEquals(before + 1, s.flight());
        assertEquals(0, s.airJumpsUsed()); assertEquals(0, s.airDashesUsed());
    }
    @Test void staleRejectionIgnored() {
        var s = airborne(5); int old = s.flight(); s.record(DASH, 100, T, false);
        s.tickGround(true); s.tickGround(false); s.record(DASH, 200, T, false);
        assertFalse(s.applyRejection(old, 0, 0));
        assertEquals(1, s.airDashesUsed());
    }
    @Test void groundDashOpensIFrames() {
        var s = new MobilityState(); s.record(DASH, 100, T, true);
        assertTrue(s.invulnerableAt(100)); assertTrue(s.invulnerableAt(108)); assertFalse(s.invulnerableAt(109));
        assertEquals(0, s.airDashesUsed()); assertEquals(DASH, s.lastMove());
        assertTrue(s.tooSoon(105, T, 0)); assertFalse(s.tooSoon(106, T, 0));
    }
    @Test void groundFlagDoesNotChangeDoubleJumpBookkeeping() {
        var s = airborne(5); s.record(DOUBLE_JUMP, 100, T, false);
        assertEquals(1, s.airJumpsUsed()); assertFalse(s.invulnerableAt(100));
    }
    @Test void dashCooldownTracksLastDashOfEitherKind() {
        var s = new MobilityState();
        assertFalse(s.groundDashTooSoon(0, T, 0));
        s.record(DASH, 100, T, false); s.record(DOUBLE_JUMP, 106, T, false);
        assertTrue(s.groundDashTooSoon(114, T, 0)); assertFalse(s.groundDashTooSoon(115, T, 0));
        assertTrue(s.groundDashTooSoon(112, T, 2)); assertFalse(s.groundDashTooSoon(113, T, 2));
    }
    @Test void lastDashStartIsMinWithoutDash() { assertEquals(Long.MIN_VALUE, new MobilityState().lastDashStart()); }
    @Test void dashPushCoversDashTicks() {
        MobilityState s = new MobilityState(); s.record(MobilityMove.DASH, 100, T, true);
        assertEquals(100, s.lastDashStart());
        assertTrue(s.dashPushActive(100, T)); assertTrue(s.dashPushActive(105, T));
        assertFalse(s.dashPushActive(106, T)); assertFalse(s.dashPushActive(99, T));
    }
    @Test void endIFramesClosesTheRestOfTheWindow() {
        MobilityState s = new MobilityState(); s.record(MobilityMove.DASH, 100, T, true);
        s.endIFrames(103);
        assertFalse(s.invulnerableAt(103)); assertFalse(s.invulnerableAt(108));
    }
    @Test void endIFramesOnStartTickClosesAll() {
        MobilityState s = new MobilityState(); s.record(MobilityMove.DASH, 100, T, true);
        s.endIFrames(100);
        assertFalse(s.invulnerableAt(100));
    }
    @Test void endIFramesKeepsGroundCooldown() {
        MobilityState s = new MobilityState(); s.record(MobilityMove.DASH, 100, T, true);
        s.endIFrames(101);
        assertTrue(s.groundDashTooSoon(105, T, 0));
    }
}
