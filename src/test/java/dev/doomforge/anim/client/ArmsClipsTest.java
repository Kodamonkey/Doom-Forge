package dev.doomforge.anim.client;

import static org.junit.jupiter.api.Assertions.*;

import dev.doomforge.anim.core.Clip;
import dev.doomforge.anim.core.ClipSampler;
import dev.doomforge.anim.core.FpPart;
import dev.doomforge.anim.core.Part;
import dev.doomforge.anim.core.PartPose;
import dev.doomforge.combat.CombatClips;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The shipped clips of the plunge and the Arcane Edge. */
class ArmsClipsTest {
    private static final List<Part> ARMS = List.of(Part.RIGHT_ARM, Part.RIGHT_FOREARM, Part.LEFT_ARM, Part.LEFT_FOREARM);

    /** The two are blended for a tick, angle by angle: the same pose written otherwise would throw the arms about. */
    @Test void theLandingStartsWhereTheFallLeavesTheBody() throws Exception {
        Clip fall = SwordClipsTest.clip(CombatClips.PLUNGE);
        Clip landing = SwordClipsTest.clip(CombatClips.PLUNGE_LANDING);
        for (Part part : List.of(Part.ROOT, Part.BODY, Part.RIGHT_ARM, Part.RIGHT_FOREARM, Part.LEFT_ARM, Part.LEFT_FOREARM)) {
            PartPose from = ClipSampler.sample(fall.parts().get(part), fall.loopFrom());
            assertTrue(turn(from, ClipSampler.sample(landing.parts().get(part), 0)) < 3, part.name());
        }
    }

    @Test void theArmsNeverTurnHalfwayRoundBetweenTwoKeys() throws Exception {
        for (String id : List.of(CombatClips.PLUNGE, CombatClips.PLUNGE_LANDING)) {
            Clip clip = SwordClipsTest.clip(id);
            for (Part part : ARMS) {
                for (float t = 0; t < clip.lengthTicks(); t += 0.5F) {
                    // At 12 the landing writes the same pose with other angles.
                    float turn = turn(ClipSampler.sample(clip.parts().get(part), t == 12 ? 12.01F : t),
                            ClipSampler.sample(clip.parts().get(part), t + 0.5F));
                    assertTrue(turn < 40, id + " " + part + " at " + t + ": " + turn);
                }
            }
        }
    }

    /** It fades out towards arms that hang: from far angles they would spin on the way. */
    @Test void theLandingEndsWithArmsThatHang() throws Exception {
        Clip clip = SwordClipsTest.clip(CombatClips.PLUNGE_LANDING);
        for (Part part : ARMS) {
            assertTrue(turn(PartPose.ZERO, ClipSampler.sample(clip.parts().get(part), clip.lengthTicks())) < 90, part.name());
        }
    }

    @Test void theWeaponIsHeldOutToTheHandThatLightsItAndGoesBack() throws Exception {
        Clip clip = SwordClipsTest.clip("doomforge:arcane_edge_cast");
        assertTrue(clip.gesture());
        assertNotEquals(PartPose.ZERO, ClipSampler.sample(clip.firstPerson().get(FpPart.ITEM), 6));
        assertEquals(PartPose.ZERO, ClipSampler.sample(clip.firstPerson().get(FpPart.ITEM), clip.lengthTicks()));
    }

    private static float turn(PartPose a, PartPose b) {
        return Math.max(Math.abs(a.rotX() - b.rotX()), Math.max(Math.abs(a.rotY() - b.rotY()), Math.abs(a.rotZ() - b.rotZ())));
    }
}
