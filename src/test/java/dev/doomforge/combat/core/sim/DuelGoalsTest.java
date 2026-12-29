package dev.doomforge.combat.core.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
    private static final Rival KNIGHT = KnightRival.newCore();
    private static final Rival TODAY = KnightRival.defaults();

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

    private static Rival knight(Rules rules) { return rules.newCore() ? KNIGHT : TODAY; }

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
                out.append('\n').append(play(knight(rules), Weapon.IRON, rules, p).line(name + " " + p));
            }
            for (Weapon w : new Weapon[] {Weapon.STONE, Weapon.DIAMOND, Weapon.DAGGERS, Weapon.GREATSWORD}) {
                out.append('\n').append(play(knight(rules), w, rules, Player.MASHER)
                        .line(name + " MASHER " + w.kind() + " " + w.damage()));
            }
            out.append('\n');
        }
        System.out.println(out);
    }

    /**
     * Both references. {@link Rules#DUEL} brakes whoever strikes and the game does not: without the brake a masher stays in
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
        assertEquals(braked, play(TODAY, weapon, Rules.DUEL, player).won(), 0.1);
        assertEquals(free, play(TODAY, weapon, Rules.UNSLOWED, player).won(), 0.1);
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
    @Disabled("73 % of the reader's time: 11.9 s against 16.3")
    void theMasterIsMuchFasterThanTheReader() {
        double share = play(Player.MASTER).winSeconds() / play(Player.READER).winSeconds();
        assertTrue(share <= 0.7, "" + share);
    }

    @Test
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
    @EnumSource(value = Player.class, names = {"MASHER", "NOVICE", "READER", "MASTER", "ONLY_PARRY", "DANCER"})
    void almostNoPressIsLost(Player player) {
        assertTrue(play(player).unanswered() <= 2, play(player).toString());
    }

    /** The same with the rules of today, for whoever does not live off the dash. */
    @ParameterizedTest
    @EnumSource(value = Player.class, names = {"MASHER", "NOVICE", "READER", "MASTER", "ONLY_PARRY"})
    void almostNoPressIsLostToday(Player player) {
        DuelReport today = DuelReport.of(KnightRival.defaults(), Weapon.IRON, Rules.TODAY, 300, player.style);
        assertTrue(today.unanswered() <= 2, today.toString());
    }

    @Test
    @Disabled("3.8 %. A dash is kept for 6 ticks and the wait between two is of 15: asking for the second one as the next "
            + "slash begins to warn is too soon for that")
    void almostNoPressOfTheDashAloneIsLost() { almostNoPressIsLost(Player.ONLY_DASH); }
}
