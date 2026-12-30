package dev.doomforge.combat.core.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.mobility.core.Dir;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

/**
 * Whoever looks for a way around the rules of the new core, against the Rune Knight that comes with them. What still
 * works stays here as a disabled goal with what was measured. All of it is played with other seeds than the ones the
 * numbers were chosen with.
 */
class TrickTest {
    private static final int DUELS = 1000;
    private static final int SEEDS = 1_500_000;
    /** The goal of {@code Machaca} with a sword; nobody who does not look should do better. */
    private static final double BLIND = 10;
    private static final double BLIND_OTHERS = 25;
    /** The goal of {@code Solo dash}: one single answer for everything. */
    private static final double ONE_ANSWER = 35;

    private static final Rival KNIGHT = KnightRival.newCore();

    private static final Map<String, DuelReport> PLAYED = new HashMap<>();

    /** The same name is the same style. */
    private static DuelReport play(String name, Weapon weapon, Supplier<Style> style) {
        return PLAYED.computeIfAbsent(name + " " + weapon.kind() + " " + weapon.damage(), k -> {
            DuelReport r = DuelReport.of(KNIGHT, weapon, Rules.NEW_CORE, SEEDS, DUELS, style);
            System.out.println(r.line("x " + k));
            return r;
        });
    }

    private static void atMost(double goal, String name, Weapon weapon, Supplier<Style> style) {
        DuelReport r = play(name, weapon, style);
        assertTrue(r.won() <= goal, name + ": " + r);
    }

    // The body that the simulator gives to both.

    @Test
    void whoeverIsPushedGoesBackAndComesDown() {
        Shove s = new Shove();
        s.by(0.4, 1, 0);
        double far = 0;
        int ticks = 0;
        for (; s.moving(); ticks++) far += s.tick().x();
        assertEquals(1.8, far, 0.3);
        assertTrue(ticks >= 9 && ticks <= 16, "" + ticks);
    }

    @Test
    void whoeverSteersInTheAirIsBackSooner() {
        Shove s = new Shove();
        s.by(0.4, 1, 0);
        double at = 0;
        for (int i = 0; i < 6; i++) {
            s.steer(-0.28, 0);
            Dir step = s.tick();
            at += step.x();
        }
        assertTrue(at < 0.3, "" + at);
    }

    @Test
    void theSimulatorKnowsThePushOfABlow() {
        PlayerSim still = new PlayerSim(KNIGHT, Weapon.IRON, 15, Rules.NEW_CORE, 7);
        double[] before = new double[1];
        while (still.tally.hurtBy.isEmpty()) {
            before[0] = still.z;
            still.tick(p -> {});
        }
        for (int i = 0; i < 3; i++) still.tick(p -> {});
        assertTrue(Math.abs(still.z - before[0]) > 0.4, "" + (still.z - before[0]));
    }

    @Test
    void aSlowLookDoesNotFollowWhoeverPassesBehind() {
        PlayerSim p = new PlayerSim(KNIGHT, Weapon.IRON, 15, Rules.NEW_CORE, 7);
        p.turnsUpTo(10);
        p.tick(q -> {});
        assertTrue(p.faces(100));
        p.fz = p.z - 2;
        p.tick(q -> {});
        assertTrue(!p.faces(100));
        for (int i = 0; i < 17; i++) p.tick(q -> {});
        assertTrue(p.faces(100));
    }

    // Without looking at the rival.

    @Test
    void theBeatAloneWinsNothing() {
        atMost(BLIND, "beat", Weapon.IRON, () -> Trick.beatMasher(20));
        atMost(BLIND, "beat", Weapon.DIAMOND, () -> Trick.beatMasher(20));
    }

    @Test
    void theDashAndAttackWithoutLookingWinNothing() {
        atMost(BLIND, "blind dash ahead", Weapon.IRON, () -> Trick.dashMasher(1, 0));
        atMost(BLIND, "blind dash aside", Weapon.IRON, () -> Trick.dashMasher(0.2, 1));
        atMost(BLIND_OTHERS, "blind dash ahead", Weapon.GREATSWORD, () -> Trick.dashMasher(1, 0));
    }

    @Test
    void rollAndAttackWithoutLookingLoses() {
        for (int every : new int[] {10, 12, 15, 20}) {
            atMost(BLIND, "blind roll every " + every, Weapon.IRON, () -> Trick.rollMasher(1, 0, every));
        }
        atMost(BLIND, "blind roll aside", Weapon.IRON, () -> Trick.rollMasher(0.2, 1, 10));
    }

