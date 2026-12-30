package dev.doomforge.mobility.core;

import static dev.doomforge.mobility.core.TestFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class LedgeRulesTest {
    private static final Ledge LEDGE = new Ledge(Wall.at(0, -1, 1), 1, 4);
    private static final Ledge OTHER = new Ledge(Wall.at(0, -1, 1), 1, 7);
    private static final Vault VAULT = new Vault(1, 0.5, 2, true);

    private static RejectReason why(MobilityMove move, MobilityState state, MobilityFacts facts) {
        return MobilityRules.decide(move, state, facts, T, Side.CLIENT).reason();
    }
    private static MobilityFacts near(long time, Ledge ledge, Flag... flags) {
        return facts(15f, time, flags).withLedge(ledge, false);
    }
    private static MobilityState hanging(Ledge ledge, long time) {
        MobilityState state = airborne(9);
        state.record(MobilityMove.LEDGE, near(time, ledge, Flag.LOOSE_BODY), T);
        return state;
    }

    @Test void anEdgeIsTakenInTheAir() {
        assertNull(why(MobilityMove.LEDGE, airborne(1), near(0, LEDGE, Flag.LOOSE_BODY)));
        assertEquals(RejectReason.ON_GROUND, why(MobilityMove.LEDGE, airborne(9), near(0, LEDGE, Flag.LOOSE_BODY, Flag.GROUNDED)));
        assertEquals(RejectReason.NO_EDGE, why(MobilityMove.LEDGE, airborne(9), near(0, null, Flag.LOOSE_BODY)));
    }
    @ParameterizedTest @EnumSource(value = MobilityMove.class, names = {"LEDGE", "CLIMB_UP", "LEDGE_JUMP", "VAULT"})
    void withoutTheGiftNoneOfIt(MobilityMove move) {
        assertEquals(RejectReason.NOT_LEARNED, why(move, hanging(LEDGE, 0), near(20, OTHER).withVault(VAULT)));
    }
    @ParameterizedTest @EnumSource(value = Flag.class, names = {"ELYTRA_EQUIPPED", "MAY_FLY", "RIDING", "IN_FLUID", "SPECTATOR"})
    void norWhereTheKeyMeansSomethingElse(Flag flag) {
        assertEquals(RejectReason.BAD_STATE, why(MobilityMove.LEDGE, airborne(9), near(0, LEDGE, Flag.LOOSE_BODY, flag)));
    }
    @Test void aSmoothOneSlips() {
        assertEquals(RejectReason.SMOOTH,
                why(MobilityMove.LEDGE, airborne(9), facts(15f, 0, Flag.LOOSE_BODY).withLedge(LEDGE, true)));
    }
    @Test void withNoBreathNobodyHolds() {
        assertEquals(RejectReason.NO_STAMINA,
                why(MobilityMove.LEDGE, airborne(9), facts(0.1f, 0, Flag.LOOSE_BODY).withLedge(LEDGE, false)));
    }

    @Test void nobodyDivesFromAnEdge() {
        assertNull(why(MobilityMove.PLUNGE, airborne(9), near(20, LEDGE, Flag.LOOSE_BODY)));
        assertEquals(RejectReason.BAD_STATE, why(MobilityMove.PLUNGE, hanging(LEDGE, 0), near(20, LEDGE, Flag.LOOSE_BODY)));
    }

    @Test void theSameEdgeNeedsTimeAndTheGround() {
        MobilityState state = hanging(LEDGE, 0);
        state.grip().letGo(20);
        assertEquals(RejectReason.SAME_EDGE, why(MobilityMove.LEDGE, state, near(40, LEDGE, Flag.LOOSE_BODY)), "no ground yet");
        state.land();
        assertEquals(RejectReason.SAME_EDGE, why(MobilityMove.LEDGE, state, near(29, LEDGE, Flag.LOOSE_BODY)), "too soon");
        assertNull(why(MobilityMove.LEDGE, state, near(30, LEDGE, Flag.LOOSE_BODY)));
    }
    @Test void itsOwnWallIsNoRestAndAnotherIs() {
        MobilityState state = hanging(LEDGE, 0);
        state.grip().letGo(20);
        state.record(MobilityMove.WALL_JUMP, near(25, null).withWall(LEDGE.wall()), T);
        assertEquals(RejectReason.SAME_EDGE, why(MobilityMove.LEDGE, state, near(40, LEDGE, Flag.LOOSE_BODY)));
        state.record(MobilityMove.WALL_JUMP, near(41, null).withWall(Wall.at(1, 0, 3)), T);
        assertNull(why(MobilityMove.LEDGE, state, near(42, LEDGE, Flag.LOOSE_BODY)));
    }
    @Test void anotherEdgeIsThereAtOnce() {
        MobilityState state = hanging(LEDGE, 0);
        state.grip().letGo(20);
        assertNull(why(MobilityMove.LEDGE, state, near(21, OTHER, Flag.LOOSE_BODY)));
    }

    @Test void onlyWhoeverHangsGoesUpOrOff() {
        MobilityFacts facts = facts(15f, 3, Flag.LOOSE_BODY);
        assertEquals(RejectReason.NO_EDGE, why(MobilityMove.CLIMB_UP, airborne(9), facts));
        assertEquals(RejectReason.NO_EDGE, why(MobilityMove.LEDGE_JUMP, airborne(9), facts));
        assertNull(why(MobilityMove.CLIMB_UP, hanging(LEDGE, 0), facts));
        Decision off = MobilityRules.decide(MobilityMove.LEDGE_JUMP, hanging(LEDGE, 0), facts, T, Side.CLIENT);
        assertEquals(T.cost(MobilityMove.WALL_JUMP), off.staminaCost());
    }
    @Test void jumpingOffIsNoneOfTheThree() {
        MobilityState state = hanging(LEDGE, 0);
        state.record(MobilityMove.LEDGE_JUMP, facts(15f, 3, Flag.LOOSE_BODY), T);
        assertEquals(0, state.wallJumpsUsed());
        assertNull(state.grip().held());
    }
    @Test void hangingGivesNeitherTheJumpNorTheDashBack() {
        MobilityState state = airborne(9);
        state.record(MobilityMove.DOUBLE_JUMP, 0, T, false);
        state.record(MobilityMove.DASH, 5, T, false);
        state.record(MobilityMove.LEDGE, near(20, LEDGE, Flag.LOOSE_BODY), T);
        assertEquals(1, state.airJumpsUsed());
        assertEquals(1, state.airDashesUsed());
    }
    @Test void aDashComesOutOfAnEdgeAtOnce() {
        MobilityState state = hanging(LEDGE, 10);
        assertNull(why(MobilityMove.DASH, state, facts(15f, 11)));
        state.record(MobilityMove.DASH, 11, T, false);
        assertNull(state.grip().held());
    }

    @Test void somethingLowIsPassedFromTheGround() {
        assertNull(why(MobilityMove.VAULT, new MobilityState(), facts(0f, 0, Flag.LOOSE_BODY, Flag.GROUNDED).withVault(VAULT)));
        assertEquals(RejectReason.BAD_STATE, why(MobilityMove.VAULT, airborne(3), facts(9f, 0, Flag.LOOSE_BODY).withVault(VAULT)));
        assertEquals(RejectReason.NO_EDGE, why(MobilityMove.VAULT, new MobilityState(), facts(9f, 0, Flag.LOOSE_BODY, Flag.GROUNDED)));
    }

    @Test void inAFightTheHandsHoldForSixtyTicks() {
        Grip grip = hanging(LEDGE, 0).grip();
        for (int i = 0; i < 300; i++) assertTrue(grip.lasts(false, 0));
        for (int i = 0; i < 60; i++) assertTrue(grip.lasts(true, 0), "tick " + i);
        assertFalse(grip.lasts(true, 0));
    }

    /** The main risk: in a fight beside a wall nothing takes hold by itself. */
    @Test void aKeyHeldDownOnlyTakesWhoeverFallsWithoutStriking() {
        assertTrue(LedgeRules.heldTakes(-0.1, false));
        assertFalse(LedgeRules.heldTakes(0.1, false));
        assertFalse(LedgeRules.heldTakes(-0.1, true));
    }
}
