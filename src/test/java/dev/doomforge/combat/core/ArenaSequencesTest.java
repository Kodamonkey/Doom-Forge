package dev.doomforge.combat.core;

import static dev.doomforge.combat.core.ArenaFighter.Key.*;
import static org.junit.jupiter.api.Assertions.*;

import dev.doomforge.sorcery.core.SorceryTuning;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** The signature sequences that the Arena can play, and its measures, tick by tick. */
class ArenaSequencesTest {
    /** Damage of the vesperite sword. */
    private static final double SWORD = 6.5;

    /** "Entrada en racha". */
    @Test void intoTheStreak() {
        ArenaFighter f = new ArenaFighter().press(0, DASH).press(2, CLICK).press(12, CLICK).press(19, CLICK).press(27, HOLD).play(60);
        assertEquals(List.of("DASH 7", "CHAIN 16", "CHAIN 25", "CRITICAL 36"), f.contacts);
        assertEquals(46, f.end); assertEquals(31.2, f.damage * SWORD, 0.05); assertEquals(44, f.posture);
    }
    /** "Columpio": under the group, a lift, two strikes up there and the slam. */
    @Test void theSwing() {
        ArenaFighter f = new ArenaFighter().press(0, SLIDE).press(2, CLICK).press(10, CLICK).press(12, JUMP).press(17, CLICK)
                .press(23, CLICK).press(30, HOLD).play(60);
        assertEquals(List.of("SLIDE 5", "LAUNCH 15", "AIR 21", "AIR 27", "SLAM 35"), f.contacts);
        assertEquals(43, f.end); assertEquals(26.3, f.damage * SWORD, 0.05);
    }
    /** "Trueno en la hoja". The bolt grows in the other hand and goes out with the edge: here only the sword is played. */
    @Test void thunderOnTheBlade() {
        ArenaFighter f = new ArenaFighter().press(17, DASH).press(20, CLICK).press(28, CLICK).press(36, CLICK).play(60);
        assertEquals(List.of("DASH 24", "CHAIN 33", "CHAIN 42"), f.contacts);
        assertEquals(49, f.end); assertEquals(14, f.posture);
        assertEquals(30.2, f.damage * SWORD + SorceryTuning.defaults().boltMaxDamage(), 0.05);
    }

    /** Measure 3, and the rest of the scene {@code arena-dash-hit}. */
    @ParameterizedTest
    @CsvSource({"1,DASH 7", "2,DASH 7", "4,DASH 7", "9,DASH 12", "10,DASH 13", "11,CHAIN 14"})
    void fromTheDashToTheContact(int click, String contact) {
        assertEquals(List.of(contact), new ArenaFighter().press(0, DASH).press(click, CLICK).play(30).contacts);
    }
    @ParameterizedTest
    @CsvSource({"1,ROLL 6", "3,ROLL 6", "10,ROLL 13", "11,CHAIN 14"})
    void fromTheRollToTheContact(int click, String contact) {
        assertEquals(List.of(contact), new ArenaFighter().press(0, ROLL).press(click, CLICK).play(30).contacts);
    }
    @Test void aDashGivesOneStrike() {
        assertEquals(List.of("DASH 7", "CHAIN 16"),
                new ArenaFighter().press(0, DASH).press(2, CLICK).press(10, CLICK).play(30).contacts);
    }
    /** Measure 4: the parry and the click on the same tick, or the click a little later. */
    @ParameterizedTest
    @CsvSource({"3,9", "5,11"})
    void fromTheParryToTheCritical(int click, int contact) {
        ArenaFighter f = new ArenaFighter().press(0, GUARD).blow(3).press(click, CLICK).play(40);
        assertEquals(List.of("CRITICAL " + contact), f.contacts); assertEquals(15, f.posture);
    }
    @Test void anOpeningGivesOneCritical() {
        ArenaFighter f = new ArenaFighter().press(0, GUARD).blow(1).press(2, CLICK).press(14, CLICK).play(40);
        assertEquals(List.of("CRITICAL 8", "CHAIN 19"), f.contacts);
    }
    /** From the click after a parry that opens nobody to its contact there are 2 ticks, and the combo goes on where it was. */
    @Test void theAnswerToSomebodyWhoIsNotOpened() {
        ArenaFighter f = new ArenaFighter().opensNobody().press(0, CLICK).press(6, GUARD).blow(8).press(9, CLICK).press(16, CLICK).play(40);
        assertEquals(List.of("CHAIN 3", "ANSWER 11", "CHAIN 19"), f.contacts);
        assertEquals(0.75 + 1.10 + 0.75, f.damage, 1e-6); assertEquals(11 + 4, f.posture, "the third strike is on the beat");
        assertEquals(1, f.combo.hitIndex());
    }
    @ParameterizedTest
    @CsvSource({"20,ANSWER 22", "21,CHAIN 24"})
    void theAnswerIsThereForTwelveTicks(int click, String contact) {
        assertEquals(List.of(contact), new ArenaFighter().opensNobody().press(6, GUARD).blow(8).press(click, CLICK).play(40).contacts);
    }
    @Test void aParryGivesOneAnswer() {
        ArenaFighter f = new ArenaFighter().opensNobody().press(0, GUARD).blow(0).press(1, CLICK).press(8, CLICK).play(40);
        assertEquals(List.of("ANSWER 3", "CHAIN 11"), f.contacts);
    }
    /** What fits in the 30 ticks of a parry is worth what it is worth today: 3.5 times the weapon. */
    @Test void aParryIsWorthThreeAndAHalfWeapons() {
        ArenaFighter f = new ArenaFighter().press(0, GUARD).blow(0).press(1, CLICK).press(14, CLICK).press(20, CLICK).play(30);
        assertEquals(List.of("CRITICAL 7", "CHAIN 18", "CHAIN 25"), f.contacts); assertEquals(3.5, f.damage, 1e-6);
    }
    /** Measure 7. */
    @Test void hitHitDashClick() {
        ArenaFighter f = new ArenaFighter().press(0, CLICK).press(5, CLICK).press(11, DASH).press(12, CLICK).play(40);
        assertEquals(List.of("CHAIN 3", "CHAIN 10", "DASH 18"), f.contacts);
        assertEquals(0.75 + 0.75 + 1.25, f.damage, 1e-6);
    }
    /** Measure 8: hit, hit, dash on the contact, hit, guard on the contact, and again. */
    @Test void thePhraseOfFiveActions() {
        ArenaFighter f = new ArenaFighter().press(0, CLICK).press(5, CLICK).press(10, DASH).press(12, CLICK).press(17, GUARD)
                .press(19, CLICK).play(40);
        assertEquals(List.of("CHAIN 3", "CHAIN 10", "DASH 17", "CHAIN 28"), f.contacts);
        long again = f.combo.hitStart();
        assertEquals(25, again);
        assertTrue(5 * 20.0 / again >= 3.5);
    }
    /** Rolling waits for the contact and then cuts; what follows waits for the link. */
    @Test void rollingOutOfAHit() {
        ArenaFighter f = new ArenaFighter().press(0, CLICK).press(1, ROLL).press(5, CLICK).play(30);
        assertEquals(List.of("CHAIN 3", "ROLL 10"), f.contacts);
    }

