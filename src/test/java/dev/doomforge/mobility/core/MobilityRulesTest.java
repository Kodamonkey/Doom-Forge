package dev.doomforge.mobility.core;

import static dev.doomforge.mobility.core.Flag.*;
import static dev.doomforge.mobility.core.MobilityMove.*;
import static dev.doomforge.mobility.core.RejectReason.*;
import static dev.doomforge.mobility.core.Side.*;
import static dev.doomforge.mobility.core.TestFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.EnumSet;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class MobilityRulesTest {
    @Test void acceptsDoubleJumpInAir() {
        Decision d = MobilityRules.decide(DOUBLE_JUMP, airborne(5), facts(15f, 100), T, CLIENT);
        assertTrue(d.accepted()); assertEquals(2.0f, d.staminaCost());
    }
    @Test void acceptsAirDashInAir() {
        assertEquals(3.0f, MobilityRules.decide(DASH, airborne(5), facts(15f, 100), T, CLIENT).staminaCost());
    }
    @Test void costIsScaledByMultiplier() {
        var heavy = new MobilityFacts(EnumSet.noneOf(Flag.class), 2.9f, 1.5f, 100);
        assertEquals(NO_STAMINA, MobilityRules.decide(DOUBLE_JUMP, airborne(5), heavy, T, SERVER).reason());
        var enough = new MobilityFacts(EnumSet.noneOf(Flag.class), 3.0f, 1.5f, 100);
        assertEquals(3.0f, MobilityRules.decide(DOUBLE_JUMP, airborne(5), enough, T, SERVER).staminaCost());
    }
    @ParameterizedTest @EnumSource(value = Flag.class,
        names = {"IN_FLUID","CLIMBING","RIDING","FLYING","GLIDING","SPECTATOR"})
    void rejectsInBadState(Flag flag) {
        for (MobilityMove m : MobilityMove.values())
            assertEquals(BAD_STATE, MobilityRules.decide(m, airborne(5), facts(15f, 100, flag), T, CLIENT).reason());
    }
    @ParameterizedTest @EnumSource(value = Flag.class,
        names = {"IN_FLUID","CLIMBING","RIDING","FLYING","GLIDING","SPECTATOR"})
    void rejectsGroundDashInBadState(Flag flag) {
        for (Side side : Side.values())
            assertEquals(BAD_STATE, MobilityRules.decide(DASH, new MobilityState(), facts(15f, 100, GROUNDED, flag), T, side).reason());
    }
    @ParameterizedTest @EnumSource(value = Flag.class, names = {"ELYTRA_EQUIPPED","MAY_FLY","NATIVE_AIR_JUMP"})
    void doubleJumpYieldsToOtherAirJumpSources(Flag flag) {
        assertEquals(BAD_STATE, MobilityRules.decide(DOUBLE_JUMP, airborne(5), facts(15f, 100, flag), T, CLIENT).reason());
        assertTrue(MobilityRules.decide(DASH, airborne(5), facts(15f, 100, flag), T, CLIENT).accepted());
    }
    @Test void battleModeRequirement() {
        var strict = T.withRequireBattleMode(true);
        assertEquals(WRONG_MODE, MobilityRules.decide(DASH, airborne(5), facts(15f, 100), strict, CLIENT).reason());
        assertTrue(MobilityRules.decide(DASH, airborne(5), facts(15f, 100, BATTLE_MODE), strict, CLIENT).accepted());
    }
    @Test void doubleJumpStillRejectedOnGround() {
        assertEquals(ON_GROUND, MobilityRules.decide(DOUBLE_JUMP, airborne(5), facts(15f, 100, GROUNDED), T, CLIENT).reason());
        assertEquals(ON_GROUND, MobilityRules.decide(DOUBLE_JUMP, new MobilityState(), facts(15f, 100, GROUNDED), T, SERVER).reason());
    }
    @Test void groundDashAllowed() {
        for (Side side : Side.values()) {
            Decision d = MobilityRules.decide(DASH, new MobilityState(), facts(15f, 100, GROUNDED), T, side);
            assertTrue(d.accepted()); assertEquals(3.0f, d.staminaCost());
        }
    }
    @Test void groundDashIgnoresAirCharges() {
        var s = airborne(5); s.record(DASH, 100, T, false);
        assertEquals(NO_CHARGES, MobilityRules.decide(DASH, s, facts(15f, 200), T, CLIENT).reason());
        assertTrue(MobilityRules.decide(DASH, s, facts(15f, 200, GROUNDED), T, CLIENT).accepted());
        assertTrue(MobilityRules.decide(DASH, new MobilityState(), facts(15f, 100, GROUNDED), T.withCharges(1, 0), CLIENT).accepted());
    }
    @Test void groundDashCooldown() {
        var s = new MobilityState(); s.record(DASH, 100, T, true);
        assertEquals(TOO_SOON, MobilityRules.decide(DASH, s, facts(15f, 114, GROUNDED), T, CLIENT).reason());
        assertTrue(MobilityRules.decide(DASH, s, facts(15f, 115, GROUNDED), T, CLIENT).accepted());
        // An air dash also counts: landing right after it does not allow an instant ground dash.
        var a = airborne(5); a.record(DASH, 100, T, false); a.land();
        assertEquals(TOO_SOON, MobilityRules.decide(DASH, a, facts(15f, 114, GROUNDED), T, CLIENT).reason());
        assertTrue(MobilityRules.decide(DASH, a, facts(15f, 115, GROUNDED), T, CLIENT).accepted());
    }
    @Test void serverGroundCooldownHasSlack() {
        var s = new MobilityState(); s.record(DASH, 100, T, true);
        assertEquals(TOO_SOON, MobilityRules.decide(DASH, s, facts(15f, 112, GROUNDED), T, SERVER).reason());
        assertTrue(MobilityRules.decide(DASH, s, facts(15f, 113, GROUNDED), T, SERVER).accepted());
        // Slack larger than the cooldown: never below 0, so the next tick is fine.
        var tight = new MobilityTuning(false, 1, 1, 0, 3, 5, 2.0f, 3.0f, 0.42, 0.8, 1, 0.25, 8, 0.015, 0.35, 3);
        var t = new MobilityState(); t.record(DASH, 100, tight, true);
        assertTrue(MobilityRules.decide(DASH, t, facts(15f, 101, GROUNDED), tight, SERVER).accepted());
    }
    @Test void groundDashesLeaveVulnerableGap() {
        // Two ground dashes as close as the server allows (with its slack) must not chain
        // their i-frame windows: at least one tick in between is not invulnerable.
        var s = new MobilityState();
        long first = 100;
        assertTrue(MobilityRules.decide(DASH, s, facts(15f, first, GROUNDED), T, SERVER).accepted());
        s.record(DASH, first, T, true);
        long second = first + 1;
        while (!MobilityRules.decide(DASH, s, facts(15f, second, GROUNDED), T, SERVER).accepted()) second++;
        int vulnerable = 0;
        for (long t = first; t < second; t++) if (!s.invulnerableAt(t)) vulnerable++;
        assertTrue(vulnerable >= 1, "no vulnerable tick between dashes at " + first + " and " + second);
    }
    @Test void doubleJumpNeedsAirTimeOnClientOnly() {
        assertEquals(ON_GROUND, MobilityRules.decide(DOUBLE_JUMP, airborne(2), facts(15f, 100), T, CLIENT).reason());
        assertTrue(MobilityRules.decide(DOUBLE_JUMP, airborne(3), facts(15f, 100), T, CLIENT).accepted());
        assertTrue(MobilityRules.decide(DOUBLE_JUMP, airborne(0), facts(15f, 100), T, SERVER).accepted());
        assertTrue(MobilityRules.decide(DASH, airborne(1), facts(15f, 100), T, CLIENT).accepted());
    }
    @Test void rejectsWhenLocked() {
        assertEquals(LOCKED, MobilityRules.decide(DASH, airborne(5), facts(15f, 100, MOVEMENT_LOCKED), T, CLIENT).reason());
    }
    @Test void rejectsTooSoon() {
        var s = airborne(5); s.record(DOUBLE_JUMP, 100, T, false);
        assertEquals(TOO_SOON, MobilityRules.decide(DASH, s, facts(15f, 103), T, CLIENT).reason());
        assertTrue(MobilityRules.decide(DASH, s, facts(15f, 104), T, CLIENT).accepted());
    }
    @Test void serverToleratesLateRequests() {
        var s = airborne(5); s.record(DOUBLE_JUMP, 100, T, false);
        assertEquals(TOO_SOON, MobilityRules.decide(DASH, s, facts(15f, 101), T, SERVER).reason());
        assertTrue(MobilityRules.decide(DASH, s, facts(15f, 102), T, SERVER).accepted());
    }
    @Test void noMoveOverlapsARunningDash() {
        var fast = T.withMinTicks(2);
        var s = airborne(5); s.record(DASH, 100, fast, false);
        assertEquals(TOO_SOON, MobilityRules.decide(DOUBLE_JUMP, s, facts(15f, 105), fast, CLIENT).reason());
        assertTrue(MobilityRules.decide(DOUBLE_JUMP, s, facts(15f, 106), fast, CLIENT).accepted());
    }
    @Test void rejectsWithoutCharges() {
        var s = airborne(5); s.record(DOUBLE_JUMP, 100, T, false);
        assertEquals(NO_CHARGES, MobilityRules.decide(DOUBLE_JUMP, s, facts(15f, 200), T, SERVER).reason());
        s.land();
        assertTrue(MobilityRules.decide(DOUBLE_JUMP, s, facts(15f, 200), T, SERVER).accepted());
    }
    @Test void zeroChargesDisablesMove() {
        assertEquals(NO_CHARGES, MobilityRules.decide(DOUBLE_JUMP, airborne(5), facts(15f, 100), T.withCharges(0, 1), CLIENT).reason());
    }
    @Test void staminaBoundary() {
        assertEquals(NO_STAMINA, MobilityRules.decide(DOUBLE_JUMP, airborne(5), facts(1.99f, 100), T, CLIENT).reason());
        assertTrue(MobilityRules.decide(DOUBLE_JUMP, airborne(5), facts(2.0f, 100), T, CLIENT).accepted());
    }
    @Test void precedence() {
        assertEquals(BAD_STATE, MobilityRules.decide(DASH, airborne(5), facts(15f, 100, GROUNDED, SPECTATOR), T, CLIENT).reason());
        assertEquals(ON_GROUND, MobilityRules.decide(DOUBLE_JUMP, airborne(5), facts(15f, 100, GROUNDED, MOVEMENT_LOCKED), T, CLIENT).reason());
        assertEquals(LOCKED, MobilityRules.decide(DASH, airborne(5), facts(15f, 100, GROUNDED, MOVEMENT_LOCKED), T, CLIENT).reason());
        assertEquals(LOCKED, MobilityRules.decide(DASH, airborne(5), facts(0f, 100, MOVEMENT_LOCKED), T, CLIENT).reason());
    }
}
