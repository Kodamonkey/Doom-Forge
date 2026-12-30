package dev.doomforge.combat.core;

import static org.junit.jupiter.api.Assertions.*;

import dev.doomforge.mobility.core.Dir;
import org.junit.jupiter.api.Test;

class AdvanceTest {
    private static final Dir NORTH = new Dir(0, 1);

    private static double turned(Dir way, Dir from) {
        return Math.toDegrees(Math.atan2(way.x() * from.z() - way.z() * from.x(), way.x() * from.x() + way.z() * from.z()));
    }
    private static Dir at(double degrees) { return new Dir(Math.sin(Math.toRadians(degrees)), Math.cos(Math.toRadians(degrees))); }

    @Test void itGoesForWhoeverIsAlmostAhead() {
        Dir to = Advance.towards(NORTH, 3 * at(10).x(), 3 * at(10).z());
        assertEquals(10, turned(to, NORTH), 1e-6);
        assertEquals(-10, turned(Advance.towards(NORTH, at(-10).x(), at(-10).z()), NORTH), 1e-6);
    }
    @Test void itTurnsFifteenDegreesAtTheMost() {
        assertEquals(15, turned(Advance.towards(NORTH, at(28).x(), at(28).z()), NORTH), 1e-6);
        assertEquals(-15, turned(Advance.towards(NORTH, at(-60).x(), at(-60).z()), NORTH), 1e-6);
        assertEquals(1, Math.hypot(Advance.towards(NORTH, 5, 1).x(), Advance.towards(NORTH, 5, 1).z()), 1e-9);
    }
    @Test void onTopOfThemItGoesOn() { assertEquals(NORTH, Advance.towards(NORTH, 0, 0)); }

    /** Blocks of each strike of the chain, and of the answer: nucleo.md, section 5. */
    @Test void howFarTheSwordWalks() {
        assertEquals(0.5, far(Move.CHAIN, 0), 1e-9);
        assertEquals(0.5, far(Move.CHAIN, 1), 1e-9);
        assertEquals(0.8, far(Move.CHAIN, 2), 1e-9);
        assertEquals(1.0, far(Move.ANSWER, 0), 1e-9);
        for (Move move : new Move[] {Move.CHAIN, Move.ANSWER}) {
            for (int i = 0; i < MoveTable.SWORD.count(move); i++) {
                assertEquals(MoveTable.SWORD.spec(move, i).windup(), MoveTable.SWORD.spec(move, i).push().size(), "it ends on the contact");
            }
        }
    }
    private static double far(Move move, int place) {
        return MoveTable.SWORD.spec(move, place).push().stream().mapToDouble(d -> d).sum();
    }
}
