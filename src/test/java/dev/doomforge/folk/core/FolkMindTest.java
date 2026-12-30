package dev.doomforge.folk.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.folk.core.FolkMind.Orders;
import dev.doomforge.folk.core.FolkMind.Senses;
import dev.doomforge.folk.core.FolkMind.State;
import dev.doomforge.folk.core.FolkMind.Walk;
import java.util.EnumSet;
import java.util.Set;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class FolkMindTest {
    private static final long NOON = 6000;
    private static final long NIGHT = 18000;
    private static final long DAWN = 23000;
    private static final long DAY = 24000;

    private final Senses senses = new Senses();
    private long time = NOON;

    private Orders tick(FolkMind mind) {
        senses.time = time++;
        return mind.tick(senses);
    }

    /** The last of so many ticks. */
    private Orders ticks(FolkMind mind, int ticks, Consumer<Orders> each) {
        Orders last = null;
        for (int i = 0; i < ticks; i++) {
            last = tick(mind);
            each.accept(last);
        }
        return last;
    }

    private Orders ticks(FolkMind mind, int ticks) { return ticks(mind, ticks, o -> { }); }

    @ParameterizedTest @EnumSource(Who.class)
    void byDayTheyWorkWithTwoToFourGestures(Who who) {
        Set<Gesture> seen = EnumSet.noneOf(Gesture.class);
        ticks(new FolkMind(who), 3000, o -> {
            assertEquals(State.WORKS, o.state());
            seen.add(o.gesture());
        });
        seen.remove(Gesture.STAND);
        assertTrue(seen.size() >= 2 && seen.size() <= 4, seen.toString());
    }

    @Test void yescaStrikesEveryFortyTicks() { assertEquals(40, Gesture.HAMMER.ticks()); }

    @Test void whenItSmokesSheStepsAsideAndComesBack() {
        FolkMind mind = new FolkMind(Who.YESCA);
        boolean[] stepped = new boolean[2];
        ticks(mind, 3000, o -> {
            if (o.walk() == Walk.BACK) {
                assertEquals(Gesture.SMOKE, o.gesture());
                stepped[0] = true;
                senses.fromHome = 1;
            } else if (o.walk() == Walk.HOME) {
                assertTrue(stepped[0]);
                stepped[1] = true;
                senses.fromHome = 0;
            }
        });
        assertTrue(stepped[1]);
    }

    @ParameterizedTest @EnumSource(Who.class)
    void atNightTheySitQuietly(Who who) {
        time = NIGHT;
        ticks(new FolkMind(who), 400, o -> assertEquals(Gesture.SIT, o.gesture()));
    }

    // ---- Never in the way

    @Test void afterTenTicksAgainstThemTheyStepAside() {
        FolkMind mind = new FolkMind(Who.YESCA);
        senses.player = 1.2;
        ticks(mind, 9, o -> assertEquals(Walk.NONE, o.walk()));
        assertEquals(Walk.ASIDE, tick(mind).walk());
    }

    @Test void whoeverPassesByDoesNotMoveThem() {
        FolkMind mind = new FolkMind(Who.YESCA);
        for (int i = 0; i < 20; i++) {
            senses.player = i % 9 == 8 ? 1.3 : 0.5;
            assertEquals(Walk.NONE, tick(mind).walk());
        }
    }

    @Test void theyDoNotStepAsideFromWhoeverTheyTalkTo() {
        FolkMind mind = new FolkMind(Who.ZARZA);
        senses.player = 1;
        mind.talks();
        ticks(mind, FolkMind.TALKS, o -> assertEquals(Walk.NONE, o.walk()));
        ticks(mind, 9);
        assertEquals(Walk.ASIDE, tick(mind).walk());
    }

    @Test void withNowhereToGoTheyDoNotTryEveryTick() {
        FolkMind mind = new FolkMind(Who.YESCA);
        senses.player = 0;
        int[] tries = new int[1];
        ticks(mind, 200, o -> tries[0] += o.walk() == Walk.ASIDE ? 1 : 0);
        assertTrue(tries[0] >= 2 && tries[0] <= 5, "" + tries[0]);
    }

    @Test void theyComeBackOnceTheirPlaceIsFree() {
        FolkMind mind = new FolkMind(Who.YESCA);
        senses.fromHome = 2;
        senses.playerFromHome = 1;
        ticks(mind, 100, o -> assertEquals(Walk.NONE, o.walk()));
        senses.playerFromHome = 3;
        assertEquals(Walk.HOME, tick(mind).walk());
    }

    /** Two blocks from her place, on the other side of the anvil, nobody is in her way. */
    @Test void sheGoesOnWorkingForWhoeverWatchesFromAcrossTheAnvil() {
        FolkMind mind = new FolkMind(Who.YESCA);
        senses.player = 2;
        senses.playerFromHome = 2;
        int[] strikes = new int[1];
        ticks(mind, 6000, o -> {
            senses.fromHome = o.walk() == Walk.BACK ? 1 : o.walk() == Walk.HOME ? 0 : senses.fromHome;
            strikes[0] += o.gesture() == Gesture.HAMMER ? 1 : 0;
        });
        assertTrue(strikes[0] > 3000, "" + strikes[0]);
    }

    @Test void whileTheyWalkNothingElseIsAskedOfThem() {
        FolkMind mind = new FolkMind(Who.ZARZA);
        senses.walking = true;
        senses.player = 0;
        senses.guard = true;
        senses.foe = true;
        ticks(mind, 40, o -> assertEquals(Walk.NONE, o.walk()));
    }

    @Test void theyDoNotStayInADoor() {
        FolkMind mind = new FolkMind(Who.ZARZA);
        senses.narrow = true;
        ticks(mind, 9, o -> assertEquals(Walk.NONE, o.walk()));
        assertEquals(Walk.ASIDE, tick(mind).walk());
    }

    // ---- The guard

    @Test void zarzaStepsBackFromAGuardOnceEveryTwoHundredTicks() {
        FolkMind mind = new FolkMind(Who.ZARZA);
        senses.player = 4;
        senses.playerFromHome = 4;
        senses.guard = true;
        Orders first = tick(mind);
        assertEquals(Walk.BACK, first.walk());
        assertEquals(2, first.far());
        assertEquals(Gesture.WARY, first.gesture());
        ticks(mind, 199, o -> assertFalse(o.walk() == Walk.BACK));
        assertEquals(Walk.BACK, tick(mind).walk());
    }

    @Test void yescaDoesNotMind() {
        FolkMind mind = new FolkMind(Who.YESCA);
        senses.guard = true;
        ticks(mind, 200, o -> assertFalse(o.gesture() == Gesture.WARY));
    }

    // ---- What they see

    @Test void theyPointAtAnEnemyAndShoutOnce() {
        FolkMind mind = new FolkMind(Who.YESCA);
        senses.foe = true;
        int[] shouts = new int[1];
        ticks(mind, 300, o -> {
            assertEquals(State.ALERT, o.state());
            assertEquals(Gesture.POINT, o.gesture());
            shouts[0] += o.shouts() ? 1 : 0;
        });
        assertEquals(1, shouts[0]);
        senses.foe = false;
        assertEquals(State.WORKS, tick(mind).state());
    }

    @Test void theyGreetWhoeverComesWithoutLeavingTheirWork() {
        FolkMind mind = new FolkMind(Who.YESCA);
        senses.player = 20;
        Orders working = ticks(mind, 5);
        senses.player = 6;
        Orders greets = tick(mind);
        assertTrue(greets.greets());
        assertEquals(working.gesture(), greets.gesture());
        assertEquals(working.begun(), greets.begun());
        ticks(mind, 100, o -> assertFalse(o.greets()));
        senses.player = 9;
        tick(mind);
        senses.player = 5;
        assertFalse(tick(mind).greets(), "they never left");
    }

    @Test void theySaySomethingToWhoeverPassesAtFiveBlocks() {
        FolkMind mind = new FolkMind(Who.ZARZA);
        senses.player = 5.1;
        assertFalse(tick(mind).remarks());
        senses.player = 5;
        assertTrue(tick(mind).remarks());
        senses.foe = true;
        assertFalse(tick(mind).remarks());
    }

    // ---- The scenes

    @Test void onTheStageThereIsNothingElse() {
        FolkMind mind = new FolkMind(Who.ZARZA);
        mind.stage(Gesture.TURN_BACK, 50);
        senses.player = 0.5;
        senses.guard = true;
        senses.foe = true;
        senses.fromHome = 30;
        ticks(mind, 50, o -> {
            assertEquals(State.STAGED, o.state());
            assertEquals(Gesture.TURN_BACK, o.gesture());
            assertEquals(Walk.NONE, o.walk());
        });
        assertFalse(tick(mind).state() == State.STAGED);
    }

    @Test void aStageCanBeStruckBeforeItsTime() {
        FolkMind mind = new FolkMind(Who.ZARZA);
        mind.stage(Gesture.SIT, 5000);
        tick(mind);
        mind.unstage();
        assertEquals(State.WORKS, tick(mind).state());
    }

    @Test void theSameGestureAgainBeginsAgain() {
        FolkMind mind = new FolkMind(Who.ZARZA);
        mind.stage(Gesture.EAT, 50);
        int first = tick(mind).begun();
        assertEquals(first, tick(mind).begun());
        mind.stage(Gesture.EAT, 50);
        assertFalse(first == tick(mind).begun());
    }

    // ---- Dawn

    @Test void atDawnZarzaAlmostLeaves() {
        FolkMind mind = new FolkMind(Who.ZARZA);
        time = DAWN - 100;
        StringBuilder did = new StringBuilder();
        Gesture[] last = new Gesture[1];
        ticks(mind, 500, o -> {
            if (o.walk() != Walk.NONE) {
                did.append(o.walk()).append(' ');
                senses.fromHome = o.walk() == Walk.HOME ? 0 : 3;
            } else if (o.gesture() != last[0] && o.gesture() != Gesture.STAND) {
                did.append(o.gesture()).append(' ');
            }
            last[0] = o.gesture();
        });
        assertTrue(did.toString().startsWith("SIT STRAPS AHEAD LOOK_FAR HOME "), did.toString());
        assertEquals(did.indexOf("AHEAD"), did.lastIndexOf("AHEAD"), did.toString());
    }

    @Test void onceADay() {
        FolkMind mind = new FolkMind(Who.ZARZA);
        time = DAWN - 10;
        int[] times = new int[1];
        ticks(mind, (int) (3 * DAY), o -> {
            times[0] += o.walk() == Walk.AHEAD ? 1 : 0;
            senses.fromHome = o.walk() == Walk.HOME ? 0 : o.walk() == Walk.AHEAD ? 3 : senses.fromHome;
        });
        assertEquals(3, times[0]);
    }

    @Test void whoeverComesAtNoonDoesNotSeeIt() {
        FolkMind mind = new FolkMind(Who.ZARZA);
        ticks(mind, 5000, o -> assertFalse(o.walk() == Walk.AHEAD));
    }
}
