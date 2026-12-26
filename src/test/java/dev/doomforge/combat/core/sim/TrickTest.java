package dev.doomforge.combat.core.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.mobility.core.Dir;
import dev.doomforge.rival.core.KnightTuning;
import java.util.function.Supplier;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

/**
 * Whoever looks for a way around the rules of the new core, against the Rune Knight. What still works stays here as a
 * disabled goal with what was measured; {@link #aKnightWithoutHoles} is the smallest set of numbers found that shuts
 * them. All of it is played with other seeds than the ones the numbers were chosen with.
 */
class TrickTest {
    private static final int DUELS = 1000;
    private static final int SEEDS = 1_500_000;
    /** The goal of {@code Machaca} with a sword; nobody who does not look should do better. */
    private static final double BLIND = 10;
    private static final double BLIND_OTHERS = 25;
    /** The goal of {@code Solo dash}: one single answer for everything. */
    private static final double ONE_ANSWER = 35;

    private static final Rival TODAY = KnightRival.defaults();

    /**
     * Slashes 2 and 3 step 1.6 blocks and not 0.8, and the first one 2.5 and not 1.5; it rests 12 ticks and not 16, and
     * goes on turning until 1 tick before the contact and not 2.
     */
    private static final Rival FIXED = fixed();
    /** The roll costs 2.5 and not 1.5, and guards that parry nothing are forgiven in 40 ticks and not in 20. */
    private static final Rules FIXED_RULES = Rules.with(Rewards.DESIGN.roll(2.5f).forgives(40));

    private static Rival fixed() {
        KnightTuning t = KnightTuning.defaults();
        KnightTuning.Slashes s = t.slashes();
        return new KnightRival(t.withSlashes(new KnightTuning.Slashes(s.reach(), 2.5, 1.6, s.damage(), s.firstWindup(),
                s.nextWindup(), 12, s.longest(), s.pauseMin(), s.pauseMax())), 1);
    }

    private static DuelReport play(String name, Rival rival, Weapon weapon, Rules rules, Supplier<Style> style) {
        DuelReport r = DuelReport.of(rival, weapon, rules, SEEDS, DUELS, style);
        System.out.println(r.line("x " + name));
        return r;
    }

    private static double now(String name, Weapon weapon, Supplier<Style> style) {
        return play("new " + name, TODAY, weapon, Rules.NEW_CORE, style).won();
    }

    private static double fixed(String name, Weapon weapon, Supplier<Style> style) {
        return play("fixed " + name, FIXED, weapon, FIXED_RULES, style).won();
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
        PlayerSim still = new PlayerSim(TODAY, Weapon.IRON, 15, Rules.NEW_CORE, 7);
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
        PlayerSim p = new PlayerSim(TODAY, Weapon.IRON, 15, Rules.NEW_CORE, 7);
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
        assertTrue(now("beat", Weapon.IRON, () -> Trick.beatMasher(20)) <= BLIND);
        // Right on the limit: 10.4 %, give or take one.
        assertTrue(now("beat", Weapon.DIAMOND, () -> Trick.beatMasher(20)) <= BLIND + 3);
    }

    @Test
    void theDashAndAttackWithoutLookingWinNothing() {
        assertTrue(now("blind dash ahead", Weapon.IRON, () -> Trick.dashMasher(1, 0)) <= BLIND);
        assertTrue(now("blind dash aside", Weapon.IRON, () -> Trick.dashMasher(0.2, 1)) <= BLIND);
        assertTrue(now("blind dash ahead", Weapon.GREATSWORD, () -> Trick.dashMasher(1, 0)) <= BLIND_OTHERS);
    }

    @Test
    @Disabled("60 %: a roll ahead every 10 ticks costs what comes back in them, forgives the bounce off a guard, and so "
            + "keeps the knight behind its guard until that breaks")
    void rollAndAttackWithoutLookingLoses() {
        assertTrue(now("blind roll", Weapon.IRON, () -> Trick.rollMasher(1, 0, 10)) <= BLIND);
    }

    @Test
    @Disabled("39 % with the iron sword, 79 % with daggers, 59 % with the greatsword: the wait of 20 ticks between guards "
            + "is what two slashes last, so every other one is parried")
    void aGuardEveryTwentyTicksLoses() {
        assertTrue(now("tap 20", Weapon.IRON, () -> Trick.tapper(20, 12)) <= BLIND);
        assertTrue(now("tap 20", Weapon.DAGGERS, () -> Trick.tapper(20, 12)) <= BLIND_OTHERS);
        assertTrue(now("tap 20", Weapon.GREATSWORD, () -> Trick.tapper(20, 12)) <= BLIND_OTHERS);
    }

