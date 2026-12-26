package dev.doomforge.combat.core.sim;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.function.Supplier;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * The goals of the twin blades branch against the Rune Knight, in iron armour, with the game of today and with the new core.
 */
class TwinBladesDuelTest {
    private static final int DUELS = 2000;
    private static final Rules[] CORES = {Rules.TODAY, Rules.NEW_CORE};

    private static DuelReport play(Weapon weapon, Rules rules, Supplier<Style> style) {
        return DuelReport.of(rules.newCore() ? KnightRival.newCore() : KnightRival.defaults(), weapon, rules, DUELS, style);
    }

    private static String line(String name, Weapon weapon, Rules rules, Supplier<Style> style) {
        DuelReport r = play(weapon, rules, style);
        return '\n' + r.line(name) + "  " + r.forms();
    }

    /** The whole table, for whoever runs this with {@code -i}. */
    @Test
    void table() {
        StringBuilder out = new StringBuilder();
        for (Rules rules : CORES) {
            String core = rules.newCore() ? "new " : "today ";
            out.append('\n').append(DuelReport.HEAD);
            for (int i = 0; i <= 1; i++) out.append(line(core + "MASHER " + i, Weapon.twinBlades(i), rules, Style::masher));
            for (int i = 2; i <= 5; i++) out.append(line(core + "FORMS " + i, Weapon.twinBlades(i), rules, Style::formMasher));
            out.append(line(core + "READER sword", Weapon.IRON, rules, Style::reader));
            for (int i = 0; i <= 5; i++) out.append(line(core + "READER " + i, Weapon.twinBlades(i), rules, Style::bladeReader));
            for (int i = 2; i <= 5; i++) out.append(line(core + "ALL FORMS " + i, Weapon.twinBlades(i), rules, Style::formReader));
            out.append(line(core + "STORM READER 5", Weapon.twinBlades(5), rules, Style::stormReader));
            out.append(line(core + "MASTER sword", Weapon.IRON, rules, Style::master));
            out.append(line(core + "MASTER 5", Weapon.twinBlades(5), rules, Style::bladeMaster));
            out.append(line(core + "STORM MASTER 5", Weapon.twinBlades(5), rules, Style::stormMaster)).append('\n');
        }
        System.out.println(out);
    }

    static Stream<Arguments> repeated() {
        return Stream.of(CORES).flatMap(rules -> Stream.of(2, 3, 4, 5).map(learnt -> Arguments.of(rules, learnt)));
    }

    @ParameterizedTest
    @MethodSource("repeated")
    void whoeverOnlyRepeatsFormsLoses(Rules rules, int learnt) {
        DuelReport r = play(Weapon.twinBlades(learnt), rules, Style::formMasher);
        assertTrue(r.won() <= 25, r.toString());
    }

    @Test
    void whoeverOnlyStrikesWithTheTwoBladesLoses() {
        DuelReport r = play(Weapon.twinBlades(1), Rules.NEW_CORE, Style::masher);
        assertTrue(r.won() <= 25, r.toString());
    }

    /** Without the new core the knight falls too often to daggers alone, and that is not for this branch to mend. */
    @Test
    void theOtherBladeAddsLittleToWhoeverOnlyStrikesToday() {
        double plain = play(Weapon.twinBlades(0), Rules.TODAY, Style::masher).won();
        DuelReport r = play(Weapon.twinBlades(1), Rules.TODAY, Style::masher);
        assertTrue(r.won() <= plain + 10, plain + " " + r);
    }

    static Stream<Arguments> good() {
        return Stream.of(CORES).flatMap(rules -> Stream.of(Arguments.of(rules, 4, (Supplier<Style>) Style::bladeReader),
                Arguments.of(rules, 5, (Supplier<Style>) Style::bladeReader), Arguments.of(rules, 5, (Supplier<Style>) Style::stormReader)));
    }

    /** With the counter, with the whole branch, and with the storm whenever it can be had. */
    @ParameterizedTest
    @MethodSource("good")
    void aGoodPlayerIsNoSlowerThanWithASword(Rules rules, int learnt, Supplier<Style> style) {
        DuelReport r = play(Weapon.twinBlades(learnt), rules, style);
        double share = r.winSeconds() / play(Weapon.IRON, rules, Style::reader).winSeconds();
        assertTrue(share >= 0.75 && share <= 1 && r.won() >= 70, share + " " + r);
    }
}
