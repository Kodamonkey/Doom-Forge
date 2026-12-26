package dev.doomforge.rival.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.combat.core.WeaponKind;
import dev.doomforge.foe.core.BlowKind;
import dev.doomforge.foe.core.BlowResult;
import dev.doomforge.rival.core.Plan.Dodge;
import dev.doomforge.rival.core.Plan.Feet;
import org.junit.jupiter.api.Test;

class ArcanistMindTest {
    private static final ArcanistTuning T = ArcanistTuning.defaults();
    private float luck = 0.99f;
    private long now = 1000;
    private final ArcanistMind mind = new ArcanistMind(T, () -> luck, now);

    private static Senses sees(double distance, int swing, boolean incoming, boolean cornered) {
        return new Senses(distance, true, true, swing, 3, 3.3, false, incoming, false, cornered, true);
    }

    private Plan think(double distance) { return mind.think(++now, sees(distance, 0, false, false)); }

    private Answer hit(BlowKind kind) { return mind.answer(new Hit(kind, WeaponKind.NORMAL, 0, true, 3), now); }

    private String attack(double distance, boolean cornered) {
        Plan plan = mind.think(++now, sees(distance, 0, false, cornered));
        if (plan.attack() == null) return "";
        mind.began(plan.attack(), now);
        mind.ended(false, now += plan.attack().blows().getFirst().length());
        return plan.attack().blows().getFirst().id();
    }

    @Test
    void keepsItsDistance() {
        assertEquals(Feet.BACK_OFF, think(5).feet());
        assertEquals(Feet.CIRCLE, think(10).feet());
    }

    /** Whoever strikes gives up a blow whose target is 12 blocks beyond its reach, so a spell needs a reach. */
    @Test
    void itsSpellsReachFurtherThanWhereItBeginsThem() {
        double furthest = 0;
        for (double d = 8; d < 40; d += 0.5) {
            now += 400;
            if (think(d).attack() != null) furthest = d;
        }
        assertTrue(furthest >= T.bolts().far(), "It casts from " + furthest);
        for (var attack : java.util.List.of(ArcanistBlows.bolt(T), ArcanistBlows.charged(T), ArcanistBlows.repulsion(T))) {
            assertTrue(attack.blows().getFirst().shape().reach() > furthest, attack.blows().getFirst().id());
        }
    }

    @Test
    void raisesTheAegisAtWhatIsThrownAndAtBlowsButNotAllTheTime() {
        mind.think(++now, sees(10, 0, true, false));
        assertEquals(Stance.AEGIS, mind.stance());
        assertEquals(BlowResult.BLOCKED, hit(BlowKind.BOLT).result());
        assertEquals(BlowResult.BLOCKED, hit(BlowKind.COMBO).result());
        assertEquals(BlowResult.BLOCKED, hit(BlowKind.CONVERGENCE).result());
        now += 25;
        mind.think(++now, sees(2.5, 9, true, false));
        assertNotEquals(Stance.AEGIS, mind.stance(), "Spent: this is the moment to go for it.");
        assertEquals(BlowResult.LANDS, hit(BlowKind.COMBO).result());
        now += 80;
        mind.think(++now, sees(2.5, 10, false, false));
        assertEquals(Stance.AEGIS, mind.stance());
    }

    @Test
    void theSecondEdgeIsNotOneMoreHit() {
        for (int i = 0; i < 10; i++) {
            assertEquals(Answer.LANDS, hit(BlowKind.SECOND_EDGE));
        }
        assertNotEquals(Dodge.BACK, think(2).dodge());
    }

    @Test
    void leapsAwayAfterThreeHitsAndOnlyOnce() {
        for (int i = 0; i < 3; i++) hit(BlowKind.COMBO);
        assertEquals(Dodge.BACK, think(2).dodge());
        now += 20;
        for (int i = 0; i < 3; i++) hit(BlowKind.COMBO);
        assertEquals(Dodge.NONE, think(2).dodge());
    }

    @Test
    void throwsAwayWhoeverStaysClose() {
        boolean pushed = false;
        for (int i = 0; i < 40 && !pushed; i++) pushed = attack(2.8, false).equals(ArcanistBlows.REPULSION);
        assertTrue(pushed);
    }

    @Test
    void inACornerItStandsAndFightsWithBothHands() {
        assertEquals(Feet.STAND, mind.think(++now, sees(2, 0, false, true)).feet());
        boolean palm = false;
        boolean repulsion = false;
        for (int i = 0; i < 200; i++) {
            String id = attack(2, true);
            palm |= id.equals(ArcanistBlows.PALM);
            repulsion |= id.equals(ArcanistBlows.REPULSION);
        }
        assertTrue(palm && repulsion);
    }

    @Test
    void howLongEachThingHoldsIt() {
        assertEquals(20, hit(BlowKind.CRITICAL).stagger());
        assertEquals(10, hit(BlowKind.REPULSION).stagger());
        assertEquals(0, hit(BlowKind.BOLT).stagger());
        assertEquals(0, mind.parried(now), "The common one.");
    }

    @Test
    void doesNotShootAtFarnessNorAtWhomItDoesNotSee() {
        for (int i = 0; i < 100; i++) {
            assertNull(mind.think(++now, new Senses(10, true, true, 0, 0, 3.3, false, false, true, false, true)).attack());
            assertNull(mind.think(++now, new Senses(10, false, true, 0, 0, 3.3, false, false, false, false, true)).attack());
        }
    }
}
