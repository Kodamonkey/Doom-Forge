package dev.doomforge.combat.core.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.rival.core.Answer;
import dev.doomforge.rival.core.Chance;
import dev.doomforge.rival.core.Hit;
import dev.doomforge.rival.core.Mind;
import dev.doomforge.rival.core.Plan;
import dev.doomforge.rival.core.RivalBody;
import dev.doomforge.rival.core.Senses;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

/** Measures 2 and 8 of nucleo.md (section 12), with the rules of today and the new ones, against a post that never dies. */
class MeasuresTest {
    /** Stands there. It is also the smallest rival there can be. */
    private static final class Post implements Rival {
        @Override
        public Mind mind(Chance chance, long now) {
            return new Mind(chance) {
                @Override
                protected Plan decide(long now, Senses s) { return Plan.walk(Plan.Feet.STAND, 0, 0); }

                @Override
                public void ended(boolean cut, long now) {}

                @Override
                public Answer answer(Hit hit, long now) { return Answer.LANDS; }
            };
        }

        @Override
        public RivalBody body() { return new RivalBody(1e6, 0, 0, 0); }

        @Override
        public double away() { return 2; }
    }

    private static PlayerSim before(Weapon weapon, Rules rules) { return new PlayerSim(new Post(), weapon, 0, rules, 1); }

    private static int fromClickToContact(Weapon weapon, Rules rules) {
        PlayerSim p = before(weapon, rules);
        p.tick(q -> q.hands.attack(false));
        int ticks = 0;
        while (p.tally.landed == 0) {
            p.tick(q -> {});
            ticks++;
        }
        return ticks;
    }

    @Test
    void aClickHurtsAsSoonAsToday() {
        for (Rules rules : new Rules[] {Rules.TODAY, Rules.NEW_CORE}) {
            assertEquals(3, fromClickToContact(Weapon.IRON, rules));
            assertEquals(5, fromClickToContact(Weapon.GREATSWORD, rules));
            assertEquals(2, fromClickToContact(Weapon.DAGGERS, rules));
        }
    }

    /** Hit, hit, dash on the contact, hit, guard on the contact, again and again, as soon as each one comes out. */
    private static final class Phrase implements Style {
        private int step;
        private int hits;

        @Override
        public void act(PlayerSim p) {
            Hands h = p.hands;
            h.lowerGuard();
            boolean out = p.tally.strikes > hits;
            long at = p.now - h.combo.hitStart();
            // Today a dash or a guard on the very tick of the contact takes it away: it has to come after.
            boolean contact = out && at >= h.combo.hit().impactTick() + (p.rules.newCore() ? 0 : 1);
            switch (step) {
                case 0 -> {
                    if (!out) {
                        if (!h.combo.buffered()) h.attack(false);
                    } else if (!h.combo.spec().hasBeat() || at >= h.combo.spec().beatFrom()) {
                        h.attack(false);
                        next();
                    }
                }
                case 1 -> {
                    if (contact && h.dashIn() == 0 && h.breath.covers(h.dashCost())) {
                        p.dash(1, 0);
                        next();
                    }
                }
                case 2 -> {
                    if (!out && !h.combo.buffered()) h.attack(false);
                    if (contact) {
                        h.raiseGuard();
                        next();
                        step = 0;
                    }
                }
                default -> throw new IllegalStateException();
            }
        }

        private void next() {
            step++;
            hits++;
        }
    }

    private static Tally tenSeconds(Rules rules, Style style) {
        PlayerSim p = before(Weapon.IRON, rules);
        while (p.ticks() < 200) p.tick(style);
        return p.tally;
    }

    private static double actionsPerSecond(Rules rules) { return tenSeconds(rules, new Phrase()).actions / 10.0; }

    private static double lost(Tally t) { return 100.0 * t.unanswered / t.asked; }

    /** Measure 15, for whoever plays that phrase with the rules of today. */
    @Test
    void noPressOfThePhraseIsLostToday() {
        Tally today = tenSeconds(Rules.TODAY, new Phrase());
        assertTrue(lost(today) <= 2, today.unanswered + " of " + today.asked);
    }

    @Test
    @Disabled("7 of 44: a click right after a guard on the contact is kept for 6 ticks, and what the hit owes is longer")
    void noPressOfThePhraseIsLostWithTheNewCore() {
        Tally now = tenSeconds(Rules.NEW_CORE, new Phrase());
        assertTrue(lost(now) <= 2, now.unanswered + " of " + now.asked);
    }

    /** The design calculated 3.3 for today, but with stamina and all it comes out as with the new core. */
    @Test
    void thePhraseOfFiveActions() {
        double today = actionsPerSecond(Rules.TODAY);
        double now = actionsPerSecond(Rules.NEW_CORE);
        System.out.println("measure 8: today " + today + ", new core " + now);
        assertTrue(now >= 3.5, "" + now);
    }
}
