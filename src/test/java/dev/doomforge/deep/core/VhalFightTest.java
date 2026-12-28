package dev.doomforge.deep.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.combat.core.sim.Straw.Result;
import dev.doomforge.combat.core.sim.Straw.Skill;
import dev.doomforge.combat.core.sim.VhalStraw;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/**
 * Whole fights, played by a player of straw. See {@link VhalStraw}. They are those of before the simulators became one:
 * the same fights, to the last tick.
 */
class VhalFightTest {
    private static final int FIGHTS = 200;
    /** Damage of the sword of the forge, with some temper. */
    private static final double SWORD = 8.6;

    private record Asked(Skill skill, double weapon, int echo) {}

    private static final Map<Asked, List<Result>> PLAYED = new HashMap<>();

    private static List<Result> play(Skill skill, double weapon, int echo) {
        return PLAYED.computeIfAbsent(new Asked(skill, weapon, echo),
                a -> IntStream.range(0, FIGHTS).mapToObj(i -> VhalStraw.fight(skill, 1000 + i, weapon, echo)).toList());
    }

    private static double wins(List<Result> all) {
        return all.stream().filter(Result::won).count() / (double) all.size();
    }

    private static double middle(List<Result> all) {
        List<Double> times = new ArrayList<>(all.stream().filter(Result::won).map(Result::minutes).toList());
        Collections.sort(times);
        return times.get(times.size() / 2);
    }

    @Test
    void someoneGoodWinsInFourToSevenMinutes() {
        for (double weapon : new double[] {7, SWORD}) {
            List<Result> all = play(VhalStraw.GOOD, weapon, 0);
            assertTrue(wins(all) > 0.8, "wins " + wins(all));
            assertTrue(middle(all) >= 4 && middle(all) <= 7, "minutes " + middle(all));
        }
    }

    @Test
    void someoneAverageLosesMoreThanWins() {
        double wins = wins(play(VhalStraw.AVERAGE, SWORD, 0));
        assertTrue(wins > 0.1 && wins < 0.5, "wins " + wins);
    }

    @Test
    void neverParryingIsPossibleButSlow() {
        List<Result> all = play(VhalStraw.DANCER, SWORD, 0);
        assertTrue(wins(all) > 0.3, "wins " + wins(all));
        assertTrue(middle(all) > middle(play(VhalStraw.GOOD, SWORD, 0)));
    }

    @Test
    void strikingWithoutLookingNeverWins() {
        for (Result r : play(VhalStraw.MASHER, 12, 0)) {
            assertTrue(!r.won() && r.minutes() < 1.5, "won or lasted " + r.minutes());
        }
    }

    @Test
    void shootingFromAfarIsNoShortCut() {
        List<Result> all = play(VhalStraw.ARCHER, SWORD, 0);
        assertTrue(wins(all) < 0.6, "wins " + wins(all));
        assertTrue(middle(all) > 1.5 * middle(play(VhalStraw.GOOD, SWORD, 0)), "minutes " + middle(all));
    }

    @Test
    void everyFightGoesThroughTheThreePhasesAndTheJudgement() {
        for (Result r : play(VhalStraw.GOOD, 40, 0)) {
            if (r.won()) assertTrue(r.minutes() > 0.75, "over in " + r.minutes());
        }
    }

    @Test
    void theEchoIsHarderEachTime() {
        double before = 1;
        for (int echo : new int[] {1, 3, 5}) {
            double wins = wins(play(VhalStraw.GOOD, SWORD, echo));
            assertTrue(wins <= before, "echo " + echo + " wins " + wins);
            before = wins;
        }
    }

    @Test
    void nothingUnavoidableLandsWhileTheFloorBursts() {
        for (Skill skill : List.of(VhalStraw.GOOD, VhalStraw.DANCER)) {
            assertEquals(0, play(skill, SWORD, 0).stream().mapToInt(Result::overlaps).sum());
        }
    }

    private static String tell(Skill skill) {
        List<Result> all = play(skill, skill == VhalStraw.MASHER ? 12 : SWORD, 0);
        Map<String, Integer> by = new TreeMap<>();
        all.forEach(r -> r.hurtBy().forEach((id, times) -> by.merge(id, times, Integer::sum)));
        return String.format(Locale.ROOT, "wins %.3f, lasts %.2f min, broken %.2f, drinks %.2f, left %.3f, by %s", wins(all),
                all.stream().mapToDouble(Result::minutes).average().orElse(0),
                all.stream().mapToInt(Result::opened).average().orElse(0),
                all.stream().mapToInt(Result::drinks).average().orElse(0),
                all.stream().mapToDouble(Result::bossLeft).average().orElse(0), by);
    }

    /** As they were with {@code VhalDuel}. */
    @Test
    void theNumbersOfToday() {
        assertEquals("wins 0.965, lasts 5.60 min, broken 0.66, drinks 2.13, left 0.015, by "
                + "{channels=422, echo=173, fire=133, slag=142, vhal_anvil=110, vhal_charge=15, vhal_cut_across=10, "
                + "vhal_cut_back=21, vhal_cut_down=9, vhal_cut_rising=2, vhal_judgement=13, vhal_shove=1, "
                + "vhal_step_cut=12, vhal_sweep_back=12, vhal_sweep_out=95, vhal_thrust=6, vhal_wave=748}",
                tell(VhalStraw.GOOD));
        assertEquals("wins 0.340, lasts 5.42 min, broken 0.10, drinks 3.42, left 0.221, by "
                + "{channels=453, echo=332, fire=165, slag=213, vhal_anvil=296, vhal_charge=49, vhal_cut_across=15, "
                + "vhal_cut_back=30, vhal_cut_down=11, vhal_cut_rising=8, vhal_judgement=19, vhal_shove=1, "
                + "vhal_step_cut=24, vhal_sweep_back=64, vhal_sweep_out=209, vhal_thrust=5, vhal_wave=1349}",
                tell(VhalStraw.AVERAGE));
        assertEquals("wins 0.795, lasts 13.40 min, broken 0.00, drinks 3.33, left 0.047, by "
                + "{channels=1557, echo=308, fire=550, slag=397, vhal_charge=43, vhal_cut_across=52, "
                + "vhal_cut_back=111, vhal_cut_down=83, vhal_cut_rising=21, vhal_thrust=24, vhal_wave=1238}",
                tell(VhalStraw.DANCER));
        assertEquals("wins 0.325, lasts 8.93 min, broken 0.00, drinks 0.00, left 0.260, by "
                + "{channels=531, fire=108, slag=733, vhal_anvil=50, vhal_charge=114, vhal_cut_across=8, "
                + "vhal_cut_back=9, vhal_cut_down=3, vhal_judgement=3, vhal_step_cut=24, vhal_sweep_back=15, "
                + "vhal_sweep_out=42, vhal_thrust=67, vhal_wave=168}",
                tell(VhalStraw.ARCHER));
        assertEquals("wins 0.000, lasts 0.20 min, broken 0.00, drinks 0.00, left 0.855, by "
                + "{vhal_anvil=311, vhal_sweep_back=234, vhal_sweep_out=289}",
                tell(VhalStraw.MASHER));
    }
}
