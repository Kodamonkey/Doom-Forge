package dev.doomforge.rival.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.rival.core.Duel.Style;
import dev.doomforge.rival.core.Duel.Weapon;
import java.util.Arrays;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.LongFunction;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;

/** Whether Oren and Ysra are what a guardian should be: a longer and harder duel than any rival's, and a fair one. */
class SwornDuelTest {
    private static final int DUELS = 2000;
    private static final float IRON_ARMOR = 15;

    /** @param won percentage; {@code quick} and {@code slow}, seconds that one won duel in ten does not reach or goes beyond */
    record Score(double won, double seconds, double quick, double slow, Map<String, Integer> hurtBy, double breaks,
            double special) {}

    private static Score play(LongFunction<Duel> duels, int count, Supplier<Style> style) {
        int won = 0;
        double[] seconds = new double[count];
        int wins = 0;
        double breaks = 0;
        double special = 0;
        Map<String, Integer> hurtBy = new TreeMap<>();
        for (int i = 0; i < count; i++) {
            Duel d = duels.apply(i * 7919L);
            if (d.run(style.get())) {
                won++;
                seconds[wins++] = (d.now - 1000) / 20.0;
            }
            breaks += d.breaks;
            special += d.oaths + d.blinks;
            d.hurtBy.forEach((id, times) -> hurtBy.merge(id, times, Integer::sum));
        }
        double[] sorted = Arrays.copyOf(seconds, wins);
        Arrays.sort(sorted);
        return new Score(100.0 * won / count, Arrays.stream(sorted).average().orElse(0), wins == 0 ? 0 : sorted[wins / 10],
                wins == 0 ? 0 : sorted[wins * 9 / 10], hurtBy, breaks / count, special / count);
    }

    private static Score oren(Weapon weapon, int count, Supplier<Style> style) {
        return play(seed -> Duel.oren(OrenTuning.defaults(), weapon, IRON_ARMOR, seed), count, style);
    }

    private static Score ysra(Weapon weapon, int count, Supplier<Style> style) {
        return play(seed -> Duel.ysra(YsraTuning.defaults(), weapon, IRON_ARMOR, seed), count, style);
    }

    /** Fails one time in six, and has learnt to keep going one way while something flies. */
    private static Style reader() { return new Styles.Reader(6, true); }

    private static void isADuel(Score s) {
        assertTrue(s.won >= 75 && s.won <= 95, s.toString());
        assertTrue(s.seconds >= 60 && s.seconds <= 150, s.toString());
        assertTrue(s.slow <= 180, s.toString());
    }

    @Test
    void whoeverReadsOrenWinsAndHasToWorkForIt() {
        Score s = oren(Weapon.IRON, DUELS, SwornDuelTest::reader);
        System.out.println("oren reader " + s);
        isADuel(s);
        assertTrue(s.breaks >= 3, "It is the parry that brings him to his knees: " + s);
        assertTrue(s.special >= 0.9, "Everybody gets to see the oath: " + s);
    }

    @Test
    void whoeverReadsYsraWinsAndHasToWorkForIt() {
        Score s = ysra(Weapon.IRON, DUELS, SwornDuelTest::reader);
        System.out.println("ysra reader " + s);
        isADuel(s);
        assertTrue(s.special >= 4, "She goes from pillar to pillar: " + s);
    }

    /** Better steel makes it shorter, not another fight. */
    @Test
    void aBetterSwordHelps() {
        assertTrue(oren(Weapon.DIAMOND, 500, SwornDuelTest::reader).won >= 80);
        assertTrue(ysra(Weapon.DIAMOND, 500, SwornDuelTest::reader).won >= 75);
    }

    /** Harder than the knight, whom this one beats nine times out of ten without a flask. */
    @Test
    void whoeverFailsOneTimeInThreeHasAFightOnTheirHands() {
        Score o = oren(Weapon.IRON, 1000, () -> new Styles.Reader(3, true));
        Score y = ysra(Weapon.IRON, 1000, () -> new Styles.Reader(3, true));
        System.out.println("oren average " + o);
        System.out.println("ysra average " + y);
        assertTrue(o.won > 35 && o.won < 80, o.toString());
        assertTrue(y.won > 35, y.toString());
    }

    @Test
    void whoeverOnlyStrikesLoses() {
        for (Weapon weapon : new Weapon[] {Weapon.STONE, Weapon.IRON, Weapon.DIAMOND, Weapon.DAGGERS, Weapon.GREATSWORD}) {
            double most = weapon == Weapon.IRON ? 10 : 25;
            Score o = oren(weapon, 1000, Styles::masher);
            Score y = ysra(weapon, 1000, Styles::masher);
            System.out.println("masher " + weapon + " oren " + o.won + " ysra " + y.won);
            assertTrue(o.won <= most, weapon + ": " + o);
            assertTrue(y.won <= most, weapon + ": " + y);
        }
    }

    @Test
    void nothingEitherOfThemDoesIsUnavoidable() {
        for (Score s : new Score[] {oren(Weapon.IRON, 500, Styles.Flawless::new), ysra(Weapon.IRON, 500, Styles.Flawless::new)}) {
            System.out.println("flawless " + s);
            assertEquals(Map.of(), s.hurtBy);
            assertEquals(100, s.won);
        }
    }
}
