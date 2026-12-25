package dev.doomforge.ruin.core;

import static org.junit.jupiter.api.Assertions.*;

import dev.doomforge.ruin.core.TrapClock.Event;
import dev.doomforge.ruin.core.TrapClock.Guard;
import dev.doomforge.ruin.core.TrapClock.Phase;
import org.junit.jupiter.api.Test;

class TrapClockTest {
    private static Event see(TrapClock clock) {
        return clock.tick(true, false, Guard.GONE, true);
    }

    private static int untilRelease(TrapClock clock) {
        int ticks = 1;
        while (see(clock) != Event.RELEASE) {
            assertTrue(++ticks < 200);
        }
        return ticks;
    }

    private static TrapClock out() {
        TrapClock clock = new TrapClock(true);
        see(clock);
        untilRelease(clock);
        return clock;
    }

    @Test void warnsASecondAheadAndOnlyOnce() {
        TrapClock clock = new TrapClock(false);
        assertEquals(Event.NONE, clock.tick(false, false, Guard.GONE, false));
        assertEquals(Event.MARK, see(clock));
        assertEquals(TrapClock.RISE_TICKS, untilRelease(clock));
        assertTrue(TrapClock.RISE_TICKS >= 20);
        assertEquals(Phase.SPENT, clock.phase());
        for (int i = 0; i < 500; i++) {
            assertEquals(Event.NONE, see(clock));
        }
    }

    @Test void onceSeenItComesOutEvenIfNobodyLooks() {
        TrapClock clock = new TrapClock(false);
        see(clock);
        Event last = Event.NONE;
        for (int i = 0; i < TrapClock.RISE_TICKS; i++) {
            last = clock.tick(false, false, Guard.GONE, false);
        }
        assertEquals(Event.RELEASE, last);
    }

    @Test void inPeaceItStaysAsItIs() {
        TrapClock clock = new TrapClock(false);
        assertEquals(Event.NONE, clock.tick(true, true, Guard.GONE, true));
        assertEquals(Phase.ARMED, clock.phase());
        see(clock);
        assertEquals(Event.REARM, clock.tick(true, true, Guard.GONE, true));
        assertEquals(Phase.ARMED, clock.phase());
        assertEquals(Event.MARK, see(clock));
    }

    @Test void aGuardianThatIsGoneComesBackOnceNobodyIsNear() {
        TrapClock clock = out();
        for (int i = 0; i < 1000; i++) {
            assertEquals(Event.NONE, clock.tick(false, false, Guard.GONE, true));
        }
        int ticks = 1;
        while (clock.tick(false, false, Guard.GONE, false) != Event.REARM) {
            ticks++;
        }
        assertEquals(TrapClock.GONE_TICKS, ticks);
        assertEquals(Phase.ARMED, clock.phase());
        assertEquals(Event.MARK, see(clock));
    }

    @Test void aGuardianThatIsStillThereKeepsItWaiting() {
        TrapClock clock = out();
        for (int i = 0; i < 1000; i++) {
            assertEquals(Event.NONE, clock.tick(false, false, i % 50 == 0 ? Guard.THERE : Guard.GONE, false));
        }
        assertEquals(Phase.OUT, clock.phase());
    }

    @Test void deadIsForEver() {
        TrapClock clock = out();
        clock.tick(false, false, Guard.DEAD, false);
        assertEquals(Phase.SPENT, clock.phase());
        TrapClock told = out();
        told.spend();
        for (int i = 0; i < 500; i++) {
            assertEquals(Event.NONE, told.tick(true, false, Guard.GONE, false));
        }
    }

    @Test void whatWasRisingWhenTheWorldClosedWaitsAgain() {
        assertEquals(Phase.ARMED, new TrapClock(false, Phase.RISING).phase());
        assertEquals(Phase.OUT, new TrapClock(true, Phase.OUT).phase());
        assertEquals(Phase.ARMED, new TrapClock(false, Phase.OUT).phase());
        assertEquals(Phase.SPENT, new TrapClock(true, Phase.SPENT).phase());
    }
}