    /**
     * Measure 21, with the strikes of the Arena: one of them over and over is worth at most a fifth more than the
     * beat. The design found 9 % for the dash and 12 % for the roll, as the third of the combo. The heavy and the light
     * weapon only have their low cut.
     */
    @ParameterizedTest
    @CsvSource({"NORMAL,DASH,1.10", "NORMAL,ROLL,1.12", "NORMAL,SLIDE,1.07", "HEAVY,SLIDE,1.13", "LIGHT,SLIDE,1.15"})
    void noLoopBeatsTheBeatByMoreThanAFifth(WeaponKind kind, ArenaFighter.Key movement, double found) {
        MoveTable table = MoveTableTest.table(kind);
        double beat = beat(table);
        if (kind == WeaponKind.NORMAL) assertEquals(140.1, beat * SWORD, 0.05);
        double best = 0;
        for (int chains = 0; chains <= 5; chains++) best = Math.max(best, loop(table, movement, chains) / beat);
        assertEquals(found, best, 0.02);
        assertTrue(best <= 1.20);
    }

    /** Damage of the combo on the beat in 200 ticks. */
    private static double beat(MoveTable table) {
        ArenaFighter f = new ArenaFighter(table);
        for (int t = 0, place = 0; t <= 200; place++) {
            f.press(t, CLICK);
            t += table.spec(Move.CHAIN, place).link();
        }
        return f.play(200).damage;
    }

    /** The same of this many hits on the beat and then a movement with its strike, again and again. Stamina is not counted. */
    private static double loop(MoveTable table, ArenaFighter.Key movement, int chains) {
        boolean dash = movement == DASH;
        ArenaFighter f = new ArenaFighter(table);
        int t = 0, place = 0, ready = 0;
        while (t <= 200) {
            int moves = t, strikes = t;
            for (int i = 0; i < chains; i++) {
                MoveSpec chain = table.spec(Move.CHAIN, place++);
                f.press(strikes, CLICK);
                moves = strikes + chain.windup();
                strikes += chain.link();
            }
            moves = Math.max(moves, ready);
            ready = moves + (dash ? 15 : 10);
            strikes = Math.max(strikes, moves + (dash ? 4 : 3));
            f.press(moves, movement).press(strikes, CLICK);
            t = strikes + table.spec(Move.valueOf(movement.name()), 0).link();
            place++;
        }
        return f.play(200).damage;
    }
}
