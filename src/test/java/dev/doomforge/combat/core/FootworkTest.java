package dev.doomforge.combat.core;

import static org.junit.jupiter.api.Assertions.*;

import dev.doomforge.combat.core.CutMatrix.Action;
import dev.doomforge.mobility.core.MobilityMove;
import java.util.EnumSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class FootworkTest {
    private static final int PUSH = 6;
    private static final ComboTuning T = ComboTuning.defaults();
    private static final Set<ComboFlag> FREE = EnumSet.noneOf(ComboFlag.class);
    private final Footwork feet = new Footwork();
    private final ComboState combo = new ComboState();

    private StrikeChoice.Facts facts(long now) {
        StrikeChoice.Facts f = new StrikeChoice.Facts();
        feet.read(f, now);
        return f;
    }

    private void strike(long now, Move move) {
        combo.press(now, 1, StrikeOrder.of(move), FREE, MoveTable.SWORD, T, false);
    }

    @Test void aDashHoldsTheHandsUntilItsFourthTick() {
        feet.dashed(100, PUSH);
        assertTrue(feet.holds(Action.STRIKE, 103));
        assertFalse(feet.holds(Action.STRIKE, 104));
        assertFalse(feet.holds(Action.GUARD, 100), "the parry never waits");
        assertTrue(feet.holdsStance(103));
        assertFalse(feet.holdsStance(104));
        assertFalse(feet.holds(Action.SPELL, 100));
        assertTrue(feet.holds(Action.ROLL, 105));
        assertFalse(feet.holds(Action.ROLL, 106));
    }
    @Test void aPerfectStepLetsTheStrikeOutTwoTicksSooner() {
        feet.steppedPerfectly();
        feet.dashed(100, PUSH);
        assertTrue(feet.holds(Action.STRIKE, 103), "it is worth the dash that made it, not the next");
        feet.steppedPerfectly();
        assertTrue(feet.holds(Action.STRIKE, 101));
        assertFalse(feet.holds(Action.STRIKE, 102));
        assertTrue(feet.holds(Action.ROLL, 105));
        assertTrue(feet.holdsStance(103));
    }
    @Test void aRollLetsOutTheGuardThenTheJumpAndTheStrike() {
        feet.rolled(100);
        assertTrue(feet.holds(Action.GUARD, 101));
        assertTrue(feet.holdsStance(101));
        assertFalse(feet.holds(Action.GUARD, 102));
        assertFalse(feet.holdsStance(102));
        assertTrue(feet.holds(Action.JUMP, 101));
        assertFalse(feet.holds(Action.JUMP, 102));
        assertTrue(feet.holds(Action.STRIKE, 102));
        assertFalse(feet.holds(Action.STRIKE, 103));
        assertTrue(feet.holds(Action.SPELL, 102));
        assertFalse(feet.holds(Action.SPELL, 103));
        assertFalse(feet.holds(Action.DASH, 100));
    }
    @Test void onTheirOwnTheyHoldNothing() {
        for (Action action : Action.values()) assertFalse(feet.holds(action, 100), action.toString());
        assertFalse(feet.holdsStance(100));
    }

    @Test void theBodyIsLowForFourTicksAfterTheRollBegins() {
        assertFalse(feet.low(100));
        feet.rolled(100);
        assertTrue(feet.low(100));
        assertTrue(feet.low(103));
        assertFalse(feet.low(104));
        assertTrue(feet.rolling(105));
        assertFalse(feet.rolling(106));
    }
    @Test void aDashOrAJumpEndsTheRoll() {
        feet.rolled(100);
        feet.dashed(101, PUSH);
        assertFalse(feet.low(101));
        assertEquals(StrikeWindow.NEVER, facts(101).sinceRoll);
        feet.rolled(110);
        feet.jumped();
        assertFalse(feet.rolling(111));
        assertEquals(StrikeWindow.NEVER, facts(111).sinceRoll);
    }

    @Test void eachMovementGivesOneStrike() {
        feet.dashed(100, PUSH);
        assertEquals(0, facts(104).sinceDash);
        assertEquals(3, facts(109).sinceDash);
        feet.struck(Move.CHAIN);
        assertEquals(0, facts(104).sinceDash);
        feet.struck(Move.DASH);
        assertEquals(StrikeWindow.NEVER, facts(104).sinceDash);
        feet.rolled(120);
        feet.struck(Move.ROLL);
        assertEquals(StrikeWindow.NEVER, facts(123).sinceRoll);
    }
    @Test void aRollTakesThePlaceOfTheDashBeforeIt() {
        feet.dashed(100, PUSH);
        feet.rolled(106);
        assertEquals(StrikeWindow.NEVER, facts(109).sinceDash);
        assertEquals(0, facts(109).sinceRoll);
    }
    @Test void aJumpClosesTheStrikeOfTheDashButNotItsWait() {
        feet.dashed(100, PUSH);
        feet.jumped();
        assertEquals(StrikeWindow.NEVER, facts(101).sinceDash);
        assertTrue(feet.holds(Action.STRIKE, 103));
    }
    @Test void aRefusedMovementNeverHappened() {
        feet.dashed(100, PUSH);
        feet.refused();
        assertFalse(feet.holds(Action.STRIKE, 101));
        assertEquals(StrikeWindow.NEVER, facts(101).sinceDash);
        feet.rolled(110);
        feet.refused();
        assertFalse(feet.low(111));
    }

    @Test void aRollWaitsForTheContactOfTheHit() {
        strike(100, Move.CHAIN);
        assertFalse(feet.lets(Action.ROLL, 102, combo));
        assertTrue(feet.lets(Action.ROLL, 103, combo));
        assertTrue(feet.lets(Action.DASH, 100, combo));
        assertTrue(feet.lets(Action.GUARD, 100, combo));
    }
    @Test void andOfTheCritical() {
        strike(100, Move.CRITICAL);
        assertFalse(feet.lets(Action.ROLL, 105, combo));
        assertTrue(feet.lets(Action.ROLL, 106, combo));
    }

    @Test void thePlaceInTheComboIsRememberedWhileTheFeetMove() {
        assertFalse(feet.moving(100));
        feet.dashed(100, PUSH);
        assertTrue(feet.moving(106));
        assertFalse(feet.moving(107));
        feet.jumped();
        assertTrue(feet.moving(200));
        feet.landed();
        assertFalse(feet.moving(200));
        feet.rolled(300);
        assertTrue(feet.moving(306));
        assertFalse(feet.moving(307));
    }

    @Test void aFightIsRememberedFromItsLastTick() {
        assertEquals(Integer.MAX_VALUE, feet.sinceFight(100));
        feet.fought(100);
        assertEquals(0, feet.sinceFight(100));
        assertEquals(10, feet.sinceFight(110));
    }
    @Test void aDashStopsTheStrikeAndKeepsItsPlace() {
        strike(100, Move.CHAIN);
        combo.tick(103, FREE, T, false);
        feet.moves(MobilityMove.DASH, 104, PUSH, 0, combo);
        assertFalse(combo.active());
        assertTrue(feet.holds(Action.STRIKE, 107));
        for (long now = 104; now < 115; now++) feet.keepPlace(now, combo);
        combo.press(115, 2, StrikeOrder.of(Move.CHAIN), FREE, MoveTable.SWORD, T, false);
        assertEquals(1, combo.hitIndex(), "its place is counted from the end of the dash");
    }
    @Test void aRollHeardOfTooSoonStillLetsTheStrikeLand() {
        strike(100, Move.CHAIN);
        feet.moves(MobilityMove.ROLL, 101, PUSH, 2, combo);
        assertTrue(feet.rolling(101));
        assertTrue(combo.tick(101, FREE, T, true).stream().anyMatch(e -> e.type() == ComboEvent.Type.IMPACT));
    }
    @Test void aJumpInTheAirCutsNothing() {
        strike(100, Move.CHAIN);
        feet.moves(MobilityMove.DOUBLE_JUMP, 101, PUSH, 0, combo);
        assertTrue(combo.active());
        assertTrue(feet.jumping());
    }
    @Test void aStrikeHangsOnTheFeetTheRivalAndTheWeapon() {
        feet.moves(MobilityMove.DASH, 100, PUSH, 0, combo);
        StrikeChoice.Facts f = feet.facts(MoveTable.SWORD, true, false, 102);
        assertEquals(0, f.sinceDash);
        assertTrue(f.open);
        assertFalse(f.paysCritical);
        assertEquals(StrikeChoice.ARENA, f.moves);
        MoveTable daggers = MoveTable.of(WeaponKind.LIGHT, T, CriticalTuning.defaults().hit());
        assertEquals(Set.of(Move.CHAIN, Move.CRITICAL), feet.facts(daggers, false, true, 102).moves);
    }

    /** The feet only know of it as they touch the ground, and it begins on the next tick. */
    @Test void aLandingRollIsARollFromTheNextTick() {
        feet.rolled(101);
        assertTrue(feet.low(100));
        assertTrue(feet.holds(Action.STRIKE, 103));
        assertFalse(feet.holds(Action.STRIKE, 104));
        assertTrue(feet.rolling(106));
        assertFalse(feet.rolling(107));
        assertEquals(0, facts(107).sinceRoll);
    }
}
