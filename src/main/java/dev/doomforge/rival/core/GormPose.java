package dev.doomforge.rival.core;

/**
 * Where every joint of his body is, in degrees, as the models of the game count them: x bends forward what stands and
 * backward what hangs, y turns towards his right, z takes what hangs out to his right. {@link #solve} puts whatever is
 * lowest of him, a foot, a knee or his seat, on the floor.
 */
public final class GormPose {
    public enum Joint { HIPS, BELLY, CHEST, HEAD, ARM_RIGHT, FORE_RIGHT, ARM_LEFT, FORE_LEFT, LEG_RIGHT, SHIN_RIGHT, LEG_LEFT, SHIN_LEFT }

    private static final int AHEAD = Joint.values().length * 3;
    private static final int LIFT = AHEAD + 1;
    private static final int GATES = AHEAD + 2;
    private static final int SIZE = AHEAD + 3;
    /** Pixels from the hip to the knee and from the knee to the sole. */
    private static final float THIGH = 8;
    private static final float SHIN = 8;
    /** Half as thick as a knee, and what there is under the hip of somebody who sits. */
    private static final float KNEE = 5;
    private static final float SEAT = 4;

    private final float[] v = new float[SIZE];

    public GormPose set(Joint joint, float x, float y, float z) {
        int i = joint.ordinal() * 3;
        v[i] = x;
        v[i + 1] = y;
        v[i + 2] = z;
        return this;
    }

    public GormPose hips(float x, float y, float z) { return set(Joint.HIPS, x, y, z); }

    /** The whole back: two fifths of it in the belly and the rest in the chest. */
    public GormPose back(float x, float y, float z) {
        return set(Joint.BELLY, x * 0.4f, y * 0.4f, z * 0.4f).set(Joint.CHEST, x * 0.6f, y * 0.6f, z * 0.6f);
    }

    public GormPose head(float x, float y, float z) { return set(Joint.HEAD, x, y, z); }

    /** @param elbow how much it is bent */
    public GormPose right(float x, float y, float z, float elbow) {
        return set(Joint.ARM_RIGHT, x, y, z).set(Joint.FORE_RIGHT, -elbow, 0, 0);
    }

    public GormPose left(float x, float y, float z, float elbow) {
        return set(Joint.ARM_LEFT, x, y, z).set(Joint.FORE_LEFT, -elbow, 0, 0);
    }

    /** @param right,left how far ahead each thigh goes, and how much its knee is bent */
    public GormPose legs(float right, float rightKnee, float left, float leftKnee) {
        return set(Joint.LEG_RIGHT, -right, 0, 6).set(Joint.SHIN_RIGHT, rightKnee, 0, 0)
                .set(Joint.LEG_LEFT, -left, 0, -6).set(Joint.SHIN_LEFT, leftKnee, 0, 0);
    }

    /** Pixels that the whole body goes ahead and up. */
    public GormPose shift(float ahead, float lift) {
        v[AHEAD] = ahead;
        v[LIFT] = lift;
        return this;
    }

    /** How far the plates of his chest are open, from 0 to 1. */
    public GormPose gates(float open) {
        v[GATES] = open;
        return this;
    }

    public float get(Joint joint, int axis) { return v[joint.ordinal() * 3 + axis]; }

    public float ahead() { return v[AHEAD]; }

    public float gates() { return v[GATES]; }

    public GormPose copy() { return new GormPose().from(this); }

    public GormPose from(GormPose other) {
        System.arraycopy(other.v, 0, v, 0, SIZE);
        return this;
    }

    /** Goes part of the way to another one. */
    public GormPose towards(GormPose other, float share) {
        for (int i = 0; i < SIZE; i++) v[i] += (other.v[i] - v[i]) * share;
        return this;
    }

    /** Adds a small movement on top. */
    public GormPose nudge(Joint joint, float x, float y, float z) {
        int i = joint.ordinal() * 3;
        v[i] += x;
        v[i + 1] += y;
        v[i + 2] += z;
        return this;
    }

    /** Pixels that the hips have to go down for what is lowest of him to be on the floor, less what he jumps. */
    public float solve() {
        float hips = get(Joint.HIPS, 0);
        float right = reach(hips + get(Joint.LEG_RIGHT, 0), get(Joint.SHIN_RIGHT, 0));
        float left = reach(hips + get(Joint.LEG_LEFT, 0), get(Joint.SHIN_LEFT, 0));
        return THIGH + SHIN - Math.max(SEAT, Math.max(right, left)) - v[LIFT];
    }

    private static float reach(float thigh, float knee) {
        return THIGH * cos(thigh) + Math.max(KNEE, SHIN * cos(thigh + knee));
    }

    private static float cos(float degrees) { return (float) Math.cos(Math.toRadians(degrees)); }
}
