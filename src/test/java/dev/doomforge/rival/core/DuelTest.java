package dev.doomforge.rival.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.rival.core.Duel.Style;
import dev.doomforge.rival.core.Duel.Weapon;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;

/**
 * Whether the numbers make the fight that the design wants (section 14): whoever reads wins and whoever only strikes
 * does not. Everything is seeded, so it always comes out the same.
 */
class DuelTest {
    private static final int DUELS = 2000;
    private static final float IRON_ARMOR = 15;

    /** @param won percentage */
    record Score(double won, double seconds, Map<String, Integer> hurtBy, int parriedBack, int breaks) {}

    static Score play(boolean knight, Weapon weapon, int duels, Supplier<Style> style) {
        int won = 0;
        long ticks = 0;
        int parried = 0;
        int breaks = 0;
        Map<String, Integer> hurtBy = new TreeMap<>();
        for (int i = 0; i < duels; i++) {
            Duel d = new Duel(knight, weapon, IRON_ARMOR, i * 7919L);
            won += d.run(style.get()) ? 1 : 0;
            ticks += d.now - 1000;
            parried += d.parriedBack;
            breaks += d.breaks;
            d.hurtBy.forEach((id, times) -> hurtBy.merge(id, times, Integer::sum));
        }
        return new Score(100.0 * won / duels, ticks / 20.0 / duels, hurtBy, parried, breaks);
    }

    private static void loses(boolean knight, Weapon weapon, double most) {
        Score s = play(knight, weapon, DUELS, Styles::masher);
        assertTrue(s.won <= most, weapon + ": " + s);
    }

    @Test
    void whoeverReadsTheKnightWins() {
        Score s = play(true, Weapon.IRON, DUELS, () -> new Styles.Reader(6));
        assertTrue(s.won >= 70, s.toString());
        assertTrue(s.breaks >= DUELS, "The parry takes its posture away: " + s);
    }

    @Test
    void whoeverReadsTheArcanistWins() {
        Score s = play(false, Weapon.IRON, DUELS, () -> new Styles.Reader(6));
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
        Score s = play(true, Weapon.IRON, 500, Styles.Flawless::new);
        assertEquals(Map.of(), s.hurtBy);
        assertEquals(100, s.won);
        assertTrue(s.parriedBack > 20, "Not even after one of its parries: " + s);
    }

    @Test
    void nothingTheArcanistDoesIsUnavoidable() {
        Score s = play(false, Weapon.IRON, 500, Styles.Flawless::new);
        assertEquals(Map.of(), s.hurtBy);
        assertEquals(100, s.won);
    }

    @Test
    void aDuelLastsLongEnoughToBeOneAndNotForEver() {
        for (boolean knight : new boolean[] {true, false}) {
            Score s = play(knight, Weapon.IRON, 500, () -> new Styles.Reader(6));
            assertTrue(s.seconds > 10 && s.seconds < 60, s.toString());
        }
    }
}