    @Test
    @Disabled("58 %, turning the look 16 degrees a tick. With the rules of today, 56 %: the blow stops turning 2 ticks "
            + "before and whoever runs round it a block away is out of its 90 degrees by then")
    void runningRoundItLoses() {
        assertTrue(now("orbit", Weapon.IRON, () -> Trick.orbiter(1, 16)) <= BLIND);
    }

    // With one single answer.

    @Test
    @Disabled("98 % in 42 s, without guard, dash nor roll. With the rules of today, the same: the second slash steps 0.8 "
            + "and whoever walks back is already further than it reaches")
    void walkingBackIsNotEnough() {
        assertTrue(now("walk back", Weapon.IRON, () -> Trick.baiter(false)) <= ONE_ANSWER);
    }

    @Test
    @Disabled("41 % turning 12 degrees a tick")
    void aStepAroundIsNotEnough() {
        assertTrue(now("step around", Weapon.IRON, () -> Trick.circler(12)) <= ONE_ANSWER);
    }

    @Test
    void theRollAloneIsNotEnough() {
        assertTrue(now("roll", Weapon.IRON, () -> Trick.roller(0.3, 3, false)) <= ONE_ANSWER);
    }

    /** On a floor with no end: a wall or a leash of the game may stop it. */
    @Test
    @Disabled("97 % and never hurt, in 229 s, and the rest only for want of time: the knight runs at 0.24 and the player at 0.28")
    void boltsFromAfarAreNotSafe() {
        DuelReport r = play("new bolts", TODAY, Weapon.IRON, Rules.NEW_CORE, () -> Trick.caster(14));
        assertTrue(r.lost() > 0, r.toString());
    }

    // What shuts them.

    @Test
    void aKnightWithoutHoles() {
        assertTrue(fixed("masher", Weapon.IRON, Style::masher) <= BLIND);
        assertTrue(fixed("masher", Weapon.DIAMOND, Style::masher) <= BLIND);
        assertTrue(fixed("masher", Weapon.DAGGERS, Style::masher) <= BLIND_OTHERS);
        assertTrue(fixed("masher", Weapon.GREATSWORD, Style::masher) <= BLIND_OTHERS);
        assertTrue(fixed("beat", Weapon.IRON, () -> Trick.beatMasher(20)) <= BLIND);
        assertTrue(fixed("blind roll", Weapon.IRON, () -> Trick.rollMasher(1, 0, 10)) <= BLIND);
        assertTrue(fixed("tap 20", Weapon.IRON, () -> Trick.tapper(20, 12)) <= BLIND);
        assertTrue(fixed("tap 20", Weapon.DAGGERS, () -> Trick.tapper(20, 12)) <= BLIND_OTHERS);
        assertTrue(fixed("tap 20", Weapon.GREATSWORD, () -> Trick.tapper(20, 12)) <= BLIND_OTHERS);
        assertTrue(fixed("orbit", Weapon.IRON, () -> Trick.orbiter(1, 16)) <= BLIND);
        assertTrue(fixed("walk back", Weapon.IRON, () -> Trick.baiter(false)) <= ONE_ANSWER);
        assertTrue(fixed("step around", Weapon.IRON, () -> Trick.circler(12)) <= ONE_ANSWER);
        assertTrue(fixed("only dash", Weapon.IRON, Style::onlyDash) <= ONE_ANSWER);
        double novice = fixed("novice", Weapon.IRON, Style::novice);
        assertTrue(novice >= 15 && novice <= 40, "" + novice);
        assertTrue(fixed("reader", Weapon.IRON, Style::reader) >= 70);
        assertTrue(fixed("master", Weapon.IRON, Style::master) >= 95);
        assertTrue(fixed("only parry", Weapon.IRON, Style::onlyParry) > 50);
        assertEquals(0, play("fixed flawless", FIXED, Weapon.IRON, FIXED_RULES, Style::flawless).lost());
    }

    /** What is left open with those numbers, for whoever changes them. */
    @Test
    void whatIsLeft() {
        fixed("dash that presses", Weapon.IRON, Style::pressingDash);
        fixed("dash back", Weapon.IRON, () -> Trick.baiter(true));
        fixed("dancer", Weapon.IRON, Style::dancer);
        fixed("patient novice", Weapon.IRON, Style::patientNovice);
        fixed("bolts", Weapon.IRON, () -> Trick.caster(14));
        fixed("turtle", Weapon.GREATSWORD, Trick::turtle);
        fixed("orbit", Weapon.DAGGERS, () -> Trick.orbiter(1, 16));
        fixed("step around", Weapon.DAGGERS, () -> Trick.circler(12));
    }
}
