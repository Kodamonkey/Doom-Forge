package dev.doomforge.rival.core;

/**
 * How a body with elbows, knees and a weapon stands. Degrees as Minecraft's models take them, and pixels.
 *
 * <p>Arms are relative to the torso: with x at 0 they hang, at -90 they point ahead and at -180 up; y turns them
 * inwards or outwards when they point ahead, and z opens them when they hang (positive for the right one, negative
 * for the left one).
 */
public record BodyPose(Trunk trunk, Arm right, Arm left, Blade blade, Feet feet) {
    /**
     * @param lean  forward over the hips
     * @param twist positive takes the right shoulder back
     * @param side  positive leans to its right
     * @param nod   of the head, on top of looking at somebody; positive looks down
     */
    public record Trunk(float lean, float twist, float side, float nod) {}

    /** @param elbow how far it is bent; 0 is straight */
    public record Arm(float x, float y, float z, float elbow) {}

    /** The weapon in its hand. At 0 it points where a hanging hand looks, ahead; at x 90 it goes on along the arm. */
    public record Blade(float x, float y, float z) {}

    /** Where each foot is, ahead of the hips; how far apart, and how much lower the hips are. */
    public record Feet(float right, float left, float apart, float drop) {}

    public static BodyPose lerp(BodyPose a, BodyPose b, float t) {
        if (t <= 0) return a;
        if (t == 1) return b;
        return new BodyPose(new Trunk(mix(a.trunk.lean, b.trunk.lean, t), mix(a.trunk.twist, b.trunk.twist, t),
                mix(a.trunk.side, b.trunk.side, t), mix(a.trunk.nod, b.trunk.nod, t)),
                mix(a.right, b.right, t), mix(a.left, b.left, t),
                new Blade(mix(a.blade.x, b.blade.x, t), mix(a.blade.y, b.blade.y, t), mix(a.blade.z, b.blade.z, t)),
                mix(a.feet, b.feet, t));
    }

    /** The same with the feet, and nothing else, so far on their way to these. */
    public BodyPose towards(Feet to, float t) { return new BodyPose(trunk, right, left, blade, mix(feet, to, t)); }

    private static Feet mix(Feet a, Feet b, float t) {
        return new Feet(mix(a.right, b.right, t), mix(a.left, b.left, t), mix(a.apart, b.apart, t), mix(a.drop, b.drop, t));
    }

    private static Arm mix(Arm a, Arm b, float t) {
        return new Arm(mix(a.x, b.x, t), mix(a.y, b.y, t), mix(a.z, b.z, t), mix(a.elbow, b.elbow, t));
    }

    private static float mix(float a, float b, float t) { return a + (b - a) * t; }
}
