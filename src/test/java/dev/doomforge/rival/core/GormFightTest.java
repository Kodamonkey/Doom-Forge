package dev.doomforge.rival.core;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/** Whole fights, played by a player of straw. See {@link GormDuel}. */
class GormFightTest {
    private static final int FIGHTS = 300;
    /** An iron sword with some temper, or one of vesperite. */
    private static final double SWORD = 7.5;

    private static List<GormDuel.Result> play(GormDuel.Skill skill, double weapon) {
        return IntStream.range(0, FIGHTS).mapToObj(i -> new GormDuel(skill, 7000 + i, weapon).play(20 * 60 * 15)).toList();
    }

    private static double wins(List<GormDuel.Result> all) {
        return all.stream().filter(GormDuel.Result::won).count() / (double) all.size();
    }

    private static double middle(List<GormDuel.Result> all) {
        return all.stream().filter(GormDuel.Result::won).mapToDouble(GormDuel.Result::seconds).sorted()
                .skip((long) (wins(all) * all.size() / 2)).findFirst().orElse(9999);
    }

    private static double most(List<GormDuel.Result> all, String blow) {
        return all.stream().mapToInt(r -> r.hurtBy().getOrDefault(blow, 0)).sum() / (double) all.size();
    }

    @Test
    void someoneGoodWinsInAMinuteAndAHalfToThree() {
        List<GormDuel.Result> all = play(GormDuel.Skill.GOOD, SWORD);
        assertTrue(wins(all) > 0.85, tell("good", all));
        assertTrue(middle(all) >= 90 && middle(all) <= 200, tell("good", all));
    }

    @Test
    void strikingFromTheFrontNeverWins() {
        for (GormDuel.Result r : play(GormDuel.Skill.MASHER, 12)) {
            assertTrue(!r.won() && r.seconds() < 40, tell("masher", List.of(r)));
        }
    }

    @Test
    void whoeverForgetsThePillarsHasALongNight() {
        List<GormDuel.Result> blind = play(GormDuel.Skill.BLIND, SWORD);
        assertTrue(wins(blind) < 0.7, tell("blind", blind));
        assertTrue(middle(blind) > 2 * middle(play(GormDuel.Skill.GOOD, SWORD)), tell("blind", blind));
    }

    @Test
    void everythingCanBeAvoided() {
        List<GormDuel.Result> all = play(GormDuel.Skill.DANCER, SWORD);
        assertTrue(wins(all) > 0.97, tell("dancer", all));
        for (String blow : List.of(GormBlows.STOMP, GormBlows.STOMP_AGAIN, GormBlows.SWEEP, GormBlows.SWEEP_BACK, GormBlows.CHARGE,
                "gorm_slag")) {
            assertTrue(most(all, blow) < 0.05, blow + " " + tell("dancer", all));
        }
        assertTrue(most(all, "gorm_wave") < 0.1, tell("dancer", all));
    }

    @Test
    void thePillarsAreEnoughButNotTooMany() {
        List<GormDuel.Result> all = play(GormDuel.Skill.GOOD, SWORD);
        double opened = all.stream().mapToInt(GormDuel.Result::opened).average().orElse(0);
        assertTrue(opened >= 3 && opened <= 7, tell("good", all));
        // With a poor sword they run out, and it can still be done.
        List<GormDuel.Result> poor = play(GormDuel.Skill.GOOD, 5);
        assertTrue(poor.stream().filter(r -> r.won() && r.pillarsLeft() == 0).count() > FIGHTS / 4, tell("poor", poor));
    }

    static String tell(String who, List<GormDuel.Result> all) {
        Map<String, Integer> by = new HashMap<>();
        all.forEach(r -> r.hurtBy().forEach((k, v) -> by.merge(k, v, Integer::sum)));
        return String.format("%s: wins %.2f, median %.0f s, lasts %.0f s, opened %.1f of %.1f charges, pillars left %.1f, boss left %.0f, by %s", who, wins(all), middle(all),
                all.stream().mapToDouble(GormDuel.Result::seconds).average().orElse(0),
                all.stream().mapToInt(GormDuel.Result::opened).average().orElse(0),
                all.stream().mapToInt(GormDuel.Result::charges).average().orElse(0),
                all.stream().mapToInt(GormDuel.Result::pillarsLeft).average().orElse(0),
                all.stream().mapToDouble(GormDuel.Result::bossLeft).average().orElse(0), by);
    }

    @Test
    void tellsItsNumbers() {
        System.out.println(tell("good", play(GormDuel.Skill.GOOD, SWORD)));
        System.out.println(tell("good, iron", play(GormDuel.Skill.GOOD, 6)));
        System.out.println(tell("average", play(GormDuel.Skill.AVERAGE, SWORD)));
        System.out.println(tell("dancer", play(GormDuel.Skill.DANCER, SWORD)));
        System.out.println(tell("blind", play(GormDuel.Skill.BLIND, SWORD)));
        System.out.println(tell("masher", play(GormDuel.Skill.MASHER, 9)));
    }
}
