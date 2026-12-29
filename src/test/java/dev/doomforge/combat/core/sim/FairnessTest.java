package dev.doomforge.combat.core.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.foe.core.Attack;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.rival.core.Chance;
import dev.doomforge.rival.core.KnightBlows;
import dev.doomforge.rival.core.KnightMind;
import dev.doomforge.rival.core.KnightTuning;
import dev.doomforge.rival.core.Mind;
import dev.doomforge.rival.core.RivalBody;
import dev.doomforge.rival.core.Senses;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.DoubleStream;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/**
 * With its longer steps, every blow of the Rune Knight can still be answered with each defence that its colour promises,
 * by somebody who sees the warning begin and only then does something. One blow at a time, against a player who stands
 * still at each distance until then.
 */
class FairnessTest {
    private static final KnightTuning KNIGHT = KnightTuning.defaults().withNewCore();
    /** Ticks that a person takes to answer something that they are waiting for, and a bit more: 0.35 seconds. */
    private static final int PERSON = 7;
    private static final double[] DISTANCES = {1.3, 1.6, 2, 2.5, 3, 3.5, 4, 4.5};

    /** What the player does at the moment of answering, and goes on doing. */
    private enum Defence {
        GUARD(p -> p.hands.raiseGuard()),
        DASH_ASIDE(p -> dash(p, 0, 1)),
        DASH_BACK(p -> dash(p, -1, 0)),
        DASH_THROUGH(p -> dash(p, 1, 0)),
        ROLL(p -> p.roll(0, 1)),
        STEP_ASIDE(p -> p.walk(0, 1));

        private final Consumer<PlayerSim> does;

        Defence(Consumer<PlayerSim> does) { this.does = does; }

        private static void dash(PlayerSim p, double ahead, double aside) {
            p.walk(ahead, aside);
            if (p.hands.dashIn() <= 6) p.dash(ahead, aside); // No sooner: the press would not be kept so long.
        }
    }

    /** The knight, with a single attack on its mind. */
    private record Only(Attack attack, double away) implements Rival {
        @Override
        public Mind mind(Chance chance, long now) {
            return new KnightMind(KNIGHT, chance, now) {
                @Override
                protected Attack choose(long now, Senses s) { return attack; }
            };
        }

        @Override
        public RivalBody body() { return KNIGHT.body(); }
    }

    private static List<Blow> blows() {
        List<Blow> all = new ArrayList<>(KnightBlows.chain(KNIGHT, 3).blows());
        all.addAll(KnightBlows.strong(KNIGHT, false).blows());
        all.addAll(KnightBlows.strong(KNIGHT, true).blows());
        all.addAll(KnightBlows.thrust(KNIGHT).blows());
        all.addAll(KnightBlows.jab(KNIGHT).blows());
        all.addAll(KnightBlows.reply(KNIGHT).blows());
        return all;
    }

    /** Whether an attack hurts whoever answers each of its blows so many ticks after its warning can be seen. */
    private static boolean hurts(Attack attack, Defence defence, int reaction, double away) {
        PlayerSim p = new PlayerSim(new Only(attack, away), Weapon.IRON, 15, Rules.NEW_CORE, 11);
        p.cycle.begin(attack);
        while (p.cycle.busy()) {
            p.tick(q -> {
                if (q.cycle.elapsed() >= reaction && q.warned()) defence.does.accept(q);
            });
        }
        return !p.tally.hurtBy.isEmpty();
    }

    /** The answers, in ticks since the warning, that work from every distance. */
    private static List<Integer> works(Attack attack, Defence defence) {
        return IntStream.range(0, attack.blows().getFirst().windup())
                .filter(r -> DoubleStream.of(DISTANCES).noneMatch(away -> hurts(attack, defence, r, away))).boxed().toList();
    }

    private static List<Integer> ticks(int from, int to) { return IntStream.rangeClosed(from, to).boxed().toList(); }

