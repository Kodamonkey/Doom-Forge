package dev.doomforge.combat.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.EnumSet;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class GuardStateTest {
    static final GuardTuning T = GuardTuning.defaults();
    static final Set<ComboFlag> OK = EnumSet.noneOf(ComboFlag.class);
    final GuardState g = new GuardState();

    boolean press(long now) {
        boolean opens = g.press(now, T, false);
        g.update(now, OK, false, T);
        return opens;
    }
    boolean parries(long now) { return g.parries(now, T.parryTicks()); }

    @Test void aBlowOneToFiveTicksAfterThePressIsParried() {
        assertTrue(press(100));
        for (int t = 1; t <= 5; t++) assertTrue(parries(100 + t), "tick " + t);
    }
    @Test void theSixthIsAlreadyGuard() {
        press(100);
        assertFalse(parries(106)); assertTrue(g.up(106, T));
    }
    @Test void twoMoreTicksWithTheSteadyPulse() {
        press(100);
        assertTrue(g.parries(107, T.parryTicks() + 2)); assertFalse(g.parries(108, T.parryTicks() + 2));
    }
    @Test void aTapStillParriesAfterLettingGo() {
        press(100); g.hold(false); g.update(101, OK, false, T);
        assertTrue(parries(104)); assertFalse(g.stance());
    }
    @Test void theGuardIsUpTwoTicksAfterThePress() {
        press(100);
        assertTrue(g.stance()); assertFalse(g.up(101, T)); assertTrue(g.up(102, T));
    }
    @Test void pressingBlindlyGivesNoParry() {
        assertTrue(press(100));
        for (int t = 110; t <= 300; t += 10) assertFalse(press(t), "press at " + t);
    }
    @Test void afterAMissTheNextWindowWaitsTwentyTicks() {
        press(100); assertFalse(press(119));
        press(200); assertTrue(press(220));
    }
    @Test void afterAParryTenAreEnough() {
        press(100); g.markParried();
        assertFalse(press(109));
        press(200); g.markParried();
        assertTrue(press(210));
    }
    @Test void aWholeGroupIsParriedInOneWindow() {
        press(100); g.markParried();
        assertTrue(parries(103));
    }
    @Test void theServerForgivesALittleBetweenPresses() {
        g.press(100, T, true); assertTrue(g.press(118, T, true)); assertFalse(g.press(135, T, true));
    }
    @Test void aGuardThatComesBackDoesNotParry() {
        press(100); g.update(110, OK, true, T);
        assertFalse(g.stance());
        g.update(118, OK, false, T);
        assertTrue(g.stance()); assertFalse(parries(119)); assertFalse(g.up(119, T)); assertTrue(g.up(120, T));
    }
    @Test void strikingClosesTheWindow() {
        press(100); g.update(101, OK, true, T);
        assertFalse(parries(102));
    }
    @Test void aDashLowersTheGuardButLeavesTheWindow() {
        press(100); g.update(101, EnumSet.of(ComboFlag.DASHING), false, T);
        assertFalse(g.stance()); assertTrue(parries(103));
    }
    @ParameterizedTest
    @EnumSource(value = ComboFlag.class, names = "DASHING", mode = EnumSource.Mode.EXCLUDE)
    void busyHandsCoverNothing(ComboFlag flag) {
        press(100); g.update(103, EnumSet.of(flag), false, T);
        assertFalse(g.stance()); assertFalse(parries(103));
        assertTrue(GuardState.busy(EnumSet.of(flag), T));
    }
    @Test void aBrokenGuardNeitherCoversNorParries() {
        press(100); g.breakFor(110, 30);
        g.update(111, OK, false, T);
        assertFalse(g.stance()); assertFalse(press(135)); assertFalse(parries(136)); assertEquals(5, g.brokenTicks(135));
        g.update(140, OK, false, T);
        assertTrue(g.stance());
        assertTrue(press(141));
    }
    @Test void lettingGoLowersIt() {
        press(100); g.hold(false); g.update(110, OK, false, T);
        assertFalse(g.stance());
    }
    @Test void turnedOffItIsAlwaysBusy() {
        var off = new GuardTuning(false, 2, 120, 0.5f, 1, 30, 5, 20, 10, 30, 6, 12, 2);
        assertTrue(GuardState.busy(OK, off));
    }

    /** The rules of the new core. */
    static final int STEADY = 2;

    boolean pressNew(long now) {
        boolean opens = g.pressPerfect(now, T, false);
        g.update(now, OK, false, T);
        return opens;
    }
    Parry judge(long now) { return g.judge(now, 0, T); }

    /** Measure 10: perfect, perfect, normal, normal, guard. */
    @Test void theFirstTicksOfTheWindowAreAPerfectParry() {
        assertTrue(pressNew(100));
        for (int t = 0; t <= 2; t++) assertEquals(Parry.PERFECT, judge(100 + t), "tick " + t);
        for (int t = 3; t <= 5; t++) assertEquals(Parry.NORMAL, judge(100 + t), "tick " + t);
        assertEquals(Parry.NONE, judge(106)); assertTrue(g.up(106, T));
    }
    @Test void theSteadyPulseOnlyMakesTheNormalParryLonger() {
        pressNew(100);
        assertEquals(Parry.PERFECT, g.judge(102, STEADY, T)); assertEquals(Parry.NORMAL, g.judge(103, STEADY, T));
        assertEquals(Parry.NORMAL, g.judge(106, STEADY, T)); assertEquals(Parry.NORMAL, g.judge(107, STEADY, T));
        assertEquals(Parry.NONE, g.judge(108, STEADY, T));
    }
    @Test void theSecondTryIsShortAndNeverPerfect() {
        pressNew(100);
        assertTrue(pressNew(110));
        for (int t = 0; t <= 2; t++) assertEquals(Parry.NORMAL, g.judge(110 + t, STEADY, T), "tick " + t);
        assertEquals(Parry.NONE, g.judge(113, STEADY, T));
    }
    @Test void theThirdTryOpensNothing() {
        pressNew(100); pressNew(110);
        assertFalse(pressNew(120)); assertEquals(Parry.NONE, judge(120));
        assertFalse(pressNew(139), "every press starts the count again");
    }
    @Test void twentyTicksWithoutPressingClearTheMisses() {
        pressNew(100); pressNew(110); pressNew(120);
        assertTrue(pressNew(140)); assertEquals(Parry.PERFECT, judge(141));
    }
    @Test void aParryClearsTheMissesAtOnce() {
        pressNew(100); pressNew(110); g.markParried();
        assertTrue(pressNew(112)); assertEquals(Parry.PERFECT, judge(113)); g.markParried();
        assertTrue(pressNew(114)); assertEquals(Parry.PERFECT, judge(114));
    }
    @Test void aGroupIsParriedInTheSameWindow() {
        pressNew(100); assertEquals(Parry.PERFECT, judge(101)); g.markParried();
        assertEquals(Parry.NORMAL, judge(104));
    }
    @Test void theServerForgivesALittleOfTheTwentyTicks() {
        g.pressPerfect(100, T, true); g.pressPerfect(118, T, true);
        assertEquals(Parry.PERFECT, judge(119));
    }
    @Test void aPressWithTheGuardBrokenWaitsSixTicks() {
        g.breakFor(100, 30);
        assertFalse(pressNew(124)); assertFalse(g.opensKept(129, T, false));
        assertTrue(g.opensKept(130, T, false)); assertEquals(Parry.PERFECT, judge(130));
        assertFalse(g.opensKept(131, T, false), "only once");
    }
    @Test void pressedTooSoonItIsForgotten() {
        g.breakFor(100, 30); pressNew(123);
        assertFalse(g.opensKept(130, T, false)); assertEquals(Parry.NONE, judge(130));
    }
    @Test void aKeptTapOpensTheWindowWithoutTheStance() {
        g.breakFor(100, 30); pressNew(126); g.hold(false);
        assertTrue(g.opensKept(130, T, false)); g.update(130, OK, false, T);
        assertFalse(g.stance()); assertEquals(Parry.PERFECT, judge(130));
    }

    // The matrix: with the guard broken a roll is lost, and after a parry of the rival's it waits.

    @Test void aRollIsLostWithTheGuardBrokenOnly() {
        assertFalse(g.loses(CutMatrix.Action.ROLL, 99));
        g.shatterFor(100, 30);
        assertTrue(g.broken(129)); assertTrue(g.loses(CutMatrix.Action.ROLL, 129));
        assertFalse(g.loses(CutMatrix.Action.DASH, 129)); assertFalse(g.loses(CutMatrix.Action.ROLL, 130));
        g.breakFor(140, 30);
        assertTrue(g.broken(150)); assertFalse(g.loses(CutMatrix.Action.ROLL, 150));
    }

    @Test void itRemembersHowItParried() {
        GuardState g = new GuardState();
        assertEquals(Parry.NONE, g.lastParry());
        g.markParried(Parry.PERFECT);
        assertEquals(Parry.PERFECT, g.lastParry());
        g.markParried();
        assertEquals(Parry.NONE, g.lastParry());
    }

    /** The connection stumbled: the press counts from when it was made, and the tries from when it is heard. */
    @Test void aPressHeardLateCountsFromWhenItWasMade() {
        GuardState guard = new GuardState();
        guard.pressPerfect(100, 98, T, true);
        assertEquals(Parry.PERFECT, guard.judge(100, 0, T));
        assertEquals(Parry.NORMAL, guard.judge(101, 0, T));
        assertEquals(Parry.NORMAL, guard.judge(103, 0, T));
        assertEquals(Parry.NONE, guard.judge(104, 0, T));
    }
    @Test void oneHeardEarlyDoesNotParryBefore() {
        GuardState guard = new GuardState();
        guard.pressPerfect(100, 101, T, true);
        assertEquals(Parry.NONE, guard.judge(100, 0, T));
        assertEquals(Parry.PERFECT, guard.judge(101, 0, T));
        assertEquals(Parry.PERFECT, guard.judge(103, 0, T));
        assertEquals(Parry.NONE, guard.judge(107, 0, T));
    }
}
