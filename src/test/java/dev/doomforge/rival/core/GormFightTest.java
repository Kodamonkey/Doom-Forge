package dev.doomforge.rival.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.combat.core.sim.GormStraw;
import dev.doomforge.combat.core.sim.Straw.Result;
import dev.doomforge.combat.core.sim.Straw.Skill;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/**
 * Whole fights, played by a player of straw. See {@link GormStraw}.
 * They are those of before the simulators became one: the same fights, to the last tick.
 */
class GormFightTest {
    private static final int FIGHTS = 300;
    /** An iron sword with some temper, or one of vesperite. */
    private static final double SWORD = 7.5;

    private record Asked(Skill skill, double weapon) {}

    private static final Map<Asked, List<Result>> PLAYED = new HashMap<>();

    private static List<Result> play(Skill skill, double weapon) {
        return PLAYED.computeIfAbsent(new Asked(skill, weapon),
                a -> IntStream.range(0, FIGHTS).mapToObj(i -> GormStraw.fight(skill, 7000 + i, weapon)).toList());
    }

    private static double wins(List<Result> all) {
        return all.stream().filter(Result::won).count() / (double) all.size();
    }

    /** {@code GormDuel} counted one tick more in each fight. */
    private static double seconds(Result r) { return (r.ticks() + 1) / 20.0; }

    private static double middle(List<Result> all) {
        return all.stream().filter(Result::won).mapToDouble(GormFightTest::seconds).sorted()
                .skip((long) (wins(all) * all.size() / 2)).findFirst().orElse(9999);
    }

    private static double most(List<Result> all, String blow) {
        return all.stream().mapToInt(r -> r.hurtBy().getOrDefault(blow, 0)).sum() / (double) all.size();
    }

    @Test
    void someoneGoodWinsInAMinuteAndAHalfToThree() {
        List<Result> all = play(GormStraw.GOOD, SWORD);
        assertTrue(wins(all) > 0.85, tell("good", all));
        assertTrue(middle(all) >= 90 && middle(all) <= 200, tell("good", all));
    }

    @Test
    void strikingFromTheFrontNeverWins() {
        for (Result r : play(GormStraw.MASHER, 12)) {
            assertTrue(!r.won() && r.seconds() < 40, tell("masher", List.of(r)));
        }
    }

    @Test
    void whoeverForgetsThePillarsHasALongNight() {
        List<Result> blind = play(GormStraw.BLIND, SWORD);
        assertTrue(wins(blind) < 0.7, tell("blind", blind));
        assertTrue(middle(blind) > 2 * middle(play(GormStraw.GOOD, SWORD)), tell("blind", blind));
    }

    @Test
    void everythingCanBeAvoided() {
        List<Result> all = play(GormStraw.DANCER, SWORD);
        assertTrue(wins(all) > 0.97, tell("dancer", all));
        for (String blow : List.of(GormBlows.STOMP, GormBlows.STOMP_AGAIN, GormBlows.SWEEP, GormBlows.SWEEP_BACK, GormBlows.CHARGE,
                "gorm_slag")) {
            assertTrue(most(all, blow) < 0.05, blow + " " + tell("dancer", all));
        }
        assertTrue(most(all, "gorm_wave") < 0.1, tell("dancer", all));
    }

    @Test
    void thePillarsAreEnoughButNotTooMany() {
        List<Result> all = play(GormStraw.GOOD, SWORD);
        double opened = all.stream().mapToInt(Result::opened).average().orElse(0);
        assertTrue(opened >= 3 && opened <= 7, tell("good", all));
        // With a poor sword they run out, and it can still be done.
        List<Result> poor = play(GormStraw.GOOD, 5);
        assertTrue(poor.stream().filter(r -> r.won() && r.pillarsLeft() == 0).count() > FIGHTS / 4, tell("poor", poor));
    }

    static String tell(String who, List<Result> all) {
        Map<String, Integer> by = new TreeMap<>();
        all.forEach(r -> r.hurtBy().forEach((k, v) -> by.merge(k, v, Integer::sum)));
        return String.format(Locale.ROOT, "%s: wins %.2f, median %.0f s, lasts %.0f s, opened %.1f of %.1f charges, pillars left %.1f, boss left %.0f, by %s", who, wins(all), middle(all),
                all.stream().mapToDouble(GormFightTest::seconds).average().orElse(0),
                all.stream().mapToInt(Result::opened).average().orElse(0),
                all.stream().mapToInt(Result::charges).average().orElse(0),
                all.stream().mapToInt(Result::pillarsLeft).average().orElse(0),
                all.stream().mapToDouble(Result::bossLeft).average().orElse(0), by);
    }

    /** As they were with {@code GormDuel}. */
    @Test
    void theNumbersOfToday() {
        assertEquals("good: wins 0.98, median 148 s, lasts 163 s, opened 5.5 of 7.0 charges, pillars left 0.5, boss left -3, by "
                + "{gorm_charge=125, gorm_stomp=60, gorm_stomp_again=2, gorm_sweep=68, gorm_sweep_back=8, gorm_wave=440}",
                tell("good", play(GormStraw.GOOD, SWORD)));
        assertEquals("good, iron: wins 0.96, median 276 s, lasts 290 s, opened 7.0 of 13.4 charges, pillars left 0.1, boss left -0, by "
                + "{gorm_charge=161, gorm_embers=7, gorm_stomp=136, gorm_stomp_again=26, gorm_sweep=134, gorm_sweep_back=24, gorm_wave=716}",
                tell("good, iron", play(GormStraw.GOOD, 6)));
        assertEquals("average: wins 0.82, median 148 s, lasts 161 s, opened 5.3 of 7.0 charges, pillars left 0.7, boss left 6, by "
                + "{gorm_charge=294, gorm_slag=1, gorm_stomp=111, gorm_stomp_again=6, gorm_sweep=210, gorm_sweep_back=23, gorm_wave=1032}",
                tell("average", play(GormStraw.AVERAGE, SWORD)));
        assertEquals("dancer: wins 1.00, median 159 s, lasts 169 s, opened 5.4 of 7.2 charges, pillars left 0.6, boss left -3, by "
                + "{gorm_embers=2, gorm_stomp=9, gorm_wave=10}", tell("dancer", play(GormStraw.DANCER, SWORD)));
        assertEquals("blind: wins 0.33, median 520 s, lasts 669 s, opened 2.9 of 39.7 charges, pillars left 3.1, boss left 24, by "
                + "{gorm_embers=109, gorm_stomp=651, gorm_stomp_again=190, gorm_sweep=485, gorm_sweep_back=30, gorm_wave=898}",
                tell("blind", play(GormStraw.BLIND, SWORD)));
        assertEquals("masher: wins 0.00, median 9999 s, lasts 12 s, opened 0.0 of 0.0 charges, pillars left 6.0, boss left 145, by "
                + "{gorm_stomp=704, gorm_sweep=496}", tell("masher", play(GormStraw.MASHER, 9)));
    }
}
