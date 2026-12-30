package dev.doomforge.rival.core;

import static org.junit.jupiter.api.Assertions.*;

import dev.doomforge.combat.core.Parry;
import dev.doomforge.combat.core.Toll;
import dev.doomforge.combat.core.WeaponKind;
import dev.doomforge.foe.core.BlowKind;
import dev.doomforge.foe.core.BlowResult;
import org.junit.jupiter.api.Test;

/** With the new core, a strike says itself what it takes from a knight. */
class KnightTollTest {
    private static final KnightTuning T = KnightTuning.defaults();
    private long now = 1000;
    private final KnightMind mind = new KnightMind(T, () -> 0f, now);

    private static Hit hit(BlowKind kind, boolean front, float covered, float bare) {
        return new Hit(kind, WeaponKind.NORMAL, 0, front, 4, new Toll(covered, bare));
    }

    private void raise() {
        mind.think(++now, new Senses(3, true, true, 7, 3, 3.3, false, false, false, false, true));
        assertEquals(Stance.GUARD, mind.stance());
    }

    @Test void onItsGuard() {
        raise();
        assertEquals(BlowResult.BLOCKED, mind.answer(hit(BlowKind.COMBO, true, 12, 4), now).result());
        assertEquals(0.88f, mind.posture(), 1e-4);
        assertEquals(BlowResult.BLOCKED, mind.answer(hit(BlowKind.DASH_HIT, true, 12, 6), now).result());
        assertEquals(0.76f, mind.posture(), 1e-4);
        assertEquals(BlowResult.BLOCKED, mind.answer(hit(BlowKind.ROLL_HIT, true, 10, 5), now).result());
        assertEquals(0.66f, mind.posture(), 1e-4);
    }
    @Test void andWithoutIt() {
        assertEquals(BlowResult.LANDS, mind.answer(hit(BlowKind.DASH_HIT, false, 12, 6), now).result());
        assertEquals(0.94f, mind.posture(), 1e-4);
        mind.answer(hit(BlowKind.COMBO, false, 8, 0), now);
        assertEquals(0.94f, mind.posture(), 1e-4);
        mind.answer(hit(BlowKind.CRITICAL, false, 60, 15), now); // As the strike says: no parry has opened it.
        assertEquals(0.79f, mind.posture(), 1e-4);
    }
    /** A parry takes 35 and its critical 15, once: neither the strike nor the knight counts the half again. */
    @Test void theCriticalOfAParryCountsOnce() {
        mind.parried(now, Parry.NORMAL);
        mind.answer(hit(BlowKind.CRITICAL, false, 60, 30), now + 7);
        assertEquals(0.50f, mind.posture(), 1e-4);
        mind.answer(hit(BlowKind.CRITICAL, false, 60, 30), now + 23);
        assertEquals(0.20f, mind.posture(), 1e-4, "and only the first one takes half");
    }
    /** With the 35 of a parry it breaks somebody new. On its guard it takes what it always has. */
    @Test void aConvergenceUncovered() {
        Hit sphere = new Hit(BlowKind.CONVERGENCE, WeaponKind.NORMAL, 0, false, 0);
        mind.answer(sphere, now);
        assertEquals(1, mind.posture(), "without the new core, nothing");
        KnightMind other = new KnightMind(T.withNewCore(), () -> 0f, now);
        other.answer(sphere, now);
        assertEquals(0.35f, other.posture(), 1e-4);
        other = new KnightMind(T.withNewCore(), () -> 0f, now);
        other.parried(now, Parry.NORMAL);
        assertEquals(60, other.answer(sphere, now + 24).stagger());
        assertEquals(Stance.BROKEN, other.stance());
    }
    /** Two of each break it. */
    @Test void twoParriesAndTheirCriticalsBreakIt() {
        for (int i = 0; i < 2; i++) {
            assertEquals(0, mind.parried(now, Parry.NORMAL));
            mind.answer(hit(BlowKind.CRITICAL, false, 60, 30), now + 7);
        }
        assertEquals(Stance.BROKEN, mind.stance());
    }
    /** A form says itself what each cut is worth, and half of it without a guard in the way. */
    @Test void aForm() {
        assertEquals(new Toll(22, 11), Toll.of(22));
        assertEquals(BlowResult.LANDS, mind.answer(new Hit(BlowKind.FORM, WeaponKind.LIGHT, 0, false, 4, Toll.of(22)), now).result());
        assertEquals(0.89f, mind.posture(), 1e-4);
        raise();
        float before = mind.posture();
        assertEquals(BlowResult.BLOCKED, mind.answer(new Hit(BlowKind.FORM, WeaponKind.LIGHT, 0, true, 4, Toll.of(22)), now).result());
        assertEquals(before - 0.22f, mind.posture(), 1e-4);
    }
    /** The other blade repeats a hit that it has already answered: it is neither one more hit nor one more block. */
    @Test void theSecondEdgeIsPartOfTheHitItFollows() {
        Hit bare = new Hit(BlowKind.SECOND_EDGE, WeaponKind.LIGHT, 0, false, 4);
        for (int i = 0; i < 30; i++) {
            assertEquals(BlowResult.LANDS, mind.answer(bare, now).result());
        }
        assertEquals(1, mind.posture(), 1e-4);
        raise();
        assertEquals(BlowResult.BLOCKED, mind.answer(new Hit(BlowKind.SECOND_EDGE, WeaponKind.LIGHT, 0, true, 4), now).result());
        assertEquals(1, mind.posture(), 1e-4);
    }
    @Test void aBareBodyCanBreakToo() {
        mind.answer(hit(BlowKind.DASH_HIT, false, 12, 100), now);
        assertEquals(Stance.BROKEN, mind.stance());
    }
    @Test void aCriticalGoesThroughItsGuard() {
        raise();
        assertEquals(BlowResult.LANDS, mind.answer(hit(BlowKind.CRITICAL, true, 60, 30), now).result());
        assertEquals(0.40f, mind.posture(), 1e-4);
    }
}
