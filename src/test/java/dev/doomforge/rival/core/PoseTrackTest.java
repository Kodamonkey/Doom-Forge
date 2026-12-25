package dev.doomforge.rival.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PoseTrackTest {
    private final PoseTrack track = new PoseTrack();

    /** A body with only its right arm raised this much. */
    private static BodyPose arm(float x) {
        var hangs = new BodyPose.Arm(0, 0, 0, 0);
        return new BodyPose(new BodyPose.Trunk(0, 0, 0, 0), new BodyPose.Arm(x, 0, 0, 0), hangs,
                new BodyPose.Blade(0, 0, 0), new BodyPose.Feet(0, 0, 0, 0));
    }

    private static float raised(BodyPose pose) {
        return pose.right().x();
    }

    @Test
    void theFirstTimeItIsSeenItIsAlreadyThere() {
        assertEquals(-90, raised(track.towards(arm(-90), 5, 0.5f)));
    }

    @Test
    void goesToItsNextStanceLittleByLittle() {
        track.towards(arm(0), 5, 0);
        float last = 0;
        for (int tick = 6; tick < 26; tick++) {
            float now = raised(track.towards(arm(-90), tick, 1));
            assertTrue(now < last && now >= -90 && last - now < 45, now + " after " + last);
            last = now;
        }
        assertEquals(-90, last, 0.5);
    }

    @Test
    void nothingToGoOnFromAfterAWhileOutOfSight() {
        track.towards(arm(0), 5, 0);
        assertEquals(-90, raised(track.towards(arm(-90), 60, 0)));
    }

    @Test
    void aBlowTakesOverFromWhereverTheBodyWas() {
        track.settle(arm(-40), null, 10);
        assertEquals(-40, raised(track.settle(arm(-160), "slash", 11)), 0.001, "Not a jump.");
        float half = raised(track.settle(arm(-160), "slash", 12.5f));
        assertEquals(-100, half, 0.001);
        assertEquals(-160, raised(track.settle(arm(-160), "slash", 14)));
        assertEquals(-160, raised(track.settle(arm(0), null, 15)), 0.001, "Nor when it is over.");
    }
}
