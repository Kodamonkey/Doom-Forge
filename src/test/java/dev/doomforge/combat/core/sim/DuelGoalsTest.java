package dev.doomforge.combat.core.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.rival.core.KnightTuning;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/**
 * The six styles of nucleo.md (section 12) against the Rune Knight, in iron armour and with an iron sword unless it
 * says otherwise. Everything is seeded. A goal that is not met stays here, disabled, with what was measured.
 */
class DuelGoalsTest {
    private static final int DUELS = 2000;
    private static final Rival KNIGHT = KnightRival.defaults();

    enum Player {
        MASHER(Style::masher), NOVICE(Style::novice), READER(Style::reader), MASTER(Style::master),
        ONLY_DASH(Style::onlyDash), ONLY_PARRY(Style::onlyParry),
        /** Its goal is for the new bosses; against the Knight it is only measured. */
        DANCER(Style::dancer),
        /** The other way of playing three of them: only measured. */
        PATIENT_NOVICE(Style::patientNovice), PATIENT_MASTER(Style::patientMaster), PRESSING_DASH(Style::pressingDash);

        final Supplier<Style> style;

        Player(Supplier<Style> style) { this.style = style; }
    }

    private record Asked(Rival rival, Weapon weapon, Rules rules, Player player) {}

    private static final Map<Asked, DuelReport> PLAYED = new HashMap<>();

    private static DuelReport play(Rival rival, Weapon weapon, Rules rules, Player player) {
        return PLAYED.computeIfAbsent(new Asked(rival, weapon, rules, player),
                a -> DuelReport.of(rival, weapon, rules, DUELS, player.style));
    }

    private static DuelReport play(Player player) { return play(KNIGHT, Weapon.IRON, Rules.NEW_CORE, player); }

    private static DuelReport masher(Weapon weapon) { return play(KNIGHT, weapon, Rules.NEW_CORE, Player.MASHER); }

    /** The whole table, for whoever runs this with {@code -i}. */
    @Test
    void table() {
        StringBuilder out = new StringBuilder();
        for (Rules rules : new Rules[] {Rules.DUEL, Rules.UNSLOWED, Rules.TODAY, Rules.NEW_CORE}) {
            String name = rules == Rules.DUEL ? "duel" : rules == Rules.UNSLOWED ? "unslowed"
                    : rules == Rules.TODAY ? "today" : "new";
            out.append('\n').append(DuelReport.HEAD);
            boolean brief = rules == Rules.DUEL || rules == Rules.UNSLOWED; // The others last long, and come out as today.
            for (Player p : brief ? EnumSet.range(Player.MASHER, Player.MASTER) : EnumSet.allOf(Player.class)) {
                out.append('\n').append(play(KNIGHT, Weapon.IRON, rules, p).line(name + " " + p));
            }
            for (Weapon w : new Weapon[] {Weapon.STONE, Weapon.DIAMOND, Weapon.DAGGERS, Weapon.GREATSWORD}) {
                out.append('\n').append(play(KNIGHT, w, rules, Player.MASHER)
                        .line(name + " MASHER " + w.kind() + " " + w.damage()));
            }
            out.append('\n');
        }
        System.out.println(out);
    }

    /**
     * Both references. {@code Duel} brakes whoever strikes and the game does not: without the brake a masher stays in
     * the way of the whole chain and falls sooner, but one with daggers wins a duel in four. The reader does not notice.
     */
    @Test
    void whatTheBrakeOfDuelWasHiding() {
        both(Weapon.IRON, Player.MASHER, 1.1, 0);
        both(Weapon.DIAMOND, Player.MASHER, 14.5, 1.9);
        both(Weapon.DAGGERS, Player.MASHER, 0.1, 26.6);
        both(Weapon.IRON, Player.READER, 98.6, 98.6);
    }

    private static void both(Weapon weapon, Player player, double braked, double free) {
        assertEquals(braked, play(KNIGHT, weapon, Rules.DUEL, player).won(), 0.1);
        assertEquals(free, play(KNIGHT, weapon, Rules.UNSLOWED, player).won(), 0.1);
    }

    // The goals.

    @Test
    void whoeverOnlyStrikesLoses() {
        for (Weapon sword : new Weapon[] {Weapon.STONE, Weapon.IRON, Weapon.DIAMOND}) {
            assertTrue(masher(sword).won() <= 10, masher(sword).toString());
        }
        assertTrue(masher(Weapon.GREATSWORD).won() <= 25, masher(Weapon.GREATSWORD).toString());
    }

    @Test
    @Disabled("49.7 % of the duels. Without the brake of Duel it is 26.6 % with the rules of today already; the direct "
            + "critical on a broken rival adds most of the rest. See aKnightThatFollowsTheDash")
    void whoeverOnlyStrikesWithDaggersLoses() {
        assertTrue(masher(Weapon.DAGGERS).won() <= 25, masher(Weapon.DAGGERS).toString());
    }

    @Test
    void theNoviceWinsSometimes() {
        DuelReport novice = play(Player.NOVICE);
        assertTrue(novice.won() >= 15 && novice.won() <= 40, novice.toString());
    }

    @Test
    void theReaderWins() {
        DuelReport reader = play(Player.READER);
        assertTrue(reader.won() >= 70 && reader.winSeconds() >= 10 && reader.winSeconds() <= 60, reader.toString());
    }

