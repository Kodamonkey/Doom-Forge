package dev.doomforge.rival.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.foe.core.Attack;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.rival.core.GormPose.Joint;
import dev.doomforge.rival.core.GormPoser.Act;
import java.util.List;
import org.junit.jupiter.api.Test;

class GormPoserTest {
    private static List<Attack> everything() {
        GormBlows blows = new GormBlows(1);
        return List.of(blows.stomp(true), blows.sweep(true), blows.rain(), blows.charge());
    }

    private static GormPose stand() {
        return GormPoser.stand(new GormPose(), 0, 0, 0);
    }

    private static float apart(GormPose a, GormPose b, Joint... joints) {
        float most = 0;
        for (Joint joint : joints) {
            for (int axis = 0; axis < 3; axis++) {
                most = Math.max(most, Math.abs(a.get(joint, axis) - b.get(joint, axis)));
            }
        }
        return most;
    }

    @Test
    void everyBlowHasItsOwnPoses() {
        for (Attack attack : everything()) {
            for (Blow blow : attack.blows()) {
                assertTrue(GormPoser.knows(blow.id()), blow.id());
            }
        }
    }

    /** Nobody has to guess what is coming: no warning looks like another, nor like doing nothing. */
    @Test
    void everyWarningIsItsOwn() {
        List<String> all = everything().stream().flatMap(a -> a.blows().stream()).map(Blow::id).toList();
        for (String one : all) {
            GormPose raised = GormPoser.blow(stand(), one, 1, 0);
            assertTrue(apart(raised, stand(), Joint.values()) > 40, one);
            for (String other : all) {
                if (!one.equals(other)) {
                    assertTrue(apart(raised, GormPoser.blow(stand(), other, 1, 0), Joint.values()) > 40, one + " and " + other);
                }
            }
        }
    }

    @Test
    void aStraightBodyStandsAtItsHeight() {
        assertEquals(0, new GormPose().solve(), 1e-4);
    }

    @Test
    void whoeverSitsIsOnTheFloor() {
        assertTrue(GormPoser.act(stand(), Act.SEATED, 0, 1).solve() > 5);
    }

    @Test
    void theCoreIsOnlySeenWholeWhenHeIsOpen() {
        assertEquals(1, GormPoser.act(stand(), Act.OPEN, 0, 1).gates(), 1e-4);
        assertEquals(0, stand().gates(), 1e-4);
        assertEquals(0, GormPoser.act(stand(), Act.SEATED, 0, 1).gates(), 1e-4);
    }

    @Test
    void theHipsNeverFlyNorSink() {
        for (Act act : Act.values()) {
            for (float t = 0; t < 100; t += 0.5f) {
                float solve = GormPoser.act(stand(), act, t, 1).solve();
                assertTrue(solve > -1 && solve <= 12, act + " at " + t + ": " + solve);
            }
        }
    }

    /** From a quarter of a tick to the next no joint turns more than a very fast swing would. */
    @Test
    void risingAndDyingHaveNoJumps() {
        for (Act act : List.of(Act.RISING, Act.DYING)) {
            GormPose last = null;
            for (float t = 0; t < 80; t += 0.25f) {
                GormPose now = GormPoser.act(stand(), act, t, 1);
                if (last != null) {
                    assertTrue(apart(now, last, Joint.values()) < 25, act + " at " + t);
                }
                last = now;
            }
        }
    }

    /** He gets up from where he sat and ends as he stands: whoever comes in sees one movement. */
    @Test
    void risingGoesFromTheSeatToTheFight() {
        assertTrue(apart(GormPoser.act(stand(), Act.RISING, 0, 1), GormPoser.act(stand(), Act.SEATED, 0, 1), Joint.values()) < 1);
        assertTrue(apart(GormPoser.act(stand(), Act.RISING, 52, 1), stand(), Joint.values()) < 1);
    }

    @Test
    void heRunsOnOneLegAfterTheOther() {
        GormPose a = GormPoser.run(stand(), 2.5f, 1);
        GormPose b = GormPoser.run(stand(), 7.5f, 1);
        assertTrue(a.get(Joint.LEG_RIGHT, 0) < a.get(Joint.LEG_LEFT, 0) - 60);
        assertTrue(b.get(Joint.LEG_RIGHT, 0) > b.get(Joint.LEG_LEFT, 0) + 60);
    }
}
