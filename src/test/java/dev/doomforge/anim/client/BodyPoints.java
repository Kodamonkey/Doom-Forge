package dev.doomforge.anim.client;

import dev.doomforge.anim.core.Clip;
import dev.doomforge.anim.core.ClipSampler;
import dev.doomforge.anim.core.Joint;
import dev.doomforge.anim.core.Part;
import dev.doomforge.anim.core.PartPose;
import dev.doomforge.anim.core.Rot;
import dev.doomforge.anim.core.Track;

/** Places of a body that plays a clip by itself with the new core, in the pixels of the model. */
final class BodyPoints {
    private BodyPoints() {
    }

    static double[] fist(Clip clip, boolean left, float tick) {
        int side = left ? 1 : -1;
        Rot upper = turn(pose(clip, left ? Part.LEFT_ARM : Part.RIGHT_ARM, tick));
        double[] v = turn(pose(clip, left ? Part.LEFT_FOREARM : Part.RIGHT_FOREARM, tick)).apply(0, 4.5, 0);
        v = upper.apply(v[0], v[1] + 4, v[2]);
        double[] gives = Joint.shoulder(upper);
        v = new double[] {v[0] + 5 * side, v[1] + 2 + gives[1], v[2] + gives[2]};
        for (Part part : new Part[] {Part.BODY, Part.ROOT}) {
            PartPose pose = pose(clip, part, tick);
            v = turn(pose).apply(v[0], v[1] - 12, v[2]);
            v = new double[] {v[0] + pose.offX(), v[1] + 12 + pose.offY(), v[2] + pose.offZ()};
        }
        return v;
    }

    private static PartPose pose(Clip clip, Part part, float tick) {
        Track track = clip.parts().get(part);
        return track == null ? PartPose.ZERO : ClipSampler.sample(track, tick);
    }

    private static Rot turn(PartPose p) { return Rot.ofDegrees(p.rotX(), p.rotY(), p.rotZ()); }
}
