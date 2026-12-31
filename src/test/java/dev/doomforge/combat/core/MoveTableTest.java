package dev.doomforge.combat.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.EnumSet;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

class MoveTableTest {
    static final MoveTable SWORD = MoveTable.SWORD;

    static MoveTable table(WeaponKind kind) {
        return MoveTable.of(kind, WeaponProfile.defaults(kind).apply(ComboTuning.defaults()),
                WeaponProfile.defaults(kind).apply(CriticalTuning.defaults().hit()));
    }

    @ParameterizedTest
    @CsvSource({"CHAIN,0,3,1,4,7,0.75,8", "CHAIN,1,3,1,4,7,0.75,8", "CHAIN,2,5,1,6,10,1.10,12", "DASH,0,3,3,5,9,0.95,12",
            "ROLL,0,3,2,5,8,0.85,10", "SLIDE,0,2,3,5,8,0.75,12", "LAUNCH,0,4,2,7,11,0.80,0", "AIR,0,3,1,3,6,0.65,8",
            "AIR,1,3,1,4,7,0.65,8", "SLAM,0,4,2,6,12,1.20,20", "ANSWER,0,2,2,5,7,1.10,22", "CHARGED,0,10,2,8,20,1.30,24",
            "WALL,0,3,2,4,9,0.80,10", "THROAT,0,4,3,6,11,1.25,20", "CRITICAL,0,6,1,9,14,2.0,60"})
    void theSwordsRow(Move move, int place, int windup, int active, int recovery, int link, float damage, int posture) {
        MoveSpec s = SWORD.spec(move, place);
        assertEquals(List.of(windup, active, recovery, link, posture),
                List.of(s.windup(), s.active(), s.recovery(), s.link(), s.posture()));
        assertEquals(damage, s.damage());
        assertEquals(3.0, s.reach());
        assertEquals(move == Move.SLIDE ? 180.0 : move == Move.WALL ? 140.0 : move == Move.ANSWER ? 90.0 : 100.0, s.arc());
        assertEquals(1, s.cuts());
    }
    @Test void theSwordKeepsTheComboAndTheCriticalOfToday() {
        for (int i = 0; i < 3; i++) assertEquals(ComboTuning.defaults().hit(i), SWORD.spec(Move.CHAIN, i).hit());
        assertEquals(CriticalTuning.defaults().hit(), SWORD.spec(Move.CRITICAL, 0).hit());
    }
    /** The low cut of the others: nucleo-secuencias.md, 6.4. */
    @ParameterizedTest
    @CsvSource({"HEAVY,4,3,8,12,1.00,22,4,220,1,0", "LIGHT,2,3,3,7,0.90,8,2.25,160,2,40"})
    void theLowCutOfTheOthers(WeaponKind kind, int windup, int active, int recovery, int link, float damage, int posture,
            double reach, double arc, int cuts, int slow) {
        MoveSpec s = table(kind).spec(Move.SLIDE, 0);
        assertEquals(List.of(windup, active, recovery, link, posture, cuts, slow),
                List.of(s.windup(), s.active(), s.recovery(), s.link(), s.posture(), s.cuts(), s.slow()));
        assertEquals(damage, s.damage());
        assertEquals(reach, s.reach(), 1e-6);
        assertEquals(arc, s.arc());
        assertEquals(damage / cuts, s.hit().damageFraction(), 1e-6, "between its cuts");
    }
    @Test void onlyWhatWalksUpToSomebodyPushes() {
        assertEquals(List.of(0.8, 0.8, 0.8, 0.6), SWORD.spec(Move.DASH, 0).push());
        assertEquals(1.5, SWORD.spec(Move.CRITICAL, 0).push().stream().mapToDouble(d -> d).sum(), 1e-9);
        assertEquals(List.of(), SWORD.spec(Move.ROLL, 0).push());
    }

    /** Measure 2: from the click to the contact, as today. */
    @ParameterizedTest
    @CsvSource({"NORMAL,3", "HEAVY,5", "LIGHT,2"})
    void fromTheClickToTheContact(WeaponKind kind, int ticks) {
        assertEquals(ticks, table(kind).spec(Move.CHAIN, 0).windup());
    }
    @ParameterizedTest
    @EnumSource(value = WeaponKind.class, names = {"HEAVY", "LIGHT"})
    void theOtherWeaponsPlayAsToday(WeaponKind kind) {
        ComboTuning t = WeaponProfile.defaults(kind).apply(ComboTuning.defaults());
        MoveTable table = table(kind);
        assertEquals(EnumSet.of(Move.CHAIN, Move.CRITICAL, Move.SLIDE, Move.WALL, Move.SILENT), table.moves());
        assertEquals(t.hitCount(), table.places());
        for (int i = 0; i < t.hitCount(); i++) {
            assertEquals(t.hit(i), table.spec(Move.CHAIN, i).hit());
            assertFalse(table.spec(Move.CHAIN, i).hasBeat());
        }
        assertEquals(t.arcDegrees(), table.spec(Move.CHAIN, 0).arc());
        assertEquals(3 + t.reachBonus(), table.spec(Move.CHAIN, 0).reach());
    }

    @ParameterizedTest
    @CsvSource({"CHAIN,0,4,7", "CHAIN,2,7,10", "DASH,0,6,9", "ROLL,0,5,8", "CRITICAL,0,11,14"})
    void theBeatIsTheFourTicksThatEndOnTheLink(Move move, int place, int from, int to) {
        MoveSpec s = SWORD.spec(move, place);
        assertFalse(s.onBeat(from - 1, 0)); assertTrue(s.onBeat(from, 0));
        assertTrue(s.onBeat(to, 0)); assertFalse(s.onBeat(to + 1, 0));
        assertTrue(s.onBeat(from - 2, 2)); assertTrue(s.onBeat(to + 2, 2)); assertFalse(s.onBeat(to + 3, 2));
    }
    @Test void theBeatNeverComesBeforeTheTickAfterTheContact() {
        MoveSpec s = new MoveSpec(5, 1, 3, 7, 1, 0, 0, 3, 100, List.of());
        assertFalse(s.onBeat(5, 0)); assertTrue(s.onBeat(6, 0));
    }
    @Test void withoutABeatNoPressIsOnIt() {
        MoveSpec s = MoveSpec.of(new HitSpec(3, 8, 1, 0));
        for (int t = 0; t <= 10; t++) assertFalse(s.onBeat(t, 2));
    }
}
