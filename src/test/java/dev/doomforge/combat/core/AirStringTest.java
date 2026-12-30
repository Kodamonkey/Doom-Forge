package dev.doomforge.combat.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class AirStringTest {
    final AirString air = new AirString();

    @ParameterizedTest
    @CsvSource({"true,1,0,true", "false,5,0,false", "false,6,0,true", "false,4,2,true", "false,3,2,false", "false,7,-2,false",
            "false,8,-2,true", "true,1,-2,true", "false,0,2,false"})
    void aStepDownIsNoFlight(boolean jumped, int airTicks, int slack, boolean flies) {
        assertEquals(flies, AirString.flies(jumped, airTicks, slack));
    }

    @Test void twoStrikesAndASlamInEachFlight() {
        StrikeChoice.Facts f = facts(true, false);
        assertEquals(Move.AIR, StrikeChoice.choose(f).move());
        air.gave(Move.AIR);
        assertEquals(1, air.next());
        assertEquals(Move.AIR, StrikeChoice.choose(facts(true, false)).move());
        assertEquals(Move.SLAM, StrikeChoice.choose(facts(true, true)).move(), "the button held down after one of them");
        air.gave(Move.AIR);
        assertEquals(Move.SLAM, StrikeChoice.choose(facts(true, false)).move());
        air.gave(Move.SLAM);
        assertEquals(Move.CHAIN, StrikeChoice.choose(facts(true, false)).move(), "the string is over");
        assertTrue(air.struck(), "and there is no plunge either");
        air.landed();
        assertFalse(air.struck());
        assertEquals(0, air.next());
        assertEquals(Move.AIR, StrikeChoice.choose(facts(true, false)).move());
    }
    @Test void holdingTheButtonFromTheGroundIsNoSlam() {
        assertEquals(Move.AIR, StrikeChoice.choose(facts(true, true)).move());
    }
    @Test void onTheGroundItSaysNothing() {
        air.gave(Move.CHAIN);
        air.gave(Move.LAUNCH);
        assertFalse(air.struck());
        assertEquals(Move.CHAIN, StrikeChoice.choose(facts(false, false)).move());
    }
    @Test void aStrikeThatFindsSomebodyHoldsBothUpAndTheSecondLess() {
        assertEquals(0.20, AirString.lift(0, -0.4), 1e-9);
        assertEquals(0.18, AirString.lift(1, -0.4), 1e-9);
        assertEquals(0.5, AirString.lift(0, 0.5), 1e-9, "never slower than it was going");
    }

    private StrikeChoice.Facts facts(boolean flies, boolean held) {
        StrikeChoice.Facts f = new StrikeChoice.Facts();
        f.moves = StrikeChoice.ARENA;
        f.held = held;
        air.read(f, flies, MoveTable.SWORD);
        return f;
    }
}
