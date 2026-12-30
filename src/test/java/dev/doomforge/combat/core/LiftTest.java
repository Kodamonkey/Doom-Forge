package dev.doomforge.combat.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** The jump key right after a click: {@link Lift}, and what it makes of the strike in progress. */
class LiftTest {
    static final ComboTuning T = ComboTuning.defaults();
    static final Set<ComboFlag> FREE = Set.of();
    final ComboState combo = new ComboState();

    private void strike(long now, int seq, Move move) {
        assertEquals(PressResult.STARTED, combo.press(now, seq, StrikeOrder.of(move), FREE, MoveTable.SWORD, T, false));
        combo.tick(now, FREE, T, false);
    }

    @ParameterizedTest
    @CsvSource({"0,false", "1,true", "2,true", "3,true", "4,false"})
    void onlyInTheFirstThreeTicks(int age, boolean may) {
        strike(100, 1, Move.CHAIN);
        assertEquals(may, Lift.inTime(combo, 100 + age, 0));
    }
    @ParameterizedTest
    @CsvSource({"CHAIN,true", "DASH,false", "ROLL,false", "AIR,false", "SLAM,false"})
    void onlyFromAStrikeOfTheGround(Move move, boolean may) {
        strike(100, 1, move);
        assertEquals(may, Lift.inTime(combo, 101, 0));
    }
    @Test void alsoFromACriticalOnSomebodyOpen() {
        combo.awaitCritical(MoveTable.SWORD.spec(Move.CRITICAL, 0), 1, true);
        combo.tick(100, FREE, T, false);
        assertTrue(Lift.inTime(combo, 101, 0));
        assertTrue(combo.launch(MoveTable.SWORD));
        assertEquals(Move.LAUNCH, combo.move());
        assertEquals(0, combo.hitIndex());
    }
    @Test void theServerForgivesALittle() {
        strike(100, 1, Move.CHAIN);
        assertTrue(Lift.inTime(combo, 105, 2));
        assertTrue(Lift.inTime(combo, 100, 2));
        assertFalse(Lift.inTime(combo, 106, 2));
    }

    @Test void onlyACommonOfUpToFortyOfHealthLeavesTheGround() {
        assertTrue(Lift.lifts(40, true));
        assertFalse(Lift.lifts(40.5f, true));
        assertFalse(Lift.lifts(20, false));
    }

    @Test void onceEverySixtyTicksOfThePlayersOwn() {
        Lift lift = new Lift();
        assertTrue(lift.ready(0, 0));
        lift.used(100);
        assertFalse(lift.ready(159, 0));
        assertTrue(lift.ready(160, 0));
        assertTrue(lift.ready(158, 2));
    }

    @Test void itTakesThePlaceOfTheStrikeFromItsOwnStart() {
        strike(100, 1, Move.CHAIN);
        assertTrue(combo.launch(MoveTable.SWORD));
        assertEquals(Move.LAUNCH, combo.move());
        assertEquals(100, combo.hitStart());
        assertEquals(1, combo.activeSeq());
        assertEquals(List.of(), combo.tick(103, FREE, T, false), "the contact of the chain is gone");
        assertTrue(combo.tick(104, FREE, T, false).stream().anyMatch(e -> e.type() == ComboEvent.Type.IMPACT && e.move() == Move.LAUNCH));
        assertTrue(combo.tick(105, FREE, T, false).stream().anyMatch(e -> e.type() == ComboEvent.Type.ACTIVE));
        assertFalse(combo.launch(MoveTable.SWORD), "it has landed");
    }
    @Test void asTheThirdOfTheComboItHitsHarder() {
        strike(100, 1, Move.CHAIN);
        combo.press(105, 2, StrikeOrder.of(Move.CHAIN), FREE, MoveTable.SWORD, T, false);
        for (long now = 101; now <= 107; now++) combo.tick(now, FREE, T, false);
        combo.press(112, 3, StrikeOrder.of(Move.CHAIN), FREE, MoveTable.SWORD, T, false);
        for (long now = 108; now <= 114; now++) combo.tick(now, FREE, T, false);
        assertEquals(2, combo.hitIndex());
        assertTrue(combo.launch(MoveTable.SWORD));
        assertEquals(1.10f, combo.spec().damage(), 1e-6);
    }
    @Test void aWeaponWithoutItKeepsItsStrike() {
        MoveTable heavy = MoveTableTest.table(WeaponKind.HEAVY);
        combo.press(100, 1, StrikeOrder.of(Move.CHAIN), FREE, heavy, T, false);
        assertFalse(combo.launch(heavy));
        assertEquals(Move.CHAIN, combo.move());
    }

    /** The jump two ticks after its contact lets the first strike of the air out on the next one. */
    @Test void theJumpAfterItLetsTheHandsGo() {
        strike(100, 1, Move.CHAIN);
        combo.launch(MoveTable.SWORD);
        for (long now = 101; now <= 105; now++) combo.tick(now, FREE, T, false);
        combo.jumped(106);
        combo.press(106, 2, StrikeOrder.of(Move.AIR), FREE, MoveTable.SWORD, T, false);
        combo.tick(106, FREE, T, false);
        assertEquals(Move.LAUNCH, combo.move());
        combo.tick(107, FREE, T, false);
        assertEquals(Move.AIR, combo.move());
        assertEquals(107, combo.hitStart());
    }
    @Test void aJumpOutOfAnyOtherStrikeChangesNothing() {
        strike(100, 1, Move.CHAIN);
        for (long now = 101; now <= 103; now++) combo.tick(now, FREE, T, false);
        combo.jumped(103);
        combo.press(103, 2, StrikeOrder.of(Move.CHAIN), FREE, MoveTable.SWORD, T, false);
        for (long now = 103; now <= 107; now++) combo.tick(now, FREE, T, false);
        assertEquals(100, combo.hitStart());
    }
}
