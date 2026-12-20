package dev.doomforge.mobility.core;

import static dev.doomforge.mobility.core.Flag.*;
import static dev.doomforge.mobility.core.MobilityMove.*;
import static dev.doomforge.mobility.core.RejectReason.*;
import static dev.doomforge.mobility.core.Side.*;
import static dev.doomforge.mobility.core.TestFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.EnumSet;
import org.junit.jupiter.api.Test;

class MobilityServiceTest {
    @Test void acceptedConsumesAndRecords() {
        var s = airborne(5); float[] spent = {0};
        Decision d = MobilityService.request(DOUBLE_JUMP, s, facts(15f, 100), T, a -> { spent[0] += a; return true; });
        assertTrue(d.accepted()); assertEquals(2.0f, spent[0]); assertEquals(1, s.airJumpsUsed());
    }
    @Test void rejectedDoesNotConsume() {
        var s = airborne(5); boolean[] called = {false};
        MobilityService.request(DOUBLE_JUMP, s, facts(15f, 100, GROUNDED), T, a -> { called[0] = true; return true; });
        assertFalse(called[0]); assertEquals(0, s.airJumpsUsed());
    }
    @Test void chargesTheScaledCost() {
        var s = airborne(5); float[] spent = {0};
        var heavy = new MobilityFacts(EnumSet.noneOf(Flag.class), 15f, 1.5f, 100);
        MobilityService.request(DOUBLE_JUMP, s, heavy, T, a -> { spent[0] += a; return true; });
        assertEquals(3.0f, spent[0]);
    }
    @Test void portRefusalBecomesNoStamina() {
        var s = airborne(5);
        Decision d = MobilityService.request(AIR_DASH, s, facts(15f, 100), T, a -> false);
        assertEquals(NO_STAMINA, d.reason()); assertEquals(0, s.airDashesUsed());
    }
}