    /** Rule 9 of nucleo.md. The slashes and the jab warn less than 12 ticks, as today. */
    @Test
    void noWarningIsShorterThanNineTicks() {
        for (Blow blow : blows()) assertTrue(blow.windup() >= 9, blow.id());
    }

    /** The guard raised at any moment of the warning, the last one too: early it covers, late it parries. */
    @Test
    void theGuardStopsAllSteel() {
        for (Blow blow : blows()) {
            assertEquals(blow.power().steel() ? ticks(0, blow.windup() - 1) : List.of(), works(Attack.of(blow), Defence.GUARD), blow.id());
        }
    }

    /** Aside, back or through it. Too soon, the blow turns after whoever went aside: that is what the green one is for. */
    @Test
    void theDashIsEnoughForAll() {
        for (Blow blow : blows()) {
            List<Integer> inTime = ticks(Math.max(0, blow.windup() - 9), blow.windup() - 1);
            for (Defence dash : List.of(Defence.DASH_ASIDE, Defence.DASH_THROUGH)) {
                assertTrue(works(Attack.of(blow), dash).containsAll(inTime), blow.id() + " " + dash);
            }
            assertEquals(ticks(0, blow.windup() - 1), works(Attack.of(blow), Defence.DASH_BACK), blow.id());
        }
    }

    @Test
    void theRollGoesUnderTheSecondSlashAndUnderNoOtherSteel() {
        for (Blow blow : blows()) {
            if (!blow.power().steel()) continue;
            assertEquals(blow.id().equals(KnightBlows.SLASH_2) ? ticks(6, 9) : List.of(), works(Attack.of(blow), Defence.ROLL), blow.id());
        }
    }

    /** It stops turning 4 ticks before, whatever the others do. */
    @Test
    void aStepAsideIsEnoughForTheRedOne() {
        assertEquals(ticks(0, 17), works(KnightBlows.thrust(KNIGHT), Defence.STEP_ASIDE));
    }

    /** Somebody who takes {@link #PERSON} ticks to answer is in time for everything, with every defence it allows. */
    @Test
    void aPersonIsInTime() {
        for (Blow blow : blows()) {
            assertTrue(works(Attack.of(blow), Defence.DASH_BACK).contains(PERSON), blow.id());
            if (blow.power().steel()) assertTrue(works(Attack.of(blow), Defence.GUARD).contains(PERSON), blow.id());
        }
        assertTrue(works(KnightBlows.thrust(KNIGHT), Defence.STEP_ASIDE).contains(PERSON));
        assertTrue(works(Attack.of(KnightBlows.chain(KNIGHT, 3).blows().get(1)), Defence.ROLL).contains(PERSON));
    }

    /** All three in a row, with the guard from anywhere, and with one dash back after another unless it is on top of them. */
    @Test
    void theWholeChainCanBeAnswered() {
        assertEquals(ticks(0, 10), works(KnightBlows.chain(KNIGHT, 3), Defence.GUARD));
        for (double away : DISTANCES) {
            for (int late : ticks(0, away < 2.5 ? 5 : 9)) {
                assertFalse(hurts(KnightBlows.chain(KNIGHT, 3), Defence.DASH_BACK, late, away), late + " at " + away);
            }
        }
    }

    @Test
    void itStopsAtArmsLength() {
        for (Blow blow : blows()) {
            for (double away : new double[] {1.4, 2, 3}) {
                PlayerSim p = new PlayerSim(new Only(Attack.of(blow), away), Weapon.IRON, 15, Rules.NEW_CORE, 11);
                p.cycle.begin(Attack.of(blow));
                while (p.warned()) p.tick(q -> {});
                assertEquals(Math.max(1.3, away - blow.advance()), p.distance(), 0.35, blow.id() + " from " + away);
                assertTrue(p.distance() >= 1.3 - 1e-6, blow.id() + " from " + away + ": " + p.distance());
            }
        }
    }
}
