package dev.doomforge.combat.core;

import static org.junit.jupiter.api.Assertions.*;

import dev.doomforge.combat.core.CutMatrix.Action;
import dev.doomforge.mobility.core.MobilityMove;
import dev.doomforge.mobility.core.Stance;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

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
        feet.struck(Move.CHAIN, 104);
        assertEquals(0, facts(104).sinceDash);
        feet.struck(Move.DASH, 104);
        assertEquals(StrikeWindow.NEVER, facts(104).sinceDash);
        feet.rolled(120);
        feet.struck(Move.ROLL, 123);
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
        assertEquals(Set.of(Move.CHAIN, Move.CRITICAL, Move.SLIDE), feet.facts(daggers, false, true, 102).moves);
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

    /** From which tick each thing comes out, or -1 while it never does. */
    private int from(Action action, long began, int until) {
        for (int t = 0; t <= until; t++) if (!feet.holds(action, began + t)) return t;
        return -1;
    }

    @ParameterizedTest
    @CsvSource({"STRIKE,3", "GUARD,2", "DASH,0", "JUMP,3", "SPELL,3", "ROLL,14"})
    void aSlideLetsOutEachThingInItsTick(Action action, int tick) {
        feet.moves(MobilityMove.SLIDE, 100, PUSH, 0, combo);
        assertEquals(tick, from(action, 100, 20));
        assertEquals(action == Action.ROLL, feet.loses(action, 100));
        assertFalse(feet.loses(action, 114));
    }
    @Test void theBodyIsLowInAllOfASlideButItsLastTick() {
        feet.moves(MobilityMove.SLIDE, 100, PUSH, 0, combo);
        assertEquals(Stance.SLIDE, feet.stance(100));
        assertTrue(feet.low(112));
        assertFalse(feet.low(113));
        assertEquals(Stance.SLIDE, feet.stance(113));
        assertEquals(Stance.NONE, feet.stance(114));
        assertTrue(feet.moving(114));
        assertFalse(feet.moving(115));
    }
    @Test void aSlideHasOneStrikeWhileItLasts() {
        feet.moves(MobilityMove.SLIDE, 100, PUSH, 0, combo);
        assertEquals(0, facts(113).sinceSlide);
        assertEquals(1, facts(115).sinceSlide);
        feet.struck(Move.SLIDE, 103);
        assertEquals(StrikeWindow.NEVER, facts(104).sinceSlide);
        assertEquals(Stance.SLIDE, feet.stance(104), "it goes on under the blade");
    }
    @Test void hittingSomebodyEndsASlideAndNotARoll() {
        feet.moves(MobilityMove.SLIDE, 100, PUSH, 0, combo);
        feet.hit();
        assertEquals(Stance.NONE, feet.stance(105));
        assertFalse(feet.low(105));
        feet.rolled(110);
        feet.hit();
        assertEquals(Stance.ROLL, feet.stance(111));
    }
    @Test void aSlideEndsWithAJumpADashOrWhenTheServerSaysNo() {
        Runnable[] ends = {feet::jumped, () -> feet.dashed(104, PUSH), feet::refused, feet::endStance};
        for (Runnable end : ends) {
            feet.moves(MobilityMove.SLIDE, 100, PUSH, 0, combo);
            end.run();
            assertEquals(Stance.NONE, feet.stance(104));
            assertEquals(StrikeWindow.NEVER, facts(104).sinceSlide);
        }
    }
    /** On the server, which may hear late that the slide met somebody, or never have let it begin. */
    @Test void whoeverAskedForASlideMayStillBeInAGapAfterItEndsHere() {
        feet.asked(Stance.SLIDE, 100, 2);
        feet.moves(MobilityMove.SLIDE, 100, PUSH, 0, combo);
        feet.hit();
        assertFalse(feet.low(103));
        assertTrue(feet.squeezes(103));
        assertTrue(feet.squeezes(115));
        assertFalse(feet.squeezes(116));
    }
    @Test void whoeverIsDeniedASlideMayStillBeInAGapForAsLongAsItWouldHaveLasted() {
        assertFalse(feet.squeezes(100));
        feet.asked(Stance.SLIDE, 100, 0);
        assertTrue(feet.squeezes(100));
        assertTrue(feet.squeezes(113));
        assertFalse(feet.squeezes(114));
        assertEquals(Stance.NONE, feet.stance(100));
        assertFalse(feet.low(100));
        feet.asked(Stance.ROLL, 200, 0);
        assertFalse(feet.squeezes(200), "a roll goes through no gap");
    }
    @Test void aSlideStopsTheStrikeAsARollDoes() {
        strike(100, Move.CHAIN);
        combo.tick(103, FREE, T, false);
        feet.moves(MobilityMove.SLIDE, 104, PUSH, 0, combo);
        assertFalse(combo.active());
    }

    @ParameterizedTest
    @CsvSource({"STRIKE,-1", "GUARD,-1", "DASH,0", "JUMP,-1", "SPELL,0", "ROLL,-1"})
    void aPlungeHoldsAllButADashAndASpell(Action action, int tick) {
        feet.moves(MobilityMove.PLUNGE, 100, PUSH, 0, combo);
        assertEquals(tick, from(action, 100, 300));
        assertEquals(action == Action.ROLL, feet.loses(action, 100));
        feet.endStance();
        assertEquals(0, from(action, 100, 0));
    }
    @ParameterizedTest
    @CsvSource({"STRIKE,5", "GUARD,3", "DASH,3", "JUMP,5", "SPELL,0", "ROLL,3"})
    void itsLandingLetsOutEachThingInItsTick(Action action, int tick) {
        feet.plungeLands(100, 12, 0, false);
        assertEquals(tick, from(action, 100, 20));
        assertFalse(feet.loses(action, 100));
    }
    @Test void whoeverPressesLateAfterAPlungeWaitsForTheEighth() {
        feet.plungeLands(100, 12, 0, false);
        for (Action action : new Action[] {Action.STRIKE, Action.JUMP}) {
            assertFalse(feet.holds(action, 105));
            assertTrue(feet.holds(action, 106));
            assertTrue(feet.holds(action, 107));
            assertFalse(feet.holds(action, 108));
        }
    }
    @Test void aHeavyWeaponTakesLonger() {
        feet.plungeLands(100, 12, 0, true);
        assertEquals(8, from(Action.STRIKE, 100, 20));
        assertTrue(feet.holds(Action.STRIKE, 109));
        assertTrue(feet.holds(Action.STRIKE, 111));
        assertFalse(feet.holds(Action.STRIKE, 112));
        assertEquals(3, from(Action.GUARD, 100, 20));
    }
    @Test void theHurriedStrikeComesOnceEverySixtyTicks() {
        feet.plungeLands(100, 12, 0, false);
        feet.struck(Move.CHAIN, 105);
        assertEquals(Stance.NONE, feet.stance(105), "the strike takes the place of the landing");
        feet.plungeLands(164, 12, 0, false);
        assertEquals(12, from(Action.STRIKE, 164, 20));
        assertEquals(3, from(Action.GUARD, 164, 20));
        feet.plungeLands(164, 12, 2, false);
        assertEquals(5, from(Action.STRIKE, 164, 20), "the server may count a little less");
        feet.plungeLands(165, 12, 0, false);
        assertEquals(5, from(Action.STRIKE, 165, 20));
    }
    @Test void aStrikeThatWaitedForTheWholeLandingIsNotHurried() {
        feet.plungeLands(100, 12, 0, false);
        feet.struck(Move.CHAIN, 112);
        feet.plungeLands(130, 12, 0, false);
        assertEquals(5, from(Action.STRIKE, 130, 20));
    }
    @Test void aShorterLandingInTheSettingsHoldsNothingLonger() {
        feet.plungeLands(100, 4, 0, false);
        assertEquals(4, from(Action.STRIKE, 100, 20));
        assertEquals(3, from(Action.GUARD, 100, 20));
    }
    @Test void thePlayerIsLockedWhileThePlungeLetsNoFootMove() {
        feet.plungeLands(100, 12, 0, false);
        assertTrue(feet.rooted(102));
        assertFalse(feet.rooted(103));
        assertTrue(feet.slowed(103));
        assertTrue(feet.slowed(111));
        assertFalse(feet.slowed(112));
        feet.moves(MobilityMove.DASH, 104, PUSH, 0, combo);
        assertFalse(feet.slowed(104));
    }

    /** Whatever is pressed on the way down is kept, and comes out as soon as the landing lets it. */
    @Test void aClickWhileFallingStrikesFiveTicksAfterTheGround() {
        feet.moves(MobilityMove.PLUNGE, 90, PUSH, 0, combo);
        List<Long> contacts = new ArrayList<>();
        for (long now = 90; now < 130; now++) {
            if (now == 100) feet.plungeLands(now, 12, 0, false);
            Set<ComboFlag> flags = feet.holds(Action.STRIKE, now) ? EnumSet.of(ComboFlag.DASHING) : FREE;
            if (now == 99) combo.press(now, 1, StrikeOrder.of(Move.CHAIN), flags, MoveTable.SWORD, T, false);
            for (ComboEvent e : combo.tick(now, flags, T, false)) {
                if (e.type() == ComboEvent.Type.STARTED) feet.struck(e.move(), now);
                if (e.type() == ComboEvent.Type.IMPACT) contacts.add(now);
            }
        }
        assertEquals(List.of(108L), contacts, "measure 5: ground to contact in 8");
    }
}
