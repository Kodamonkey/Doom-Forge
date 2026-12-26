package dev.doomforge.combat.core.sim;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.function.Supplier;
import java.util.stream.Stream;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * The goals of the wawi branch against the Rune Knight, in iron armour, with the game of today and with the new core.
 * A goal that is not met stays here, disabled, with what was measured.
 */
class WawiDuelTest {
    private static final int DUELS = 2000;
    private static final Rules[] CORES = {Rules.TODAY, Rules.NEW_CORE};

    private static DuelReport play(Weapon weapon, Rules rules, Supplier<Style> style) {
        return DuelReport.of(KnightRival.defaults(), weapon, rules, DUELS, style);
    }

    /** The whole table, for whoever runs this with {@code -i}. */
    @Test
    void table() {
        StringBuilder out = new StringBuilder();
        for (Rules rules : CORES) {
            String core = rules.newCore() ? "new " : "today ";
            out.append('\n').append(DuelReport.HEAD);
            for (int i = 0; i <= 1; i++) out.append('\n').append(play(Weapon.wawi(i), rules, Style::masher).line(core + "MASHER " + i));
            for (int i = 2; i <= 5; i++) out.append('\n').append(play(Weapon.wawi(i), rules, Style::formMasher).line(core + "FORMS " + i));
            out.append('\n').append(play(Weapon.IRON, rules, Style::reader).line(core + "READER sword"));
            for (int i = 0; i <= 5; i++) out.append('\n').append(play(Weapon.wawi(i), rules, Style::bladeReader).line(core + "READER " + i));
            for (int i = 2; i <= 5; i++) out.append('\n').append(play(Weapon.wawi(i), rules, Style::formReader).line(core + "ALL FORMS " + i));
            out.append('\n').append(play(Weapon.IRON, rules, Style::master).line(core + "MASTER sword"));
            out.append('\n').append(play(Weapon.wawi(5), rules, Style::bladeMaster).line(core + "MASTER 5")).append('\n');
        }
        System.out.println(out);
    }

    static Stream<Arguments> repeated() {
        return Stream.of(CORES).flatMap(rules -> Stream.of(2, 3, 4, 5).map(learnt -> Arguments.of(rules, learnt)));
    }

    @ParameterizedTest
    @MethodSource("repeated")
    void whoeverOnlyRepeatsFormsLoses(Rules rules, int learnt) {
        DuelReport r = play(Weapon.wawi(learnt), rules, Style::formMasher);
        assertTrue(r.won() <= 25, r.toString());
    }

    @Test
    @Disabled("43 % today and 75 % with the new core. Without the other blade it is 27 % and 50 % already: see "
            + "DuelGoalsTest#whoeverOnlyStrikesWithDaggersLoses")
    void whoeverOnlyStrikesWithTheTwoBladesLoses() {
        for (Rules rules : CORES) {
            DuelReport r = play(Weapon.wawi(1), rules, Style::masher);
            assertTrue(r.won() <= 25, r.toString());
        }
    }

    @Test
    void aGoodPlayerWithTheCounterIsNoSlowerThanWithASword() {
        inTime(4);
    }

    @Test
    @Disabled("112 % of the time with a sword today, 130 % with the new core. A parry fills the streak, so what follows it "
            + "is always the storm and never the counter; and the storm hurts less for its 40 ticks than counter and critical")
    void aGoodPlayerWithTheWholeBranchIsNoSlowerThanWithASword() {
        inTime(5);
    }

    private static void inTime(int learnt) {
        for (Rules rules : CORES) {
            DuelReport r = play(Weapon.wawi(learnt), rules, Style::bladeReader);
            double share = r.winSeconds() / play(Weapon.IRON, rules, Style::reader).winSeconds();
            assertTrue(share >= 0.75 && share <= 1 && r.won() >= 70, share + " " + r);
        }
    }
}
