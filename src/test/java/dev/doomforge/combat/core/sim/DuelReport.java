package dev.doomforge.combat.core.sim;

import dev.doomforge.combat.core.sim.Tally.Answered;
import dev.doomforge.combat.core.twinblades.Form;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * What came of many duels of one style. Averages are for each duel.
 *
 * @param won        percentage
 * @param winSeconds of the duels that were won; {@code seconds}, of all of them
 * @param lost       health taken from the player, counting what came back
 * @param timed      percentage of the player's strikes that came out on the beat
 * @param unanswered percentage of what the player asked for that gave nothing
 * @param tired      percentage refused for want of stamina
 * @param perSecond  strikes, guards, dashes and rolls
 * @param answered   how many blows each defence kept from hurting
 * @param hurtBy     how many times each blow hurt
 * @param forms      how many of each form of the twin blades branch came out
 */
public record DuelReport(int duels, double won, double winSeconds, double seconds, double lost, double timed,
        double unanswered, double tired, double perSecond, double criticals, double breaks, double parriedBack,
        Map<Answered, Double> answered, Map<String, Double> hurtBy, Map<Form, Double> forms) {
    private static final float IRON_ARMOR = 15;

    /** The same seeds as {@code DuelTest}, in iron armour. */
    public static DuelReport of(Rival rival, Weapon weapon, Rules rules, int duels, Supplier<Style> style) {
        return of(rival, weapon, rules, 0, duels, style);
    }

    /** From another seed on: a number chosen looking at some duels is judged with others. */
    public static DuelReport of(Rival rival, Weapon weapon, Rules rules, int first, int duels, Supplier<Style> style) {
        return of(rival, new Gear(weapon, IRON_ARMOR, 0, 0), rules, first, duels, style);
    }

    public static DuelReport of(Rival rival, Gear gear, Rules rules, int first, int duels, Supplier<Style> style) {
        int won = 0;
        long ticks = 0, winTicks = 0, strikes = 0, timed = 0, asked = 0, unanswered = 0, tired = 0, actions = 0;
        double lost = 0, criticals = 0, breaks = 0, parriedBack = 0;
        Map<Answered, Double> answered = new EnumMap<>(Answered.class);
        Map<String, Double> hurtBy = new TreeMap<>();
        Map<Form, Double> forms = new EnumMap<>(Form.class);
        for (int i = 0; i < duels; i++) {
            PlayerSim p = new PlayerSim(rival, gear, rules, (first + i) * 7919L);
            if (p.run(style.get())) {
                won++;
                winTicks += p.ticks();
            }
            ticks += p.ticks();
            Tally t = p.tally;
            strikes += t.strikes;
            timed += t.timed;
            asked += t.asked;
            unanswered += t.unanswered;
            tired += t.tired;
            actions += t.actions;
            lost += t.lost;
            criticals += t.criticals;
            breaks += t.breaks;
            parriedBack += t.parriedBack;
            t.answered.forEach((how, times) -> answered.merge(how, (double) times / duels, Double::sum));
            t.forms.forEach((form, times) -> forms.merge(form, (double) times / duels, Double::sum));
            t.hurtBy.forEach((id, times) -> hurtBy.merge(id, (double) times / duels, Double::sum));
        }
        return new DuelReport(duels, 100.0 * won / duels, won == 0 ? Double.NaN : winTicks / 20.0 / won,
                ticks / 20.0 / duels, lost / duels, 100.0 * timed / Math.max(1, strikes),
                100.0 * unanswered / Math.max(1, asked), 100.0 * tired / Math.max(1, asked),
                actions * 20.0 / ticks, criticals / duels, breaks / duels,
                parriedBack / duels, answered, hurtBy, forms);
    }

    /** One line of a table, under {@link #HEAD}. */
    public String line(String name) {
        StringBuilder defences = new StringBuilder();
        for (Answered how : Answered.values()) {
            defences.append(String.format(Locale.ROOT, " %7.2f", answered.getOrDefault(how, 0.0)));
        }
        return String.format(Locale.ROOT, "%-26s %6.1f %7.1f %7.1f %6.1f %6.1f %6.2f %6.2f %6.2f %5.2f %5.2f |%s", name, won,
                winSeconds, seconds, lost, timed, unanswered, tired, perSecond, criticals, breaks, defences);
    }

    /** What hurt the most, for the end of that line. */
    public String worst(int blows) {
        return hurtBy.entrySet().stream().sorted((a, b) -> Double.compare(b.getValue(), a.getValue())).limit(blows)
                .map(e -> String.format(Locale.ROOT, "%s %.1f", e.getKey(), e.getValue())).collect(Collectors.joining(", "));
    }

    public static final String HEAD = String.format(Locale.ROOT,
            "%-26s %6s %7s %7s %6s %6s %6s %6s %6s %5s %5s | %7s %7s %7s %7s %7s %7s", "", "won %", "win s", "all s", "lost",
            "beat %", "none %", "tired%", "acts/s", "crit", "break", "parry", "perfect", "dash", "step", "roll", "guard");
}
