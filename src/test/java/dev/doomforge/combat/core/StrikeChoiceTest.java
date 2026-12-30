package dev.doomforge.combat.core;

import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.*;
import dev.doomforge.combat.core.StrikeChoice.Facts;
import dev.doomforge.combat.core.StrikeChoice.Strike;
import java.util.EnumSet;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class StrikeChoiceTest {
    /** Somebody for whom every row from {@code first} on holds, and none before it. */
    static Facts from(int first) {
        Facts f = new Facts();
        f.moves = EnumSet.allOf(Move.class);
        if (first <= 1) f.brokenAt = 3.5;
        if (first <= 2) f.unawareAt = 3;
        if (first <= 3) f.open = true;
        if (first <= 4) f.sinceParry = 12;
        if (first <= 5) f.onWall = true;
        if (first <= 6) f.sinceWallJump = 8;
        if (first <= 7) f.sinceDash = 4;
        if (first <= 8) f.plunging = true;
        if (first <= 9) f.airborne = true;
        if (first <= 10) f.sinceSlide = 0;
        if (first <= 11) f.sinceRoll = 4;
        if (first <= 12) f.launching = true;
        return f;
    }

    @ParameterizedTest
    @CsvSource({"1,CRITICAL,FINISHER", "2,SILENT,SILENT", "3,CRITICAL,CRITICAL", "4,ANSWER,ANSWER", "5,WALL,WALL",
            "6,THROAT,THROAT", "7,DASH,DASH", "8,PLUNGE,PLUNGE", "9,AIR,AIR", "10,SLIDE,SLIDE", "11,ROLL,ROLL",
            "12,LAUNCH,LAUNCH", "13,CHAIN,CHARGED"})
    void theFirstRowThatHoldsWins(int row, Move click, Move held) {
        Facts f = from(row);
        assertEquals(new Strike(row, click), StrikeChoice.choose(f));
        f.held = true;
        assertEquals(new Strike(row, held), StrikeChoice.choose(f));
    }

    static Move choose(Facts f) { return StrikeChoice.choose(f).move(); }

    @Test void theDistancesCount() {
        Facts f = from(13);
        f.brokenAt = 3.6; f.unawareAt = 3.1;
        assertEquals(Move.CHAIN, choose(f));
    }
    @Test void theWindowsClose() {
        Facts f = from(13);
        f.sinceParry = 13; f.sinceWallJump = 9; f.sinceDash = 5; f.sinceRoll = 5; f.sinceSlide = 1;
        assertEquals(Move.CHAIN, choose(f));
    }
    @Test void anAirStrikeRulesOutThePlunge() {
        Facts f = from(8);
        f.airStruck = true;
        assertEquals(Move.AIR, choose(f));
        f.held = true;
        assertEquals(Move.SLAM, choose(f));
    }
    @Test void theAirStringEndsInTheSlam() {
        Facts f = from(9);
        f.airStruck = true; f.airSpent = true;
        assertEquals(Move.SLAM, choose(f));
    }
    @Test void holdingWithTheStreakFullIsTheCritical() {
        Facts f = from(13);
        f.held = true; f.streakFull = true;
        assertEquals(new Strike(13, Move.CRITICAL), StrikeChoice.choose(f));
        f.paysCritical = false;
        assertEquals(Move.CHARGED, choose(f));
    }
    @Test void withoutStaminaTheOpeningGivesTheChain() {
        Facts f = from(13);
        f.brokenAt = 1; f.open = true; f.paysCritical = false;
        assertEquals(new Strike(13, Move.CHAIN), StrikeChoice.choose(f));
    }

    @ParameterizedTest
    @CsvSource({"1,1,CRITICAL", "2,3,CRITICAL", "3,3,CRITICAL", "4,4,ANSWER", "5,7,DASH", "6,7,DASH", "7,7,DASH",
            "8,9,AIR", "9,9,AIR", "10,10,SLIDE", "11,11,ROLL", "12,12,LAUNCH", "13,13,CHAIN"})
    void theArenaSkipsTheRowsItDoesNotBring(int from, int row, Move move) {
        Facts f = from(from);
        f.moves = StrikeChoice.ARENA;
        assertEquals(new Strike(row, move), StrikeChoice.choose(f));
    }
    @Test void inTheArenaHoldingWithoutTheStreakGoesOnWithTheChain() {
        Facts f = from(13);
        f.moves = StrikeChoice.ARENA; f.held = true;
        assertEquals(Move.CHAIN, choose(f));
    }
    /** Every family cuts low out of a slide. */
    @ParameterizedTest
    @EnumSource(WeaponKind.class)
    void theLowCutIsOfEveryWeapon(WeaponKind kind) {
        Facts f = from(10);
        f.moves = MoveTableTest.table(kind).moves();
        assertEquals(new Strike(10, Move.SLIDE), StrikeChoice.choose(f));
    }
    /** Somebody open goes first; of the movements, none goes before what a parry gives. */
    @Test void theAnswerComesAfterTheOpeningAndBeforeAnyMovement() {
        Facts f = from(4);
        f.moves = StrikeChoice.ARENA;
        assertEquals(Move.ANSWER, choose(f));
        f.sinceParry = 13;
        assertEquals(Move.DASH, choose(f));
        f.sinceParry = 0; f.open = true;
        assertEquals(Move.CRITICAL, choose(f));
    }
    @Test void aWeaponWithoutItsOwnStrikesGoesOnWithTheChain() {
        Facts f = from(11);
        f.moves = MoveTableTest.table(WeaponKind.HEAVY).moves();
        assertEquals(Move.CHAIN, choose(f));
    }

    @Test void ofTheMovementsTheDashGoesBeforeTheAirAndTheRollAfter() {
        Facts f = from(9);
        f.moves = StrikeChoice.ARENA;
        f.sinceDash = 2;
        assertEquals(Move.DASH, choose(f));
        f.sinceDash = StrikeWindow.NEVER;
        assertEquals(Move.AIR, choose(f));
    }
}
