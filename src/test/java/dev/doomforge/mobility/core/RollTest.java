package dev.doomforge.mobility.core;

import static dev.doomforge.mobility.core.Flag.*;
import static dev.doomforge.mobility.core.MobilityMove.*;
import static dev.doomforge.mobility.core.TestFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class RollTest {
    private static Decision roll(MobilityState state, long time, Side side) {
        return MobilityRules.decide(ROLL, state, facts(15f, time, GROUNDED), T, side);
    }

    @Test void everybodyRollsOnTheGround() {
        for (Side side : Side.values()) {
            Decision d = MobilityRules.decide(ROLL, new MobilityState(), knowing(facts(15f, 100, GROUNDED)), T, side);
            assertTrue(d.accepted());
            assertEquals(2.5f, d.staminaCost());
        }
    }
    @Test void itTravelsAtTheEndOfTheList() {
        assertEquals(5, ROLL.ordinal());
    }
    @Test void nobodyRollsInTheAir() {
        assertFalse(MobilityRules.decide(ROLL, airborne(5), facts(15f, 100), T, Side.SERVER).accepted());
    }
    @ParameterizedTest @EnumSource(value = Flag.class,
            names = {"IN_FLUID", "CLIMBING", "RIDING", "FLYING", "GLIDING", "SPECTATOR"})
    void norInABadState(Flag flag) {
        assertEquals(RejectReason.BAD_STATE,
                MobilityRules.decide(ROLL, new MobilityState(), facts(15f, 100, GROUNDED, flag), T, Side.CLIENT).reason());
    }
    @Test void anElytraOrCreativeDoNotMatter() {
        assertTrue(MobilityRules.decide(ROLL, new MobilityState(), facts(15f, 100, GROUNDED, ELYTRA_EQUIPPED, MAY_FLY), T,
                Side.CLIENT).accepted());
    }
    @Test void itNeedsItsStamina() {
        assertEquals(RejectReason.NO_STAMINA,
                MobilityRules.decide(ROLL, new MobilityState(), facts(1.4f, 100, GROUNDED), T, Side.SERVER).reason());
    }

    @Test void onceEveryTenTicks() {
        MobilityState s = new MobilityState();
        s.record(ROLL, 100, T, true);
        assertEquals(RejectReason.TOO_SOON, roll(s, 109, Side.CLIENT).reason());
        assertTrue(roll(s, 110, Side.CLIENT).accepted());
        assertEquals(RejectReason.TOO_SOON, roll(s, 107, Side.SERVER).reason());
        assertTrue(roll(s, 108, Side.SERVER).accepted());
    }
    @Test void aDashInBetweenDoesNotForgiveTheWait() {
        MobilityState s = new MobilityState();
        s.record(ROLL, 100, T, true);
        s.record(DASH, 102, T, true);
        assertEquals(RejectReason.TOO_SOON, roll(s, 109, Side.CLIENT).reason());
    }
    @Test void afterADashItWaitsForItsPush() {
        MobilityState s = new MobilityState();
        s.record(DASH, 100, T, true);
        assertEquals(RejectReason.TOO_SOON, roll(s, 105, Side.CLIENT).reason());
        assertTrue(roll(s, 106, Side.CLIENT).accepted());
    }
    @Test void aDashComesOutOfItAtOnce() {
        MobilityState s = new MobilityState();
        s.record(ROLL, 100, T, true);
        assertTrue(MobilityRules.decide(DASH, s, facts(15f, 100, GROUNDED), T, Side.CLIENT).accepted());
    }
    @Test void itProtectsFromNothingAndIsNoDash() {
        MobilityState s = new MobilityState();
        s.record(ROLL, 100, T, true);
        assertFalse(s.invulnerableAt(101));
        assertEquals(Long.MIN_VALUE, s.lastDashStart());
        assertEquals(0, s.airDashesUsed());
    }
}
