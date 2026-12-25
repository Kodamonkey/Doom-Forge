package dev.doomforge.combat.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.doomforge.combat.core.ShiftOrder.Does;
import dev.doomforge.combat.core.ShiftOrder.Facts;
import org.junit.jupiter.api.Test;

class ShiftOrderTest {
    /** On the ground, pushing somewhere, and nothing else. */
    static Facts walking() {
        Facts f = new Facts();
        f.moving = true;
        return f;
    }
    static Does choose(Facts f) { return ShiftOrder.choose(f); }

    @Test void inTheAirItLetsGoDivesOrRollsOnLanding() {
        Facts f = walking();
        f.onGround = false; f.sinceFight = 0; f.sprinting = true; f.warned = true; f.falling = true;
        assertEquals(Does.LANDING_ROLL, choose(f));
        f.gliding = true;
        assertEquals(Does.DIVE, choose(f));
        f.hanging = true;
        assertEquals(Does.LET_GO, choose(f));
    }
    @Test void afterAStrikeOrAGuardItRolls() {
        Facts f = walking();
        f.sprinting = true; f.sinceFight = 10;
        assertEquals(Does.ROLL, choose(f));
        f.sinceFight = 11;
        assertEquals(Does.SLIDE, choose(f));
    }
    @Test void runningItSlides() {
        Facts f = walking();
        f.sprinting = true; f.warned = true;
        assertEquals(Does.SLIDE, choose(f));
    }
    @Test void underAWarningItRolls() {
        Facts f = walking();
        f.warned = true;
        assertEquals(Does.ROLL, choose(f));
    }
    @Test void otherwiseItCrouches() { assertEquals(Does.CROUCH, choose(walking())); }
    @Test void withoutADirectionItNeverRolls() {
        Facts f = new Facts();
        f.sinceFight = 0; f.warned = true;
        assertEquals(Does.CROUCH, choose(f));
    }
    /** What the Arena does not bring answers no: in the air there is no roll either. */
    @Test void inTheAirWithNothingToDoItIsTheKeyOfToday() {
        Facts f = walking();
        f.onGround = false; f.sinceFight = 0; f.warned = true;
        assertEquals(Does.CROUCH, choose(f));
    }
}
