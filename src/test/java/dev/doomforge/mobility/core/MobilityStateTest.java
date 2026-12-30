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
        assertFalse(s.tooSoon(DASH, 0, T, 0)); assertFalse(s.invulnerableAt(0)); assertNull(s.lastMove());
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
        assertTrue(s.applyRejection(s.flight(), 1, 1, 0));
        assertEquals(1, s.airJumpsUsed()); assertEquals(1, s.airDashesUsed());
    }
    @Test void rejectionNeverRefunds() {
        var s = airborne(5); s.record(DOUBLE_JUMP, 100, T, false);
        assertTrue(s.applyRejection(s.flight(), 0, 0, 0));
        assertEquals(1, s.airJumpsUsed());
    }
    @Test void rejectionKeepsLaterPrediction() {
        var s = airborne(5); s.record(DOUBLE_JUMP, 100, T, false); s.record(DASH, 110, T, false);
        assertTrue(s.applyRejection(s.flight(), 0, 0, 0));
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
        assertFalse(s.applyRejection(old, 0, 0, 0));
        assertEquals(1, s.airDashesUsed());
    }
    @Test void groundDashOpensIFrames() {
        var s = new MobilityState(); s.record(DASH, 100, T, true);
        assertTrue(s.invulnerableAt(100)); assertTrue(s.invulnerableAt(108)); assertFalse(s.invulnerableAt(109));
        assertEquals(0, s.airDashesUsed()); assertEquals(DASH, s.lastMove());
        assertTrue(s.tooSoon(DASH, 105, T, 0)); assertFalse(s.tooSoon(DASH, 106, T, 0));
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

    @Test void landingGivesTheWallsBackAndClosesTheWings() {
        var s = airborne(5);
        s.record(WALL_JUMP, facts(15f, 100).withWall(Wall.at(1, 0, 4)), T); s.record(GLIDE, 110, T, false);
        assertEquals(1, s.wallJumpsUsed()); assertNotNull(s.lastWall()); assertTrue(s.gliding());
        assertEquals(WALL_JUMP, s.lastMove());
        s.land();
        assertEquals(0, s.wallJumpsUsed()); assertNull(s.lastWall()); assertFalse(s.gliding());
    }
    @Test void anotherMoveClosesTheWings() {
        var s = airborne(5); s.record(GLIDE, 100, T, false); s.record(DASH, 101, T, false);
        assertFalse(s.gliding());
        s.record(GLIDE, 107, T, false);
        assertTrue(s.gliding()); assertEquals(107, s.glidingSince());
    }
    @Test void rejectionAdoptsWallJumpsToo() {
        var s = airborne(5);
        assertTrue(s.applyRejection(s.flight(), 0, 0, 2)); assertEquals(2, s.wallJumpsUsed());
    }
    @Test void jumpOutOfAGroundDashKeepsMomentumUntilLanding() {
        for (long t : new long[] {101, 105, 106, 109}) {
            var s = new MobilityState(); s.record(DASH, 100, T, true);
            assertTrue(s.jumped(t, T, 0), "" + t);
            s.tickGround(false); assertTrue(s.momentum());
            s.tickGround(true); assertFalse(s.momentum());
        }
    }
    @Test void aLateJumpOrASecondOneIsPlain() {
        var s = new MobilityState(); s.record(DASH, 100, T, true);
        assertFalse(s.jumped(110, T, 0)); assertTrue(s.jumped(110, T, 2));
        s.land();
        assertFalse(s.jumped(110, T, 2)); assertFalse(s.momentum());
    }
    @Test void anAirDashGivesNoDashJump() {
        var s = airborne(5); s.record(DASH, 100, T, false); s.land();
        assertFalse(s.jumped(106, T, 0)); assertFalse(new MobilityState().jumped(0, T, 0));
    }

    /** A dash that dodged at the last moment: the next one does not wait. */
    @Test
    void aPerfectStepFreesTheNextDash() {
        MobilityTuning t = MobilityTuning.defaults();
        MobilityState s = new MobilityState();
        s.steppedPerfectly();
        s.record(MobilityMove.DASH, 100, t, true);
        assertTrue(s.groundDashTooSoon(106, t, 0));
        s.steppedPerfectly();
        assertFalse(s.groundDashTooSoon(106, t, 0));
        assertFalse(s.tooSoon(MobilityMove.DASH, 102, t, 0));
        assertTrue(s.tooSoon(MobilityMove.ROLL, 102, t, 0), "a roll waits for the end of any dash");
        s.record(MobilityMove.DASH, 106, t, true);
        assertTrue(s.groundDashTooSoon(112, t, 0), "it is worth one dash");
    }

    @Test void aLandingRollHoldsTheNextRollBackAndNothingElse() {
        var s = new MobilityState(); s.record(DASH, 100, T, true); s.tumbled(104, false);
        assertTrue(s.stanceTooSoon(113, 0)); assertFalse(s.stanceTooSoon(114, 0));
        assertTrue(s.groundDashTooSoon(105, T, 0));
        assertFalse(s.jumped(106 + T.dashTicks() + T.moves().dashJumpTicks(), T, 0));
    }
    @Test void aPerfectOneGivesTheDashBackAndTheNextJumpItsSpeed() {
        var s = new MobilityState(); s.record(DASH, 100, T, true); s.tumbled(104, true);
        assertFalse(s.groundDashTooSoon(105, T, 0));
        long late = 104 + MobilityState.TUMBLE_JUMP_TICKS;
        assertTrue(s.offTumble(late, 0)); assertFalse(s.offTumble(late + 1, 0)); assertTrue(s.offTumble(late + 1, 1));
        assertTrue(s.jumped(late, T, 0)); assertTrue(s.momentum());
        s.land();
        assertFalse(s.offTumble(late, 0)); assertFalse(s.jumped(late, T, 0));
        s.record(DASH, 200, T, true);
        assertTrue(s.groundDashTooSoon(201, T, 0));
    }
}
