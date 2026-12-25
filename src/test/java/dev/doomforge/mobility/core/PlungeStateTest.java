package dev.doomforge.mobility.core;

import static dev.doomforge.mobility.core.Flag.*;
import static dev.doomforge.mobility.core.MobilityMove.*;
import static dev.doomforge.mobility.core.RejectReason.*;
import static dev.doomforge.mobility.core.Side.*;
import static dev.doomforge.mobility.core.TestFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

import dev.doomforge.progress.core.Ability;
import org.junit.jupiter.api.Test;

class PlungeStateTest {
    @Test void needsTheAirAndTheAbilityAndCostsNothing() {
        Decision d = MobilityRules.decide(PLUNGE, airborne(5), facts(0f, 100), T, CLIENT);
        assertTrue(d.accepted()); assertEquals(0f, d.staminaCost());
        assertEquals(ON_GROUND, MobilityRules.decide(PLUNGE, airborne(5), facts(15f, 100, GROUNDED), T, SERVER).reason());
        assertEquals(NOT_LEARNED, MobilityRules.decide(PLUNGE, airborne(5),
                knowing(facts(15f, 100), Ability.DOUBLE_JUMP), T, CLIENT).reason());
    }
    @Test void theAttackKeyIsFreeWithAnElytraOrInCreative() {
        assertTrue(MobilityRules.decide(PLUNGE, airborne(5), facts(15f, 100, ELYTRA_EQUIPPED, MAY_FLY), T, SERVER).accepted());
    }
    @Test void comesRightAfterAJumpButWaitsForADashToEnd() {
        var s = airborne(5); s.record(DOUBLE_JUMP, 100, T, false);
        assertTrue(MobilityRules.decide(PLUNGE, s, facts(15f, 101), T, CLIENT).accepted());
        s.record(DASH, 110, T, false);
        assertEquals(TOO_SOON, MobilityRules.decide(PLUNGE, s, facts(15f, 112), T, CLIENT).reason());
        assertTrue(MobilityRules.decide(PLUNGE, s, facts(15f, 116), T, CLIENT).accepted());
    }
    @Test void closesTheWings() {
        var s = airborne(5); s.record(GLIDE, 100, T, false);
        s.record(PLUNGE, 110, T, false);
        assertFalse(s.gliding());
    }
    @Test void countsFromTheTopOfTheFall() {
        var s = airborne(5); s.startPlunge(80, 3);
        assertTrue(s.plunging());
        assertEquals(3, s.plungeFallen(80), 1e-9); assertEquals(13, s.plungeFallen(70), 1e-9);
        assertEquals(0, s.plungeFallen(90), 1e-9);
    }
    @Test void landingDoesNotEndItByItself() {
        var s = airborne(5); s.startPlunge(80, 0); s.land();
        assertTrue(s.plunging()); s.endPlunge(); assertFalse(s.plunging());
    }
    @Test void aCobwebEndsIt() {
        var s = airborne(5); s.startPlunge(80, 0);
        assertFalse(s.plungeStuck(78.4, 3));
        assertFalse(s.plungeStuck(78.3, 3)); assertFalse(s.plungeStuck(78.2, 3)); assertTrue(s.plungeStuck(78.1, 3));
    }
    @Test void oneSlowTickIsForgotten() {
        var s = airborne(5); s.startPlunge(80, 0);
        s.plungeStuck(79.9, 2); s.plungeStuck(78.3, 2);
        assertFalse(s.plungeStuck(78.2, 2));
    }
    @Test void recoversForAWhile() {
        var s = new MobilityState();
        assertFalse(s.recovering(0)); s.recoverUntil(112);
        assertTrue(s.recovering(111)); assertFalse(s.recovering(112));
    }
}
