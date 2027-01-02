package dev.doomforge.twinblades.core;

import dev.doomforge.anim.core.Clip;
import dev.doomforge.anim.core.ClipPlayback;
import dev.doomforge.anim.core.ClipSampler;
import dev.doomforge.anim.core.HalfMix;
import dev.doomforge.anim.core.Joint;
import dev.doomforge.anim.core.Part;
import dev.doomforge.anim.core.PartPose;
import dev.doomforge.anim.core.Rot;
import dev.doomforge.anim.core.Seen;
import dev.doomforge.anim.core.Track;
import java.util.function.Function;

/**
 * Where a blade is at any moment of a clip, seen from outside, worked out as the player's model does: the hips carry the
 * torso, and this the arm, the forearm and the wrist. In the model's pixels: x to the player's left, y down, z backwards.
 */
public final class BladeReach {
    private static final double WAIST = 12;
    private static final double SHOULDER_X = 5;
    private static final double SHOULDER_Y = 2;
    private static final double ELBOW = 4;
    /** From the elbow to the fist. The model bends the wrist there too. */
    public static final double FIST = 4.5;
    /** How Minecraft holds a weapon (item/handheld and ItemInHandLayer). */
    private static final Rot HELD = Rot.ofDegrees(0, -90, 0).times(Rot.ofDegrees(0, 0, 55));
    private static final Rot IN_HAND = Rot.ofDegrees(-90, 0, 0).times(Rot.ofDegrees(0, 180, 0));
    private static final double SCALE = 0.85;

    private BladeReach() {
    }

    /**
     * As an old player is drawn: its shoulders are where the torso has them.
     *
     * @param hips  how much of the clip's hips the body follows, 0 to 1
     * @param along from the end of the grip, 0, to the corner of the picture that the point is in, 1
     */
    public static double[] at(ClipPlayback clip, boolean left, double now, float hips, double along) {
        return at(part -> clip.sample(part, now).map(ClipPlayback.Sample::pose).orElse(PartPose.ZERO), left, hips, along);
    }

    /** The same for a point of any weapon: where its own model puts it in the hand, in pixels, with y up as Minecraft has it there. */
    public static double[] at(ClipPlayback clip, boolean left, double now, float hips, double[] held) {
        return at(part -> clip.sample(part, now).map(ClipPlayback.Sample::pose).orElse(PartPose.ZERO), left, hips, held);
    }

    public static double[] at(HalfMix mix, boolean left, double now, float walk, double along) {
        return at(mix, left, now, walk, held(along));
    }

    /**
     * The same of a body that plays two clips at once, as it is seen.
     *
     * @param left the blade in the left hand of that body, whoever is left-handed
     * @param walk as in {@link HalfMix#of}
     */
    public static double[] at(HalfMix mix, boolean left, double now, float walk, double[] held) {
        return at(part -> {
            Seen seen = mix.of(part, now, walk);
            float[] angles = seen.angles(0, 0, 0);
            PartPose off = seen.add();
            double[] gives = part == (left ? Part.LEFT_ARM : Part.RIGHT_ARM) ? Joint.shoulder(Rot.ofRadians(angles[0], angles[1], angles[2])) : new double[3];
            return new PartPose((float) Math.toDegrees(angles[0]), (float) Math.toDegrees(angles[1]), (float) Math.toDegrees(angles[2]),
                    off.offX(), off.offY() + (float) gives[1] * seen.share(), off.offZ() + (float) gives[2] * seen.share());
        }, left, 1, held);
    }

    /** At this tick of the drawing, with nothing before it. */
    public static double[] pose(Clip clip, boolean left, float tick, double along) {
        return at(part -> {
            Track track = clip.parts().get(part);
            return track == null ? PartPose.ZERO : ClipSampler.sample(track, tick);
        }, left, 1, along);
    }

    private static double[] at(Function<Part, PartPose> pose, boolean left, float hips, double along) {
        return at(pose, left, hips, held(along));
    }

    private static double[] at(Function<Part, PartPose> pose, boolean left, float hips, double[] held) {
        int side = left ? 1 : -1;
        // In an arm that hangs, from its shoulder.
        double[] v = IN_HAND.apply(held[0] - side, held[1] + 2, held[2] - 10);
        v = turned(pose.apply(left ? Part.LEFT_ITEM : Part.RIGHT_ITEM), 1, v, side, ELBOW + FIST);
        v = turned(pose.apply(left ? Part.LEFT_FOREARM : Part.RIGHT_FOREARM), 1, v, side, ELBOW);
        PartPose arm = pose.apply(left ? Part.LEFT_ARM : Part.RIGHT_ARM);
        v = rot(arm, 1).apply(v[0], v[1], v[2]);
        v = new double[] {v[0] + SHOULDER_X * side + arm.offX(), v[1] + SHOULDER_Y + arm.offY(), v[2] + arm.offZ()};
        v = moved(pose.apply(Part.BODY), 1, v);
        return moved(pose.apply(Part.ROOT), hips, v);
    }

    /** Where item/handheld puts a point of the picture. */
    public static double[] held(double along) {
        double[] v = HELD.apply((along * 16 - 8) * SCALE, (along * 16 - 8) * SCALE, 0);
        return new double[] {v[0], v[1] + 4, v[2] + 0.5};
    }

    private static double[] moved(PartPose pose, float share, double[] v) {
        double[] out = turned(pose, share, v, 0, WAIST);
        return new double[] {out[0] + pose.offX() * share, out[1] + pose.offY() * share, out[2] + pose.offZ() * share};
    }

    /** About a point of the plane z = 0. */
    private static double[] turned(PartPose pose, float share, double[] v, double x, double y) {
        double[] out = rot(pose, share).apply(v[0] - x, v[1] - y, v[2]);
        return new double[] {out[0] + x, out[1] + y, out[2]};
    }

    private static Rot rot(PartPose pose, float share) {
        return Rot.ofDegrees(pose.rotX() * share, pose.rotY() * share, pose.rotZ() * share);
    }
}
