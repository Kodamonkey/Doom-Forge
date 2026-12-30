package dev.doomforge.mobility.core;

import static dev.doomforge.mobility.core.Flag.*;
import static dev.doomforge.mobility.core.MobilityMove.*;
import static dev.doomforge.mobility.core.RejectReason.*;
import static dev.doomforge.mobility.core.Side.*;
import static dev.doomforge.mobility.core.TestFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

import dev.doomforge.progress.core.Ability;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class MobilityRulesTest {
    @Test void acceptsDoubleJumpInAir() {
        Decision d = MobilityRules.decide(DOUBLE_JUMP, airborne(5), facts(15f, 100), T, CLIENT);
        assertTrue(d.accepted()); assertEquals(2.0f, d.staminaCost());
    }
    @Test void acceptsAirDashInAir() {
        assertEquals(1.5f, MobilityRules.decide(DASH, airborne(5), facts(15f, 100), T, CLIENT).staminaCost());
    }
    @Test void costIsTheTunedOne() {
        assertEquals(NO_STAMINA, MobilityRules.decide(DOUBLE_JUMP, airborne(5), facts(1.9f, 100), T, SERVER).reason());
        assertEquals(2f, MobilityRules.decide(DOUBLE_JUMP, airborne(5), facts(2f, 100), T, SERVER).staminaCost());
    }
    @Test void aCrumbOfRoundingDoesNotRefuseTheDash() {
        assertTrue(MobilityRules.decide(DASH, airborne(5), facts(1.4995f, 100), T, SERVER).accepted());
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
    @ParameterizedTest @EnumSource(value = Flag.class, names = {"ELYTRA_EQUIPPED","MAY_FLY"})
    void doubleJumpYieldsToOtherAirJumpSources(Flag flag) {
        assertEquals(BAD_STATE, MobilityRules.decide(DOUBLE_JUMP, airborne(5), facts(15f, 100, flag), T, CLIENT).reason());
        assertTrue(MobilityRules.decide(DASH, airborne(5), facts(15f, 100, flag), T, CLIENT).accepted());
    }
    @Test void doubleJumpStillRejectedOnGround() {
        assertEquals(ON_GROUND, MobilityRules.decide(DOUBLE_JUMP, airborne(5), facts(15f, 100, GROUNDED), T, CLIENT).reason());
        assertEquals(ON_GROUND, MobilityRules.decide(DOUBLE_JUMP, new MobilityState(), facts(15f, 100, GROUNDED), T, SERVER).reason());
    }
    @Test void groundDashAllowed() {
        for (Side side : Side.values()) {
            Decision d = MobilityRules.decide(DASH, new MobilityState(), facts(15f, 100, GROUNDED), T, side);
            assertTrue(d.accepted()); assertEquals(1.5f, d.staminaCost());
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
        var tight = new MobilityTuning(1, 1, 0, 3, 5, 2.0f, 3.0f, 0.42, 0.8, 1, 0.25, 8, 0.5, 3, MovesTuning.defaults());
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

    @Test void nobodyDoesWhatTheyHaveNotLearned() {
        for (Side side : Side.values()) {
            for (MobilityMove m : MobilityMove.values()) {
                var facts = knowing(facts(15f, 100).withWall(EAST));
                assertEquals(NOT_LEARNED, MobilityRules.decide(m, airborne(5), facts, T, side).reason(), m + " " + side);
            }
        }
    }
    @Test void eachAbilityOpensItsOwnMove() {
        var facts = facts(15f, 100).withWall(EAST);
        assertTrue(MobilityRules.decide(DOUBLE_JUMP, airborne(5), knowing(facts, Ability.DOUBLE_JUMP), T, SERVER).accepted());
        assertTrue(MobilityRules.decide(DASH, airborne(5), knowing(facts, Ability.AIR_DASH), T, SERVER).accepted());
        assertTrue(MobilityRules.decide(WALL_JUMP, airborne(5), knowing(facts, Ability.WALL_JUMP), T, SERVER).accepted());
        assertTrue(MobilityRules.decide(GLIDE, airborne(5), knowing(facts, Ability.ASH_GLIDE), T, SERVER).accepted());
    }
    @Test void everybodyDashesOnTheGround() {
        assertTrue(MobilityRules.decide(DASH, new MobilityState(), knowing(facts(15f, 100, GROUNDED)), T, SERVER).accepted());
    }

    // Wall jump
    static final Wall EAST = Wall.at(-1, 0, 10);
    static final Wall WEST = Wall.at(1, 0, 7);

    @Test void wallJumpNeedsAWall() {
        assertEquals(NO_WALL, MobilityRules.decide(WALL_JUMP, airborne(5), facts(15f, 100), T, CLIENT).reason());
        Decision d = MobilityRules.decide(WALL_JUMP, airborne(5), facts(15f, 100).withWall(EAST), T, CLIENT);
        assertTrue(d.accepted()); assertEquals(1f, d.staminaCost());
    }
    @Test void neverTwiceInARowOffTheSameWall() {
        var s = airborne(5); s.record(WALL_JUMP, facts(15f, 100).withWall(EAST), T);
        assertEquals(SAME_WALL, MobilityRules.decide(WALL_JUMP, s, facts(15f, 110).withWall(EAST), T, CLIENT).reason());
        assertTrue(MobilityRules.decide(WALL_JUMP, s, facts(15f, 110).withWall(WEST), T, CLIENT).accepted());
        s.record(WALL_JUMP, facts(15f, 110).withWall(WEST), T);
        assertTrue(MobilityRules.decide(WALL_JUMP, s, facts(15f, 120).withWall(EAST), T, CLIENT).accepted());
    }
    @Test void threeWallJumpsPerFlight() {
        var s = airborne(5);
        for (int i = 0; i < 3; i++) s.record(WALL_JUMP, facts(15f, 100 + 10 * i).withWall(i % 2 == 0 ? EAST : WEST), T);
        assertEquals(NO_CHARGES, MobilityRules.decide(WALL_JUMP, s, facts(15f, 200).withWall(WEST), T, CLIENT).reason());
        s.land();
        assertTrue(MobilityRules.decide(WALL_JUMP, s, facts(15f, 200).withWall(EAST), T, SERVER).accepted());
    }
    @Test void wallJumpLeavesTheDoubleJump() {
        var s = airborne(5); s.record(WALL_JUMP, facts(15f, 100).withWall(EAST), T);
        assertTrue(MobilityRules.decide(DOUBLE_JUMP, s, facts(15f, 104), T, CLIENT).accepted());
    }
    @Test void wallJumpCutsADash() {
        var s = airborne(5); s.record(DASH, 100, T, false);
        assertTrue(MobilityRules.decide(WALL_JUMP, s, facts(15f, 101).withWall(EAST), T, CLIENT).accepted());
    }
    @ParameterizedTest @EnumSource(value = Flag.class, names = {"ELYTRA_EQUIPPED","MAY_FLY"})
    void wallJumpAndGlideYieldToOtherWaysToFly(Flag flag) {
        assertEquals(BAD_STATE, MobilityRules.decide(WALL_JUMP, airborne(5), facts(15f, 100, flag).withWall(EAST), T, CLIENT).reason());
        assertEquals(BAD_STATE, MobilityRules.decide(GLIDE, airborne(5), facts(15f, 100, flag), T, CLIENT).reason());
    }

    // Glide
    @Test void glideOpensInTheAirForFree() {
        Decision d = MobilityRules.decide(GLIDE, airborne(1), facts(15f, 100), T, CLIENT);
        assertTrue(d.accepted()); assertEquals(0f, d.staminaCost());
        assertEquals(ON_GROUND, MobilityRules.decide(GLIDE, new MobilityState(), facts(15f, 100, GROUNDED), T, SERVER).reason());
    }
    @Test void glideNeverWaitsForAnotherMove() {
        var s = airborne(5); s.record(DOUBLE_JUMP, 100, T, false);
        assertTrue(MobilityRules.decide(GLIDE, s, facts(15f, 100), T, CLIENT).accepted());
        s.record(GLIDE, 100, T, false);
        assertTrue(MobilityRules.decide(DASH, s, facts(15f, 104), T, CLIENT).accepted());
    }
    @Test void glideDoesNotOpenWithoutStaminaNorInAHit() {
        assertEquals(NO_STAMINA, MobilityRules.decide(GLIDE, airborne(5), facts(0.2f, 100), T, CLIENT).reason());
        assertEquals(BAD_STATE, MobilityRules.decide(GLIDE, airborne(5), facts(15f, 100, STRIKING), T, CLIENT).reason());
        assertTrue(MobilityRules.decide(GLIDE, airborne(5), facts(15f, 100, STRIKING), T, SERVER).accepted(),
                "the server's blow may end a little later than the client's");
    }
    @ParameterizedTest @EnumSource(value = Flag.class, mode = EnumSource.Mode.EXCLUDE, names = {"LOOSE_BODY", "SMOOTH_EDGE"})
    void anythingElseClosesTheWings(Flag flag) {
        assertFalse(MobilityRules.keepsGliding(facts(15f, 100, flag), flag == STRIKING));
        assertTrue(MobilityRules.keepsGliding(facts(15f, 100), false));
        assertFalse(MobilityRules.keepsGliding(knowing(facts(15f, 100), Ability.DOUBLE_JUMP), false));
    }
    @Test void holdingTheKeyMeansTheGlideOnlyWithoutADoubleJump() {
        var s = airborne(5);
        assertFalse(MobilityRules.jumpSpent(s, facts(15f, 100), T));
        assertTrue(MobilityRules.jumpSpent(s, facts(1f, 100), T));
        assertTrue(MobilityRules.jumpSpent(s, knowing(facts(15f, 100), Ability.ASH_GLIDE), T));
        s.record(DASH, 100, T, false);
        assertFalse(MobilityRules.jumpSpent(s, facts(15f, 101), T));
        s.record(DOUBLE_JUMP, 110, T, false);
        assertTrue(MobilityRules.jumpSpent(s, facts(15f, 111), T));
    }
}
