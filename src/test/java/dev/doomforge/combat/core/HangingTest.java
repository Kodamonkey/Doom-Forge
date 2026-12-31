package dev.doomforge.combat.core;

import static org.junit.jupiter.api.Assertions.*;

import dev.doomforge.combat.core.CutMatrix.Action;
import dev.doomforge.mobility.core.MobilityMove;
import dev.doomforge.mobility.core.Stance;
import org.junit.jupiter.api.Test;

/** What the hands may do while they hold an edge, or help over something. */
class HangingTest {
    private final Footwork feet = new Footwork();
    private final ComboState combo = new ComboState();

    private void moves(MobilityMove move, long now) {
        feet.moves(move, now, 6, 0, combo);
    }

    private StrikeChoice.Facts facts(MoveTable table, long now) {
        return feet.facts(table, false, false, now);
    }

    @Test void theyHangUntilSomethingEndsIt() {
        moves(MobilityMove.LEDGE, 100);
        assertEquals(Stance.LEDGE, feet.stance(100));
        assertEquals(Stance.LEDGE, feet.stance(5000), "the edge itself has no end: the grip counts");
        assertFalse(feet.holds(Action.STRIKE, 100));
        assertFalse(feet.holds(Action.DASH, 100));
        moves(MobilityMove.LEDGE_JUMP, 200);
        assertEquals(Stance.NONE, feet.stance(200));
    }

    @Test void twoStrikesAndTheThirdLetsGo() {
        moves(MobilityMove.LEDGE, 100);
        for (int i = 0; i < 2; i++) {
            StrikeChoice.Facts facts = facts(MoveTable.SWORD, 104 + 8 * i);
            assertTrue(facts.onWall);
            assertTrue(facts.moves.contains(Move.WALL));
            feet.struck(Move.WALL, 104 + 8 * i);
            assertEquals(Stance.LEDGE, feet.stance(104 + 8 * i));
        }
        assertFalse(facts(MoveTable.SWORD, 120).onWall);
        feet.struck(Move.CHAIN, 120);
        assertEquals(Stance.NONE, feet.stance(120));
    }

    @Test void aStrikeThatIsNotForTheWallLetsGo() {
        moves(MobilityMove.LEDGE, 100);
        feet.struck(Move.CRITICAL, 104);
        assertEquals(Stance.NONE, feet.stance(104));
    }

    @Test void onTheGroundNobodyStrikesFromAWall() {
        assertFalse(facts(MoveTable.SWORD, 100).onWall);
        assertFalse(facts(MoveTable.SWORD, 100).moves.contains(Move.WALL));
    }

    @Test void goingUpKeepsTheClicksUntilTheTop() {
        moves(MobilityMove.LEDGE, 100);
        moves(MobilityMove.CLIMB_UP, 110);
        assertTrue(feet.holds(Action.STRIKE, 110));
        assertTrue(feet.holds(Action.SPELL, 117));
        assertFalse(feet.holds(Action.STRIKE, 118));
        assertEquals(Stance.NONE, feet.stance(118));
    }

    @Test void overALowWallTheDashWaitsForTheGround() {
        moves(MobilityMove.VAULT, 100);
        assertFalse(feet.holds(Action.STRIKE, 101), "it leaves with a strike of the air");
        assertTrue(feet.holds(Action.DASH, 101));
        assertFalse(feet.holds(Action.DASH, 108));
        assertTrue(feet.jumping());
    }

    @Test void aBlowThatGetsThroughLetsGo() {
        assertFalse(feet.hurt(90));
        for (MobilityMove move : new MobilityMove[] {MobilityMove.LEDGE, MobilityMove.CLIMB_UP}) {
            moves(move, 100);
            assertTrue(feet.hurt(102));
            assertEquals(Stance.NONE, feet.stance(102));
        }
    }

    @Test void aStrikeThatTheServerCorrectsCountsOnce() {
        moves(MobilityMove.LEDGE, 100);
        feet.struck(Move.WALL, 104);
        feet.corrected(Move.WALL, Move.CHAIN, 106);
        assertTrue(facts(MoveTable.SWORD, 114).onWall, "it was one strike");
        feet.struck(Move.WALL, 114);
        assertEquals(Stance.LEDGE, feet.stance(114));
        assertFalse(facts(MoveTable.SWORD, 124).onWall);
        feet.corrected(Move.WALL, Move.CHAIN, 124);
        assertEquals(Stance.LEDGE, feet.stance(124), "and correcting the second does not let go");
    }

    @Test void correctedIntoOneThatLeavesItLetsGo() {
        moves(MobilityMove.LEDGE, 100);
        feet.struck(Move.WALL, 104);
        feet.corrected(Move.WALL, Move.ANSWER, 106);
        assertEquals(Stance.NONE, feet.stance(106));
    }

    @Test void theThirdStillLetsGoAfterACorrection() {
        moves(MobilityMove.LEDGE, 100);
        feet.struck(Move.WALL, 104);
        feet.struck(Move.WALL, 114);
        feet.struck(Move.CHAIN, 124);
        feet.corrected(Move.CHAIN, Move.WALL, 126);
        assertEquals(Stance.NONE, feet.stance(126));
    }

    @Test void whoeverTearsSomebodyOffGoesOnHanging() {
        moves(MobilityMove.LEDGE, 100);
        for (int i = 0; i < 4; i++) {
            feet.struck(Move.SILENT, 104 + 10 * i);
            assertEquals(Stance.LEDGE, feet.stance(104 + 10 * i));
        }
        assertTrue(facts(MoveTable.SWORD, 150).onWall, "and has both strikes left");
        feet.struck(Move.WALL, 150);
        feet.corrected(Move.WALL, Move.SILENT, 151);
        feet.struck(Move.WALL, 160);
        assertTrue(facts(MoveTable.SWORD, 170).onWall, "one that was no strike of the wall after all does not count");
    }

    /** Core sequences, 6.9. */
    @Test void everyWeaponHasAStrikeForTheWall() {
        for (WeaponKind kind : WeaponKind.values()) {
            moves(MobilityMove.LEDGE, 100);
            assertTrue(facts(MoveTableTest.table(kind), 104).moves.contains(Move.WALL), kind.name());
        }
        MoveSpec sword = MoveTable.SWORD.spec(Move.WALL, 0);
        MoveSpec heavy = MoveTableTest.table(WeaponKind.HEAVY).spec(Move.WALL, 0);
        MoveSpec light = MoveTableTest.table(WeaponKind.LIGHT).spec(Move.WALL, 0);
        assertEquals(140, sword.arc());
        assertEquals(java.util.List.of(5, 3, 6, 20), java.util.List.of(heavy.windup(), heavy.active(), heavy.recovery(), heavy.posture()));
        assertEquals(java.util.List.of(4.0, 160.0), java.util.List.of(heavy.reach(), heavy.arc()));
        assertEquals(1.10f, heavy.damage());
        assertEquals(java.util.List.of(2, 2, 2, 8), java.util.List.of(light.windup(), light.active(), light.recovery(), light.posture()));
        assertEquals(java.util.List.of(2.25, 140.0), java.util.List.of(light.reach(), light.arc()));
        assertEquals(0.80f, light.damage());
    }
}
