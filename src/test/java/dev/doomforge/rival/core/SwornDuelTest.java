package dev.doomforge.rival.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.combat.core.sim.Gear;
import dev.doomforge.combat.core.sim.OrenRival;
import dev.doomforge.combat.core.sim.PlayerSim;
import dev.doomforge.combat.core.sim.Rival;
import dev.doomforge.combat.core.sim.Rules;
import dev.doomforge.combat.core.sim.Style;
import dev.doomforge.combat.core.sim.Weapon;
import dev.doomforge.combat.core.sim.YsraRival;
import java.util.Arrays;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;

/**
 * Whether Oren and Ysra are what a guardian should be: a longer and harder duel than any rival's, and a fair one. With
 * the rules of today as {@link Rules#DUEL} plays them.
 */
class SwornDuelTest {
    private static final int DUELS = 2000;

    /** @param won percentage; {@code quick} and {@code slow}, seconds that one won duel in ten does not reach or goes beyond */
    record Score(double won, double seconds, double quick, double slow, Map<String, Integer> hurtBy, double breaks,
            double special) {}

    private static Score play(Rival rival, Weapon weapon, int count, Supplier<Style> style) {
        int won = 0;
        double[] seconds = new double[count];
        int wins = 0;
        double breaks = 0;
        double special = 0;
        Map<String, Integer> hurtBy = new TreeMap<>();
        for (int i = 0; i < count; i++) {
            PlayerSim p = new PlayerSim(rival, Gear.IRON.with(weapon), Rules.DUEL, i * 7919L);
            if (p.run(style.get())) {
                won++;
                seconds[wins++] = p.ticks() / 20.0;
            }
            breaks += p.tally.breaks;
            special += p.tally.special;
            p.tally.hurtBy.forEach((id, times) -> hurtBy.merge(id, times, Integer::sum));
        }
        double[] sorted = Arrays.copyOf(seconds, wins);
        Arrays.sort(sorted);
        return new Score(100.0 * won / count, Arrays.stream(sorted).average().orElse(0), wins == 0 ? 0 : sorted[wins / 10],
                wins == 0 ? 0 : sorted[wins * 9 / 10], hurtBy, breaks / count, special / count);
    }

    private static Score oren(Weapon weapon, int count, Supplier<Style> style) {
        return play(OrenRival.defaults(), weapon, count, style);
    }

    private static Score ysra(Weapon weapon, int count, Supplier<Style> style) {
        return play(YsraRival.defaults(), weapon, count, style);
    }

    /** Fails one time in six, and has learnt to keep going one way while something flies. */
    private static Style reader() { return Style.reader().steady(); }

    private static void isADuel(Score s) {
        assertTrue(s.won >= 75 && s.won <= 95, s.toString());
        assertTrue(s.seconds >= 60 && s.seconds <= 150, s.toString());
        assertTrue(s.slow <= 180, s.toString());
    }

    /** What each duel came to when the simulator was another ({@code Duel}): the same seeds, to the last tick. */
    private static void asBefore(Score s, double won, double seconds, double breaks, double special) {
        assertEquals(won, s.won, 1e-9, s.toString());
        assertEquals(seconds, s.seconds, 1e-9, s.toString());
        assertEquals(breaks, s.breaks, 1e-9, s.toString());
        assertEquals(special, s.special, 1e-9, s.toString());
    }

    @Test
    void whoeverReadsOrenWinsAndHasToWorkForIt() {
        Score s = oren(Weapon.IRON, DUELS, SwornDuelTest::reader);
        System.out.println("oren reader " + s);
        asBefore(s, 82.25, 67.92252279635258, 4.07, 1.209);
        isADuel(s);
        assertTrue(s.breaks >= 3, "It is the parry that brings him to his knees: " + s);
        assertTrue(s.special >= 0.9, "Everybody gets to see the oath: " + s);
    }

    @Test
    void whoeverReadsYsraWinsAndHasToWorkForIt() {
        Score s = ysra(Weapon.IRON, DUELS, SwornDuelTest::reader);
        System.out.println("ysra reader " + s);
        asBefore(s, 77.7, 110.44777992277993, 0, 6.639);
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
        Score o = oren(Weapon.IRON, 1000, () -> Style.reader(3).steady());
        Score y = ysra(Weapon.IRON, 1000, () -> Style.reader(3).steady());
        System.out.println("oren average " + o);
        System.out.println("ysra average " + y);
        asBefore(o, 47, 66.97936170212766, 3.299, 0.964);
        asBefore(y, 82.6, 102.09473365617433, 0, 6.566);
        assertTrue(o.won > 35 && o.won < 80, o.toString());
        assertTrue(y.won > 35, y.toString());
    }

    @Test
    void whoeverOnlyStrikesLoses() {
        for (Weapon weapon : new Weapon[] {Weapon.STONE, Weapon.IRON, Weapon.DIAMOND, Weapon.DAGGERS, Weapon.GREATSWORD}) {
            double most = weapon == Weapon.IRON ? 10 : 25;
            Score o = oren(weapon, 1000, Style::masher);
            Score y = ysra(weapon, 1000, Style::masher);
            System.out.println("masher " + weapon + " oren " + o.won + " ysra " + y.won);
            assertTrue(o.won <= most, weapon + ": " + o);
            assertTrue(y.won <= most, weapon + ": " + y);
        }
    }

    @Test
    void nothingEitherOfThemDoesIsUnavoidable() {
        for (Score s : new Score[] {oren(Weapon.IRON, 500, Style::flawless), ysra(Weapon.IRON, 500, Style::flawless)}) {
            System.out.println("flawless " + s);
            assertEquals(Map.of(), s.hurtBy);
            assertEquals(100, s.won);
        }
    }
}
