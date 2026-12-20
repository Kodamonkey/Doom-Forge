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
        assertEquals(3.0f, MobilityRules.decide(AIR_DASH, airborne(5), facts(15f, 100), T, CLIENT).staminaCost());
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
    @ParameterizedTest @EnumSource(value = Flag.class, names = {"ELYTRA_EQUIPPED","MAY_FLY","NATIVE_AIR_JUMP"})
    void doubleJumpYieldsToOtherAirJumpSources(Flag flag) {
        assertEquals(BAD_STATE, MobilityRules.decide(DOUBLE_JUMP, airborne(5), facts(15f, 100, flag), T, CLIENT).reason());
        assertTrue(MobilityRules.decide(AIR_DASH, airborne(5), facts(15f, 100, flag), T, CLIENT).accepted());
    }
    @Test void battleModeRequirement() {
        var strict = T.withRequireBattleMode(true);
        assertEquals(WRONG_MODE, MobilityRules.decide(AIR_DASH, airborne(5), facts(15f, 100), strict, CLIENT).reason());
        assertTrue(MobilityRules.decide(AIR_DASH, airborne(5), facts(15f, 100, BATTLE_MODE), strict, CLIENT).accepted());
    }
    @Test void rejectsOnGround() {
        assertEquals(ON_GROUND, MobilityRules.decide(DOUBLE_JUMP, airborne(5), facts(15f, 100, GROUNDED), T, CLIENT).reason());
    }
    @Test void doubleJumpNeedsAirTimeOnClientOnly() {
        assertEquals(ON_GROUND, MobilityRules.decide(DOUBLE_JUMP, airborne(2), facts(15f, 100), T, CLIENT).reason());
        assertTrue(MobilityRules.decide(DOUBLE_JUMP, airborne(3), facts(15f, 100), T, CLIENT).accepted());
        assertTrue(MobilityRules.decide(DOUBLE_JUMP, airborne(0), facts(15f, 100), T, SERVER).accepted());
        assertTrue(MobilityRules.decide(AIR_DASH, airborne(1), facts(15f, 100), T, CLIENT).accepted());
    }
    @Test void rejectsWhenLocked() {
        assertEquals(LOCKED, MobilityRules.decide(AIR_DASH, airborne(5), facts(15f, 100, MOVEMENT_LOCKED), T, CLIENT).reason());
    }
    @Test void rejectsTooSoon() {
        var s = airborne(5); s.record(DOUBLE_JUMP, 100, T);
        assertEquals(TOO_SOON, MobilityRules.decide(AIR_DASH, s, facts(15f, 103), T, CLIENT).reason());
        assertTrue(MobilityRules.decide(AIR_DASH, s, facts(15f, 104), T, CLIENT).accepted());
    }
    @Test void serverToleratesLateRequests() {
        var s = airborne(5); s.record(DOUBLE_JUMP, 100, T);
        assertEquals(TOO_SOON, MobilityRules.decide(AIR_DASH, s, facts(15f, 101), T, SERVER).reason());
        assertTrue(MobilityRules.decide(AIR_DASH, s, facts(15f, 102), T, SERVER).accepted());
    }
    @Test void noMoveOverlapsARunningDash() {
        var fast = T.withMinTicks(2);
        var s = airborne(5); s.record(AIR_DASH, 100, fast);
        assertEquals(TOO_SOON, MobilityRules.decide(DOUBLE_JUMP, s, facts(15f, 103), fast, CLIENT).reason());
        assertTrue(MobilityRules.decide(DOUBLE_JUMP, s, facts(15f, 104), fast, CLIENT).accepted());
    }
    @Test void rejectsWithoutCharges() {
        var s = airborne(5); s.record(DOUBLE_JUMP, 100, T);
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
        assertEquals(BAD_STATE, MobilityRules.decide(AIR_DASH, airborne(5), facts(15f, 100, GROUNDED, SPECTATOR), T, CLIENT).reason());
        assertEquals(ON_GROUND, MobilityRules.decide(AIR_DASH, airborne(5), facts(15f, 100, GROUNDED, MOVEMENT_LOCKED), T, CLIENT).reason());
        assertEquals(LOCKED, MobilityRules.decide(AIR_DASH, airborne(5), facts(0f, 100, MOVEMENT_LOCKED), T, CLIENT).reason());
    }
}
