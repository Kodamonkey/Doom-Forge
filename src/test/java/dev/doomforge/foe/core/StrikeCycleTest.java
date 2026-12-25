package dev.doomforge.foe.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.foe.core.StrikeCycle.Event;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class StrikeCycleTest {
    private static final double REACH = 1.43;

    /** Tick on which each event happens, except the ones on which nothing does. */
    private static Map<Integer, Event> play(StrikeCycle cycle, int ticks) {
        Map<Integer, Event> out = new LinkedHashMap<>();
        for (int i = 1; i <= ticks; i++) {
            Event e = cycle.tick();
            if (e != Event.NONE) out.put(i, e);
        }
        return out;
    }

    @Test
    void aZombieWarnsLandsAndRests() {
        StrikeCycle cycle = new StrikeCycle();
        cycle.begin(FoeKind.ZOMBIE.attack(14, 16, REACH));
        assertEquals(Map.of(10, Event.LOCKED, 14, Event.LANDS, 15, Event.RESTS, 31, Event.OVER), play(cycle, 60));
        assertFalse(cycle.busy());
        assertNull(cycle.blow());
    }

    @Test
    void phasesFollowTheTicks() {
        StrikeCycle cycle = new StrikeCycle();
        assertEquals(StrikePhase.NONE, cycle.phase());
        cycle.begin(FoeKind.BABY.attack(9, 12, REACH));
        play(cycle, 8);
        assertEquals(StrikePhase.WINDUP, cycle.phase());
        cycle.tick();
        assertEquals(StrikePhase.ACTIVE, cycle.phase());
        cycle.tick();
        assertEquals(StrikePhase.RECOVERY, cycle.phase());
    }

    @Test
    void shortWarningsAreLockedLater() {
        assertEquals(4, Blow.of("a", 14, 16, REACH).lock());
        assertEquals(2, Blow.of("a", 13, 16, REACH).lock());
        StrikeCycle cycle = new StrikeCycle();
        cycle.begin(FoeKind.BABY.attack(9, 12, REACH));
        play(cycle, 6);
        assertFalse(cycle.locked());
        cycle.tick();
        assertTrue(cycle.locked());
    }

    @Test
    void stepsForwardOnTheLastFourTicks() {
        StrikeCycle cycle = new StrikeCycle();
        cycle.begin(FoeKind.ZOMBIE.attack(14, 16, REACH));
        int steps = 0;
        for (int i = 1; i <= 20; i++) {
            cycle.tick();
            if (cycle.stepping()) {
                steps++;
                assertTrue(i >= 11 && i <= 14, "tick " + i);
            }
        }
        assertEquals(Blow.STEP_TICKS, steps);
    }

    @Test
    void aVindicatorStrikesTwice() {
        Attack attack = FoeKind.VINDICATOR.attack(10, 20, REACH);
        assertEquals(10, attack.firstImpact());
        assertEquals(20, attack.lastImpact());
        StrikeCycle cycle = new StrikeCycle();
        cycle.begin(attack);
        assertEquals(Map.of(8, Event.LOCKED, 10, Event.LANDS, 11, Event.NEXT, 18, Event.LOCKED, 20, Event.LANDS,
                21, Event.RESTS, 41, Event.OVER), play(cycle, 60));
    }

    @Test
    void aLeapEndsWhenItLands() {
        StrikeCycle cycle = new StrikeCycle();
        cycle.begin(FoeKind.SPIDER_LEAP.attack(12, 16, REACH));
        play(cycle, 12);
        assertEquals(StrikePhase.ACTIVE, cycle.phase());
        for (int i = 0; i < 7; i++) assertEquals(Event.HITTING, cycle.tick());
        cycle.endActive();
        assertEquals(8, cycle.activeTicks());
        assertEquals(Event.RESTS, cycle.tick());
        assertEquals(Map.of(16, Event.OVER), play(cycle, 30));
    }

    @Test
    void aLeapThatNeverLandsEndsToo() {
        StrikeCycle cycle = new StrikeCycle();
        cycle.begin(FoeKind.SPIDER_LEAP.attack(12, 16, REACH));
        assertEquals(12 + 30 - 1 + 16 + 1, play(cycle, 100).entrySet().stream()
                .filter(e -> e.getValue() == Event.OVER).findFirst().orElseThrow().getKey());
    }

    @Test
    void knowsHowLongItStaysDangerous() {
        StrikeCycle cycle = new StrikeCycle();
        cycle.begin(FoeKind.VINDICATOR.attack(10, 20, REACH));
        assertEquals(20, cycle.untilLastImpact());
        play(cycle, 15);
        assertEquals(5, cycle.untilLastImpact());
        play(cycle, 7);
        assertTrue(cycle.untilLastImpact() < 0);
    }

    @Test
    void aCutAttackIsOver() {
        StrikeCycle cycle = new StrikeCycle();
        cycle.begin(FoeKind.ZOMBIE.attack(14, 16, REACH));
        play(cycle, 5);
        cycle.cut();
        assertEquals(StrikePhase.NONE, cycle.phase());
        assertEquals(Event.NONE, cycle.tick());
    }

    @Test
    void badDataIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> Blow.of("a", 0, 5, REACH));
        assertThrows(IllegalArgumentException.class, Attack::of);
    }

    @Test
    void theWarningSaysWhatStopsABlow() {
        Blow blow = Blow.of("a", 10, 10, REACH);
        assertTrue(blow.guardable() && blow.parryable());
        assertTrue(blow.power(BlowPower.STRONG).parryable());
        assertFalse(blow.power(BlowPower.UNSTOPPABLE).guardable());
        assertFalse(blow.power(BlowPower.MAGIC).parryable());
        Blow sweep = blow.power(BlowPower.STRONG).defences(true, false);
        assertTrue(sweep.guardable());
        assertFalse(sweep.parryable());
    }
}
