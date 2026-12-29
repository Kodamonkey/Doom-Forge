package dev.doomforge.anim.core;

/**
 * What the clips do to a part, on top of the pose that the game gave it.
 *
 * @param set   where its angles go, by the way round that it says, or null if the clips add to the game's: {@link Mode}
 * @param add   the angles they add, none if {@code set}, and the offset, which always adds; as they are to be added
 * @param share how much the clips show, 0 to 1: how far towards {@code set} the angles are and, for a part that adds, how
 *              much whatever else moves it by itself (the swing of the walk) has to give way
 */
public record Seen(Quat set, PartPose add, float share) {
    /** Of a part that adds, and of one that is set. */
    static final Seen NOTHING = new Seen(null, PartPose.ZERO, 0);
    static final Seen LIMP = new Seen(Quat.NONE, PartPose.ZERO, 0);

    static Seen nothing(Mode mode) { return mode == Mode.SET ? LIMP : NOTHING; }

    static Seen of(PartPose pose, Mode mode) {
        return mode == Mode.ADD ? new Seen(null, pose, 1) : of(pose, Quat.of(pose).near(Quat.NONE));
    }

    static Seen of(PartPose pose, Quat set) {
        return new Seen(set, new PartPose(0, 0, 0, pose.offX(), pose.offY(), pose.offZ()), 1);
    }

    /** {@code top} on this, as far as its share goes. */
    Seen under(Seen top, float over) {
        if (over <= 0) return this;
        if (over >= 1) return top;
        float both = share + (top.share - share) * over;
        return new Seen(set == null ? null : both <= 0 ? top.set : set.towards(top.set, top.share * over / both),
                PartPose.lerp(add, top.add, over), both);
    }

    Seen mirrored() { return new Seen(set == null ? null : set.mirrored(), add.mirrored(), share); }

    /** The part is where the game left it. */
    public boolean nothing() { return share == 0 && add.equals(PartPose.ZERO); }

    /** The angles of the part, in radians and in the order of Minecraft's model parts, if the game had these. */
    public float[] angles(float x, float y, float z) {
        if (set == null) {
            return new float[] {x + (float) Math.toRadians(add.rotX()), y + (float) Math.toRadians(add.rotY()),
                    z + (float) Math.toRadians(add.rotZ())};
        }
        return share <= 0 ? new float[] {x, y, z} : Quat.ofRadians(x, y, z).along(set, share).angles();
    }
}