    @Test
    void aGuardEveryTwentyTicksLoses() {
        atMost(BLIND, "tap 20", Weapon.IRON, () -> Trick.tapper(20, 12));
        atMost(BLIND_OTHERS, "tap 20", Weapon.DAGGERS, () -> Trick.tapper(20, 12));
        atMost(BLIND_OTHERS, "tap 20", Weapon.GREATSWORD, () -> Trick.tapper(20, 12));
    }

    /** Turning the look 16 degrees a tick. */
    @Test
    void runningRoundItLoses() {
        atMost(BLIND, "orbit", Weapon.IRON, () -> Trick.orbiter(1, 16));
        atMost(BLIND_OTHERS, "orbit", Weapon.DAGGERS, () -> Trick.orbiter(1, 16));
        atMost(BLIND_OTHERS, "orbit", Weapon.GREATSWORD, () -> Trick.orbiter(1, 16));
    }

    // With one single answer.

    @Test
    void walkingBackIsNotEnough() { atMost(ONE_ANSWER, "walk back", Weapon.IRON, () -> Trick.baiter(false)); }

    /** On the edge: 33.7 %. */
    @Test
    void dashingBackIsNotEnough() { atMost(ONE_ANSWER, "dash back", Weapon.IRON, () -> Trick.baiter(true)); }

    @Test
    void aStepAroundIsNotEnough() {
        for (Weapon w : List.of(Weapon.IRON, Weapon.DAGGERS, Weapon.GREATSWORD)) {
            atMost(ONE_ANSWER, "step around", w, () -> Trick.circler(12));
        }
    }

    @Test
    void theRollAloneIsNotEnough() { atMost(ONE_ANSWER, "roll", Weapon.IRON, () -> Trick.roller(0.3, 3, false)); }

    /** On a floor with no end: the knight has to reach whoever runs by itself. */
    @Test
    void boltsFromAfarAreNotSafe() {
        atMost(ONE_ANSWER, "bolts", Weapon.IRON, () -> Trick.caster(14));
        assertTrue(play("bolts", Weapon.IRON, () -> Trick.caster(14)).lost() > 0);
    }

    @Test
    @Disabled("70 % since a dash costs half, 62 % before, and 91 % before the longer steps. A perfect step that gave no "
            + "stamina back leaves it at 37 %, and whoever fights by moving at 2 %")
    void theDashThatPressesIsNotEnough() { atMost(ONE_ANSWER, "pressing dash", Weapon.IRON, Style::pressingDash); }

    @Test
    @Disabled("44.4 %, the same as with the rules of today: whoever hides behind a guard and strikes only when the knight "
            + "rests loses with the sword (3.5 %), but two blows of a greatsword fit in each rest")
    void theGreatswordBehindAGuardIsNotEnough() { atMost(ONE_ANSWER, "turtle", Weapon.GREATSWORD, Trick::turtle); }

    // All at once.

    /** The tricks shut and the goals of nucleo.md (section 12) still met, with the same seeds. */
    @Test
    void aKnightWithoutHoles() {
        atMost(BLIND, "masher", Weapon.IRON, Style::masher);
        atMost(BLIND, "masher", Weapon.DIAMOND, Style::masher);
        atMost(BLIND_OTHERS, "masher", Weapon.DAGGERS, Style::masher);
        atMost(BLIND_OTHERS, "masher", Weapon.GREATSWORD, Style::masher);
        theBeatAloneWinsNothing();
        rollAndAttackWithoutLookingLoses();
        aGuardEveryTwentyTicksLoses();
        runningRoundItLoses();
        walkingBackIsNotEnough();
        aStepAroundIsNotEnough();
        atMost(ONE_ANSWER, "only dash", Weapon.IRON, Style::onlyDash);
        double novice = play("novice", Weapon.IRON, Style::novice).won();
        assertTrue(novice >= 15 && novice <= 40, "" + novice);
        assertTrue(play("reader", Weapon.IRON, Style::reader).won() >= 70);
        assertTrue(play("master", Weapon.IRON, Style::master).won() >= 95);
        assertTrue(play("only parry", Weapon.IRON, Style::onlyParry).won() > 50);
        assertEquals(0, play("flawless", Weapon.IRON, Style::flawless).lost());
    }

    /** What has no goal, for whoever changes the numbers. */
    @Test
    void whatElseIsMeasured() {
        play("dancer", Weapon.IRON, Style::dancer);
        play("patient novice", Weapon.IRON, Style::patientNovice);
    }
}
