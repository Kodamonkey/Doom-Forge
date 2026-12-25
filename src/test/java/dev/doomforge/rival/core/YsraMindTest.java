package dev.doomforge.rival.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.combat.core.WeaponKind;
import dev.doomforge.foe.core.Attack;
import dev.doomforge.foe.core.BlowKind;
import dev.doomforge.rival.core.Pillars.Place;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.SplittableRandom;
import org.junit.jupiter.api.Test;

class YsraMindTest {
    private static final YsraTuning T = YsraTuning.defaults();
    private static final long START = 1000;
    private final YsraMind mind = new YsraMind(T, () -> 0.5f, START);

    private static Senses at(double distance, boolean cornered) {
        return new Senses(distance, true, true, 0, 0, 3.3, false, false, false, cornered, true);
    }

    private static Hit slash() { return new Hit(BlowKind.COMBO, WeaponKind.NORMAL, 0, true, 5); }

    private void struckThreeTimes(long now) {
        for (int i = 0; i < 3; i++) mind.answer(slash(), now + i);
    }

    @Test
    void hitInARowSheGoesAwayEvenWithHerBackToTheEdge() {
        mind.told(1, false, true);
        mind.think(START, at(2.8, true));
        struckThreeTimes(START);
        Plan plan = mind.think(START + 3, at(2.8, true));
        assertEquals(Stance.FADING, mind.stance());
        assertEquals(Plan.Dodge.NONE, plan.dodge());
        assertNull(plan.attack());
    }

    @Test
    void nothingTouchesHerWhileSheGoes() {
        mind.told(1, false, true);
        struckThreeTimes(START);
        mind.think(START + 3, at(4, false));
        for (BlowKind kind : BlowKind.values()) {
            assertTrue(mind.answer(new Hit(kind, WeaponKind.NORMAL, 0, true, 5), START + 5).dodges(), kind.toString());
        }
        for (int i = 4; i < 3 + T.blink().ticks(); i++) {
            assertNull(mind.think(START + i, at(4, false)).attack());
            assertEquals(Stance.FADING, mind.stance());
        }
        mind.think(START + 3 + T.blink().ticks(), at(9, false));
        assertNotEquals(Stance.FADING, mind.stance());
    }

    @Test
    void withNowhereToGoSheLeapsLikeAnyOther() {
        mind.told(1, false, false);
        struckThreeTimes(START);
        assertEquals(Plan.Dodge.BACK, mind.think(START + 3, at(2.8, false)).dodge());
        assertEquals(Stance.RETREAT, mind.stance());
    }

    @Test
    void shePutsUpWithNothingFromWhoeverStrikesHerFromBelow() {
        mind.told(1, true, true);
        assertNull(firstAttack(0, 400), "She waits for whoever has fallen");
        mind.answer(new Hit(BlowKind.BOLT, WeaponKind.NORMAL, 0, true, 5), START + 400);
        assertNotNull(firstAttack(401, 500));
    }

    /** What she casts at somebody in sight between those two ticks, or null. */
    private Attack firstAttack(int from, int to) {
        for (int i = from; i < to; i++) {
            Plan plan = mind.think(START + i, at(8, false));
            if (plan.attack() != null) return plan.attack();
        }
        return null;
    }

    @Test
    void chasedForLongSheChangesPlaceByHerself() {
        mind.told(1, false, true);
        boolean gone = false;
        for (int i = 0; i < T.blink().everyMax() + 40 && !gone; i++) {
            mind.think(START + i, at(5, false));
            gone = mind.stance() == Stance.FADING;
        }
        assertTrue(gone);
    }

    @Test
    void sheWaitsForWhoeverFell() {
        mind.told(0.3f, true, true);
        for (int i = 0; i < 500; i++) {
            Plan plan = mind.think(START + i, at(14, false));
            assertNull(plan.attack());
            assertEquals(Plan.Feet.STAND, plan.feet());
        }
    }

    @Test
    void atHalfHerHealthSheAsksForTheDarkOnceAndOnlyOnce() {
        mind.told(0.5f, false, true);
        Plan plan = mind.think(START, at(8, false));
        assertNotNull(plan.attack());
        assertEquals(YsraBlows.DARK, plan.attack().blows().getFirst().id());
        assertFalse(mind.dark(), "Not until it lands.");
        mind.darken();
        for (int i = 1; i < 300; i++) {
            plan = mind.think(START + i, at(8, false));
            assertTrue(plan.attack() == null || !plan.attack().blows().getFirst().id().equals(YsraBlows.DARK));
        }
        mind.rest(START + 400);
        assertFalse(mind.dark());
    }

    @Test
    void nobodyTakesTheDarkFromHerHands() {
        mind.told(0.4f, false, true);
        mind.began(mind.think(START, at(2, false)).attack(), START);
        assertEquals(Answer.LANDS, mind.answer(new Hit(BlowKind.CRITICAL, WeaponKind.HEAVY, 2, true, 0), START + 1));
        assertEquals(0, mind.reels(20));
        assertEquals(1, mind.takes(true), "It is an opening for whoever dares.");
        mind.darken();
        assertEquals(20, mind.reels(20));
    }

    @Test
    void herVeilsHelpHerOnlyWhileHerHandsAreFree() {
        assertEquals(1, mind.takes(true));
        assertEquals(T.veil(), mind.takes(false));
    }

    // Where she goes.

    private static final Place MIDDLE = new Place(0, 0);

    @Test
    void sheComesOutInFrontOfAPillarAndNotInsideIt() {
        Place at = Pillars.beside(new Place(7.6, 0), MIDDLE);
        assertEquals(5.9, at.x(), 1e-6);
        assertEquals(0, at.z(), 1e-6);
    }

    @Test
    void neverNextToAnybodyNorWhereSheAlreadyIs() {
        SplittableRandom random = new SplittableRandom(4);
        List<Place> all = Pillars.without(MIDDLE);
        Set<Place> seen = new HashSet<>();
        for (int i = 0; i < 2000; i++) {
            Place self = all.get(random.nextInt(5));
            List<Place> people = List.of(new Place(random.nextDouble(-10, 10), random.nextDouble(-10, 10)),
                    new Place(random.nextDouble(-10, 10), random.nextDouble(-10, 10)));
            Place next = Pillars.next(all, self, people, 5, () -> (float) random.nextDouble());
            if (next == null) continue;
            seen.add(next);
            assertNotEquals(self, next);
            for (Place who : people) assertTrue(next.to(who) >= 5);
        }
        assertEquals(5, seen.size());
    }

    @Test
    void withNoPillarLeftThereIsNowhereToGo() {
        assertNull(Pillars.next(List.of(), MIDDLE, List.of(), 5, () -> 0));
        assertNull(Pillars.next(List.of(new Place(1, 1)), MIDDLE, List.of(), 5, () -> 0), "Here is not somewhere else.");
    }
}
