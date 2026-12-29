package dev.doomforge.anim.core;

/** Rotation in degrees and offset in pixels (1/16 of a block) of one part. */
public record PartPose(float rotX, float rotY, float rotZ, float offX, float offY, float offZ) {
    public static final PartPose ZERO = new PartPose(0, 0, 0, 0, 0, 0);

    public static PartPose lerp(PartPose a, PartPose b, float t) {
        return new PartPose(mix(a.rotX, b.rotX, t), mix(a.rotY, b.rotY, t), mix(a.rotZ, b.rotZ, t),
                mix(a.offX, b.offX, t), mix(a.offY, b.offY, t), mix(a.offZ, b.offZ, t));
    }

    /** Each number of this pose plus so many times that of the other one. */
    public PartPose plus(PartPose o, float times) {
        return new PartPose(rotX + o.rotX * times, rotY + o.rotY * times, rotZ + o.rotZ * times,
                offX + o.offX * times, offY + o.offY * times, offZ + o.offZ * times);
    }

    /** The same pose seen in a mirror, for the opposite side of the body. */
    public PartPose mirrored() { return new PartPose(rotX, -rotY, -rotZ, -offX, offY, offZ); }

    /** The same pose with no angle beyond half a turn: 200 degrees one way are 160 the other. */
    public PartPose unwound() { return new PartPose(unwound(rotX), unwound(rotY), unwound(rotZ), offX, offY, offZ); }

    private static float unwound(float degrees) { return degrees - 360 * Math.round(degrees / 360); }

    private static float mix(float a, float b, float t) { return a + (b - a) * t; }
}