    @Test
    void theMasterAlmostAlwaysWinsAndStillHasADuel() {
        DuelReport master = play(Player.MASTER);
        assertTrue(master.won() >= 95 && master.winSeconds() >= 10, master.toString());
        assertTrue(master.timed() >= 50, "It plays on the beat: " + master);
    }

    @Test
    @Disabled("89 % of the reader's time: 12.5 s against 14.1. It cannot be met along with the 10 s at least, for 70 % "
            + "of 14.1 is 9.9. No number tried for the perfect parry, up to 100 of posture and 60 ticks open, gave less than 77 %")
    void theMasterIsMuchFasterThanTheReader() {
        double share = play(Player.MASTER).winSeconds() / play(Player.READER).winSeconds();
        assertTrue(share <= 0.7, "" + share);
    }

    @Test
    @Disabled("96.8 % of the duels; with the rules of today, 87.7 %. The second and third slashes hardly follow whoever "
            + "dashed aside, and the rest of 16 ticks gives time to come back. See aKnightThatFollowsTheDash")
    void theDashAloneIsNotEnough() {
        assertTrue(play(Player.ONLY_DASH).won() <= 35, play(Player.ONLY_DASH).toString());
    }

    @Test
    void theParryAloneWinsSlowly() {
        DuelReport parry = play(Player.ONLY_PARRY);
        assertTrue(parry.won() > 50, parry.toString());
        assertTrue(parry.winSeconds() >= 1.5 * play(Player.READER).winSeconds(), parry.toString());
    }

    /** Rule 9: every blow of the knight can be answered from the ground, whatever the rules. */
    @Test
    void nothingIsUnavoidable() {
        DuelReport r = DuelReport.of(KNIGHT, Weapon.IRON, Rules.NEW_CORE, 500, Style::flawless);
        assertEquals(Map.of(), r.hurtBy());
        assertEquals(100, r.won());
    }

    /**
     * Measure 15. A press refused for want of stamina is told to the player at once
     * (nucleo-tiempos.md), so it is no lost one: it counts apart, as {@code tired}.
     */
    @ParameterizedTest
    @EnumSource(value = Player.class, names = {"MASHER", "READER", "MASTER", "ONLY_DASH", "ONLY_PARRY", "DANCER"})
    void almostNoPressIsLost(Player player) {
        assertTrue(play(player).unanswered() <= 2, play(player).toString());
    }

    @Test
    @Disabled("3.1 %, all of them clicks after a hit that bounced or was parried: the next one waits until 6 or 8 ticks "
            + "after the end of that one, and a click is kept for 6")
    void theNoviceLosesAlmostNoPress() { almostNoPressIsLost(Player.NOVICE); }

    /**
     * The smallest change found for the dash alone and the daggers: the second and third slashes step 1.6 blocks and
     * not 0.8, and the knight rests 9 ticks and not 16. It was chosen with other seeds than these. It is no full answer:
     * a dash that also presses still wins (about 80 %), and the novice who waits for openings falls to one duel in 20.
     */
    @Test
    void aKnightThatFollowsTheDash() {
        Rival knight = following();
        Rules rules = Rules.NEW_CORE;
        assertTrue(fresh(knight, Weapon.IRON, rules, Style::onlyDash).won() <= 35);
        assertTrue(fresh(knight, Weapon.DAGGERS, rules, Style::masher).won() <= 25);
        assertTrue(fresh(knight, Weapon.IRON, rules, Style::masher).won() <= 10);
        double novice = fresh(knight, Weapon.IRON, rules, Style::novice).won();
        assertTrue(novice >= 15 && novice <= 40, "" + novice);
        DuelReport reader = fresh(knight, Weapon.IRON, rules, Style::reader);
        assertTrue(reader.won() >= 70 && reader.winSeconds() >= 10, reader.toString());
        DuelReport master = fresh(knight, Weapon.IRON, rules, Style::master);
        assertTrue(master.won() >= 95 && master.winSeconds() >= 10, master.toString());
        assertTrue(fresh(knight, Weapon.IRON, rules, Style::onlyParry).winSeconds() >= 1.5 * reader.winSeconds());
    }

    /** To stop also the dash that presses, the perfect step has to give no stamina. The dancer pays for it. */
    @Test
    void andAPerfectStepThatGivesNoStamina() {
        Rewards d = Rewards.DESIGN;
        Rules rules = new Rules(true, false, false, false, new Rewards(d.parryPosture(), d.perfectPosture(),
                d.parryStamina(), d.perfectStamina(), 0, d.stepRests(), d.stepPosture(), d.stepOpens(),
                d.stepIntoThrust(), d.rollCost()));
        assertTrue(fresh(following(), Weapon.IRON, rules, Style::onlyDash).won() <= 35);
        assertTrue(fresh(following(), Weapon.IRON, rules, Style::pressingDash).won() <= 35);
        assertTrue(fresh(following(), Weapon.IRON, rules, Style::dancer).won() <= 10);
    }

    private static Rival following() {
        KnightTuning today = KnightTuning.defaults();
        KnightTuning.Slashes s = today.slashes();
        return new KnightRival(today.withSlashes(new KnightTuning.Slashes(s.reach(), s.lunge(), 1.6, s.damage(),
                s.firstWindup(), s.nextWindup(), 9, s.longest(), s.pauseMin(), s.pauseMax())));
    }

    private static DuelReport fresh(Rival rival, Weapon weapon, Rules rules, Supplier<Style> style) {
        DuelReport r = DuelReport.of(rival, weapon, rules, 400_000, DUELS, style);
        System.out.println(r.line("fresh seeds " + weapon.kind()));
        return r;
    }
}
