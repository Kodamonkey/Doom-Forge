package dev.doomforge.deep.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Whole fights, played by a player of straw. See {@link VhalDuel}. */
class VhalFightTest {
    private static final int FIGHTS = 200;
    /** Damage of the sword of the forge, with some temper. */
    private static final double SWORD = 8.6;

    private static List<VhalDuel.Result> play(VhalDuel.Skill skill, double weapon, int echo) {
        List<VhalDuel.Result> all = new ArrayList<>();
        for (int i = 0; i < FIGHTS; i++) all.add(new VhalDuel(skill, 1000 + i, weapon, echo).play(20 * 60 * 20));
        return all;
    }

    private static double wins(List<VhalDuel.Result> all) {
        return all.stream().filter(VhalDuel.Result::won).count() / (double) all.size();
    }

    private static double middle(List<VhalDuel.Result> all) {
        List<Double> times = new ArrayList<>(all.stream().filter(VhalDuel.Result::won).map(VhalDuel.Result::minutes).toList());
        Collections.sort(times);
        return times.get(times.size() / 2);
    }

    @Test
    void someoneGoodWinsInFourToSevenMinutes() {
        for (double weapon : new double[] {7, SWORD}) {
            List<VhalDuel.Result> all = play(VhalDuel.Skill.GOOD, weapon, 0);
            assertTrue(wins(all) > 0.8, "wins " + wins(all));
            assertTrue(middle(all) >= 4 && middle(all) <= 7, "minutes " + middle(all));
        }
    }

    @Test
    void someoneAverageLosesMoreThanWins() {
        double wins = wins(play(VhalDuel.Skill.AVERAGE, SWORD, 0));
        assertTrue(wins > 0.1 && wins < 0.5, "wins " + wins);
    }

    @Test
    void neverParryingIsPossibleButSlow() {
        List<VhalDuel.Result> all = play(VhalDuel.Skill.DANCER, SWORD, 0);
        assertTrue(wins(all) > 0.3, "wins " + wins(all));
        assertTrue(middle(all) > middle(play(VhalDuel.Skill.GOOD, SWORD, 0)));
    }

    @Test
    void strikingWithoutLookingNeverWins() {
        for (VhalDuel.Result r : play(VhalDuel.Skill.MASHER, 12, 0)) {
            assertTrue(!r.won() && r.minutes() < 1.5, "won or lasted " + r.minutes());
        }
    }

    @Test
    void shootingFromAfarIsNoShortCut() {
        List<VhalDuel.Result> all = play(VhalDuel.Skill.ARCHER, SWORD, 0);
        assertTrue(wins(all) < 0.6, "wins " + wins(all));
        assertTrue(middle(all) > 1.5 * middle(play(VhalDuel.Skill.GOOD, SWORD, 0)), "minutes " + middle(all));
    }

    @Test
    void everyFightGoesThroughTheThreePhasesAndTheJudgement() {
        for (VhalDuel.Result r : play(VhalDuel.Skill.GOOD, 40, 0)) {
            if (r.won()) assertTrue(r.minutes() > 0.75, "over in " + r.minutes());
        }
    }

    @Test
    void theEchoIsHarderEachTime() {
        double before = 1;
        for (int echo : new int[] {1, 3, 5}) {
            double wins = wins(play(VhalDuel.Skill.GOOD, SWORD, echo));
            assertTrue(wins <= before, "echo " + echo + " wins " + wins);
            before = wins;
        }
    }

    @Test
    void nothingUnavoidableLandsWhileTheFloorBursts() {
        for (VhalDuel.Skill skill : List.of(VhalDuel.Skill.GOOD, VhalDuel.Skill.DANCER)) {
            assertEquals(0, play(skill, SWORD, 0).stream().mapToInt(VhalDuel.Result::overlaps).sum());
        }
    }
}
