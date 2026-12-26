package dev.doomforge.anim.client;

import static org.junit.jupiter.api.Assertions.*;

import dev.doomforge.anim.core.Clip;
import dev.doomforge.anim.core.ClipPlayback;
import dev.doomforge.anim.core.ClipSampler;
import dev.doomforge.anim.core.FpPart;
import dev.doomforge.anim.core.Layer;
import dev.doomforge.anim.core.Part;
import dev.doomforge.anim.core.PartPose;
import dev.doomforge.twinblades.TwinBladesClips;
import dev.doomforge.twinblades.core.BladeReach;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** The shipped clips of the twin blades branch: both hands, in time, with the feet and the blades out of the floor. */
class TwinBladesClipsTest {
    private static final double GROUND = 24;

    @ParameterizedTest @CsvSource({"wind_blade,12,5", "steel_cross,14,5", "back_edge,14,4", "blade_storm,40,4"})
    void theFormsOwnTheBodyAndKeepTheTimesOfTheTable(String name, int length, int contact) throws Exception {
        Clip clip = SwordClipsTest.clip("doomforge:" + name);
        assertEquals(Layer.FULL, clip.layer());
        assertEquals(length, clip.lengthTicks());
        assertEquals(contact, clip.contactTick());
    }

    @ParameterizedTest @ValueSource(strings = {TwinBladesClips.WIND_BLADE, TwinBladesClips.STEEL_CROSS, TwinBladesClips.BACK_EDGE, TwinBladesClips.BLADE_STORM,
            "doomforge:twin_slash_1", "doomforge:twin_slash_2", "doomforge:twin_slash_3"})
    void bothHandsMoveInBothViewsAndNoJointJumps(String id) throws Exception {
        Clip clip = SwordClipsTest.clip(id);
        assertTrue(clip.twoHanded());
        assertTrue(clip.parts().keySet().containsAll(List.of(Part.RIGHT_ARM, Part.LEFT_ARM, Part.RIGHT_ITEM, Part.LEFT_ITEM)));
        assertTrue(clip.firstPerson().keySet().containsAll(List.of(FpPart.RIGHT_ARM, FpPart.ITEM, FpPart.LEFT_ARM, FpPart.LEFT_ITEM)));
        ClipPlayback playing = new ClipPlayback(clip, 0, clip.contactTick(), clip.lengthTicks(), null);
        for (boolean left : new boolean[] {false, true}) {
            double[] before = null;
            for (float t = 0; t <= clip.lengthTicks(); t += 0.25f) {
                double[] tip = BladeReach.at(playing, left, t, 1, 0.73);
                assertTrue(tip[1] < GROUND + 0.6, id + " in the floor at " + t + ": " + tip[1]);
                if (before != null) {
                    double moved = Math.sqrt(Math.pow(tip[0] - before[0], 2) + Math.pow(tip[1] - before[1], 2) + Math.pow(tip[2] - before[2], 2));
                    assertTrue(moved < 20, id + " jumps at " + t + ": " + moved);
                }
                before = tip;
            }
        }
    }

    /** The foot that takes the weight of a cut stays where it is while the cut goes on. */
    @ParameterizedTest @CsvSource({"wind_blade,-1,5,9", "wind_blade,1,5,8.5", "steel_cross,-1,5,9.5", "steel_cross,1,5.25,9", "back_edge,-1,4,8.75",
            "back_edge,1,4,8.25", "blade_storm,-1,4,12.25", "blade_storm,1,12.5,23", "blade_storm,-1,23,30", "blade_storm,-1,32,36.25", "blade_storm,1,25.5,31.75"})
    void theFeetNeitherSinkNorSlide(String name, int side, float from, float to) throws Exception {
        Clip clip = SwordClipsTest.clip("doomforge:" + name);
        double[] planted = ArenaClipsTest.foot(clip, from, side);
        for (float t = from; t <= to; t += 0.25f) {
            double[] foot = ArenaClipsTest.foot(clip, t, side);
            assertTrue(foot[1] < GROUND + 1 && foot[1] > GROUND - 1.2, name + " off the ground at " + t + ": " + foot[1]);
            assertTrue(Math.hypot(foot[0] - planted[0], foot[2] - planted[2]) <= 0.6, name + " slides at " + t);
        }
    }

    /** Each hit of the chain leaves the body as the next one takes it. */
    @Test void theChainIsOneMovement() throws Exception {
        for (int hit = 0; hit < 2; hit++) {
            Clip one = SwordClipsTest.clip(TwinBladesClips.twin(hit));
            Clip next = SwordClipsTest.clip(TwinBladesClips.twin(hit + 1));
            for (boolean left : new boolean[] {false, true}) {
                double[] end = BladeReach.at(new ClipPlayback(one, 0, one.contactTick(), one.lengthTicks(), null), left, one.lengthTicks(), 1, 0.73);
                double[] first = BladeReach.pose(next, left, 0, 0.73);
                assertTrue(Math.abs(end[0] - first[0]) < 3 && Math.abs(end[1] - first[1]) < 3 && Math.abs(end[2] - first[2]) < 3,
                        "hit " + hit + " left " + left);
            }
        }
    }

    @Test void theNamesAreThoseOfTheFiles() throws Exception {
        for (int hit = 0; hit < 3; hit++) {
            assertEquals(hit == 2 ? 3 : 2, SwordClipsTest.clip(TwinBladesClips.twin(hit)).contactTick());
        }
    }

    /** A gesture ends near the arms that hang, or they would spin while it fades out. */
    @ParameterizedTest @ValueSource(strings = {TwinBladesClips.WIND_BLADE, TwinBladesClips.STEEL_CROSS, TwinBladesClips.BACK_EDGE, TwinBladesClips.BLADE_STORM})
    void theArmsEndWithinReachOfRest(String id) throws Exception {
        Clip clip = SwordClipsTest.clip(id);
        for (Part part : List.of(Part.RIGHT_ARM, Part.LEFT_ARM, Part.RIGHT_FOREARM, Part.LEFT_FOREARM)) {
            PartPose end = ClipSampler.sample(clip.parts().get(part), clip.lengthTicks());
            assertTrue(Math.abs(end.rotX()) < 130 && Math.abs(end.rotY()) < 100 && Math.abs(end.rotZ()) < 100, id + " " + part + " " + end);
        }
    }
}
