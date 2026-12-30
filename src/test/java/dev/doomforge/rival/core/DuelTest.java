package dev.doomforge.rival.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.combat.core.sim.ArcanistRival;
import dev.doomforge.combat.core.sim.KnightRival;
import dev.doomforge.combat.core.sim.PlayerSim;
import dev.doomforge.combat.core.sim.Rules;
import dev.doomforge.combat.core.sim.Style;
import dev.doomforge.combat.core.sim.Weapon;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Whether the numbers make the fight that the design wants (section 14): whoever reads wins and whoever only strikes
 * does not. Everything is seeded, so it always comes out the same. With the rules of today as {@link Rules#DUEL} plays them.
 */
class DuelTest {
    private static final int DUELS = 2000;
    private static final float IRON_ARMOR = 15;

    /** @param won percentage; {@code ticks} and {@code left}, health, of all of them together */
    record Score(double won, double seconds, Map<String, Integer> hurtBy, int parriedBack, int breaks, long ticks,
            double left) {}

    static Score play(boolean knight, Weapon weapon, int duels, Supplier<Style> style) {
        int won = 0;
        long ticks = 0;
        double left = 0;
        int parried = 0;
        int breaks = 0;
        Map<String, Integer> hurtBy = new TreeMap<>();
        for (int i = 0; i < duels; i++) {
            PlayerSim p = new PlayerSim(knight ? KnightRival.defaults() : ArcanistRival.defaults(), weapon, IRON_ARMOR, Rules.DUEL,
                    i * 7919L);
            won += p.run(style.get()) ? 1 : 0;
            ticks += p.ticks();
            left += p.health();
            parried += p.tally.parriedBack;
            breaks += p.tally.breaks;
            p.tally.hurtBy.forEach((id, times) -> hurtBy.merge(id, times, Integer::sum));
        }
        return new Score(100.0 * won / duels, ticks / 20.0 / duels, hurtBy, parried, breaks, ticks, left);
    }

    private static void loses(boolean knight, Weapon weapon, double most) {
        Score s = play(knight, weapon, DUELS, Style::masher);
        assertTrue(s.won <= most, weapon + ": " + s);
    }

    @Test
    void whoeverReadsTheKnightWins() {
        Score s = play(true, Weapon.IRON, DUELS, Style::reader);
        assertTrue(s.won >= 70, s.toString());
        assertTrue(s.breaks >= DUELS, "The parry takes its posture away: " + s);
    }

    @Test
    void whoeverReadsTheArcanistWins() {
        Score s = play(false, Weapon.IRON, DUELS, Style::reader);
        assertTrue(s.won >= 70, s.toString());
    }

    @Test
    void whoeverOnlyStrikesTheKnightLoses() {
        loses(true, Weapon.IRON, 10);
        loses(true, Weapon.STONE, 25);
        loses(true, Weapon.DIAMOND, 25);
        loses(true, Weapon.DAGGERS, 25);
        loses(true, Weapon.GREATSWORD, 25);
    }

    @Test
    void whoeverOnlyStrikesTheArcanistLoses() {
        loses(false, Weapon.IRON, 10);
        loses(false, Weapon.STONE, 25);
        loses(false, Weapon.DIAMOND, 25);
        loses(false, Weapon.DAGGERS, 25);
        loses(false, Weapon.GREATSWORD, 25);
    }

    @Test
    void nothingTheKnightDoesIsUnavoidable() {
        Score s = play(true, Weapon.IRON, 500, Style::flawless);
        assertEquals(Map.of(), s.hurtBy);
        assertEquals(100, s.won);
        assertTrue(s.parriedBack > 20, "Not even after one of its parries: " + s);
    }

    @Test
    void nothingTheArcanistDoesIsUnavoidable() {
        Score s = play(false, Weapon.IRON, 500, Style::flawless);
        assertEquals(Map.of(), s.hurtBy);
        assertEquals(100, s.won);
    }

    /**
     * What 2000 duels add up to, to the last tick and bit of health, as they were when the simulator was another
     * ({@code Duel}). Whoever changes a rule of today, or how it is simulated, sees it here first.
     */
    @ParameterizedTest
    @CsvSource({
            "true, IRON, true, 1972, 644652, 59, 3959, 31474.980949878693",
            "true, IRON, false, 21, 357270, 968, 326, -3491.218107700348",
            "true, DAGGERS, true, 1972, 682786, 0, 3965, 31115.640870571136",
            "true, DAGGERS, false, 1, 396291, 0, 1277, -4990.758099555969",
            "true, GREATSWORD, true, 1991, 466363, 22, 2394, 33404.360630989075",
            "true, GREATSWORD, false, 0, 241038, 416, 0, -4045.258351802826",
            "false, IRON, true, 1907, 909539, 0, 0, 22002.48385119438",
            "false, IRON, false, 0, 619224, 0, 0, -3050.415303707123",
            "false, DAGGERS, true, 1900, 850726, 0, 0, 18704.06388616562",
            "false, DAGGERS, false, 0, 580025, 0, 0, -3038.9754753112793",
            "false, GREATSWORD, true, 2000, 691228, 0, 0, 30457.16255378723",
            "false, GREATSWORD, false, 0, 531790, 0, 0, -3989.2752418518066"})
    void theDuelsAreThoseOfBefore(boolean knight, String weapon, boolean reads, int won, long ticks, int parriedBack, int breaks,
            double left) {
        Weapon with = switch (weapon) {
            case "DAGGERS" -> Weapon.DAGGERS;
            case "GREATSWORD" -> Weapon.GREATSWORD;
            default -> Weapon.IRON;
        };
        Score s = play(knight, with, DUELS, reads ? Style::reader : Style::masher);
        assertEquals(won, Math.round(s.won * DUELS / 100), "won");
        assertEquals(ticks, s.ticks, "ticks");
        assertEquals(parriedBack, s.parriedBack, "parried back");
        assertEquals(breaks, s.breaks, "breaks");
        assertEquals(left, s.left, "health left, of all of them");
    }

    @Test
    void aDuelLastsLongEnoughToBeOneAndNotForEver() {
        for (boolean knight : new boolean[] {true, false}) {
            Score s = play(knight, Weapon.IRON, 500, Style::reader);
            assertTrue(s.seconds > 10 && s.seconds < 60, s.toString());
        }
    }
}
