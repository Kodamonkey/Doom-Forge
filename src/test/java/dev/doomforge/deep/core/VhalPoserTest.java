package dev.doomforge.deep.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.deep.core.VhalPose.Joint;
import dev.doomforge.deep.core.VhalPoser.Act;
import dev.doomforge.foe.core.Attack;
import dev.doomforge.foe.core.Blow;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class VhalPoserTest {
    private static List<Attack> everything() {
        VhalBlows blows = new VhalBlows(1);
        List<Attack> all = new ArrayList<>(blows.chains());
        all.addAll(List.of(blows.anvil(), blows.sweep(), blows.slag(), blows.charge(), blows.shove(), blows.thrust(), blows.step(6),
                blows.judgement()));
        return all;
    }

    @Test
    void everyBlowHasItsOwnPoses() {
        for (Attack attack : everything()) {
            for (Blow blow : attack.blows()) {
                assertTrue(VhalPoser.knows(blow.id()), blow.id());
            }
        }
    }

    @Test
    void aBlowIsToldFromAfar() {
        // Between warning and striking, the arm that strikes goes a long way.
        for (Attack attack : everything()) {
            for (Blow blow : attack.blows()) {
                if (blow.lunge().charges() && !blow.id().equals(VhalBlows.THRUST)) {
                    continue; // He leans to run, and then he runs.
                }
                VhalPose raised = VhalPoser.blow(new VhalPose(), blow.id(), 1, 0);
                VhalPose struck = VhalPoser.blow(new VhalPose(), blow.id(), 0, 1);
                double most = 0;
                for (Joint joint : List.of(Joint.ARM_RIGHT, Joint.ARM_LEFT, Joint.CHEST, Joint.BELLY)) {
                    for (int axis = 0; axis < 3; axis++) {
                        most = Math.max(most, Math.abs(raised.get(joint, axis) - struck.get(joint, axis)));
                    }
                }
                assertTrue(most > 17, blow.id() + " moves " + most);
            }
        }
    }

    @Test
    void aStraightBodyStandsAtItsHeight() {
        assertEquals(0, new VhalPose().solve(), 1e-4);
    }

    @Test
    void bentLegsLowerTheHips() {
        assertTrue(new VhalPose().legs(40, 70, 30, 60).solve() > 2);
    }

    @Test
    void theHipsNeverFlyNorSink() {
        VhalPose pose = new VhalPose();
        for (Act act : Act.values()) {
            for (float t = 0; t < 160; t += 0.5f) {
                VhalPoser.act(VhalPoser.stand(pose, act == Act.FALLING, t, 0, 0), act, t, 1);
                assertTrue(pose.solve() > -1 && pose.solve() < 16, act + " at " + t + ": " + pose.solve());
            }
        }
    }

    /** From one tick to the next no joint turns more than a very fast swing would. */
    @Test
    void whatHeDoesBetweenBlowsHasNoJumps() {
        for (Act act : List.of(Act.WAKING, Act.LIGHTING, Act.DRAWING, Act.FALLING, Act.HAMMERING)) {
            VhalPose last = null;
            for (float t = 0; t < 120; t += 0.25f) {
                VhalPose now = VhalPoser.act(VhalPoser.stand(new VhalPose(), act == Act.FALLING, 0, 0, 0), act, t, 1);
                for (Joint joint : last == null ? new Joint[0] : Joint.values()) {
                    for (int axis = 0; axis < 3; axis++) {
                        float turned = Math.abs(now.get(joint, axis) - last.get(joint, axis));
                        assertTrue(turned < 30, act + " " + joint + " at " + t + " turns " + turned);
                    }
                }
                last = now;
            }
        }
    }

    @Test
    void walkingMovesOneLegAfterTheOther() {
        VhalPose a = VhalPoser.stand(new VhalPose(), false, 0, (float) Math.PI / 2, 1);
        VhalPose b = VhalPoser.stand(new VhalPose(), false, 0, (float) -Math.PI / 2, 1);
        assertTrue(a.get(Joint.LEG_RIGHT, 0) < a.get(Joint.LEG_LEFT, 0) - 30);
        assertTrue(b.get(Joint.LEG_RIGHT, 0) > b.get(Joint.LEG_LEFT, 0) + 30);
    }
}
