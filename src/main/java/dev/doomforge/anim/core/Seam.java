package dev.doomforge.anim.core;

/**
 * Joins what a part was doing to what it does from now on. How far apart both were, and how much faster the first one
 * went, is put on top of the second one and fades out, so that neither the place nor the speed of the part jumps.
 *
 * @param gap   angles as in {@link Seen#add}; of a part that is set, the turn from the second pose to the first one
 * @param speed how fast the gap changes at first, in a tick
 * @param limp  the pose towards which the first one was, for a second one that is none
 * @param other the first one went round from the game's pose by the other side than the second one: until this is over, so
 *              does what is seen. By the shortest way an arm would jump to the other side on passing half a turn
 * @param rest  the second one is nothing: the part stops there
 */
record Seam(PartPose gap, PartPose speed, float shareGap, float shareSpeed, Quat limp, boolean other, boolean rest, double start,
        float ticks) {
    /** The most that a part goes on by itself before it turns back: degrees, pixels and share. */
    static final float DEGREES = 25;
    /** The same on its way to rest. A roll that ends on its feet still turning would swing round past them. */
    static final float RESTING_DEGREES = 6;
    static final float PIXELS = 1;
    static final float SHARE = 0.1f;
    /** The most of {@link #coasting}, at a third of its way. */
    private static final float PEAK = 16f / 81;

    /**
     * @param before what was seen until now, and what would have been a moment later
     * @param after  the same of what takes its place
     * @param moment ticks between both
     */
    static Seam between(Seen before, Seen beforeSoon, Seen after, Seen afterSoon, float moment, double now, float ticks) {
        // Going to nothing it keeps the pose that it had, and coming from nothing it takes the new one at once.
        Quat limp = after.set() == null || after.share() > 0 ? null : before.set();
        boolean free = after.set() == null || before.share() > 0;
        PartPose gap = gap(before, after, limp, free);
        PartPose soon = gap(beforeSoon, afterSoon, limp, free);
        PartPose more = soon.plus(gap, -1);
        if (after.set() != null) more = nearest(soon, gap).plus(gap, -1);
        else more = more.unwound();
        float share = before.share() - after.share();
        boolean other = after.set() != null && before.share() > 0 && turned(gap, limp == null ? after.set() : limp).isOther(before.set());
        return new Seam(gap, PartPose.ZERO.plus(more, 1 / moment), share,
                (beforeSoon.share() - afterSoon.share() - share) / moment, limp, other, after.share() == 0, now, ticks);
    }

    private static Quat turned(PartPose turn, Quat first) {
        return Quat.turning(turn.rotX(), turn.rotY(), turn.rotZ()).times(first);
    }

    private static PartPose gap(Seen a, Seen b, Quat limp, boolean free) {
        PartPose off = a.add().plus(b.add(), -1).unwound();
        if (b.set() == null) return off;
        if (!free) return new PartPose(0, 0, 0, off.offX(), off.offY(), off.offZ());
        double[] way = a.set().times((limp == null ? b.set() : limp).back()).shortest();
        return new PartPose((float) way[0], (float) way[1], (float) way[2], off.offX(), off.offY(), off.offZ());
    }

    /** Almost half a turn away, the shortest way changes sides from one moment to the next. This one stays on the same. */
    private static PartPose nearest(PartPose turn, PartPose to) {
        double length = Math.sqrt(turn.rotX() * turn.rotX() + turn.rotY() * turn.rotY() + turn.rotZ() * turn.rotZ());
        if (length < 90 || turn.rotX() * to.rotX() + turn.rotY() * to.rotY() + turn.rotZ() * to.rotZ() >= 0) return turn;
        float other = (float) ((length - 360) / length);
        return new PartPose(turn.rotX() * other, turn.rotY() * other, turn.rotZ() * other, turn.offX(), turn.offY(), turn.offZ());
    }

    boolean over(double now) { return now - start >= ticks; }

    /** What is seen of {@code after} at this moment. */
    Seen on(Seen after, double now) {
        if (over(now)) return after;
        float t = (float) Math.max(0, now - start);
        float turning = (float) Math.sqrt(speed.rotX() * speed.rotX() + speed.rotY() * speed.rotY() + speed.rotZ() * speed.rotZ());
        float gone = gone(t);
        float coast = coast(turning, rest ? RESTING_DEGREES : DEGREES, t);
        PartPose left = new PartPose(gap.rotX() * gone + speed.rotX() * coast, gap.rotY() * gone + speed.rotY() * coast,
                gap.rotZ() * gone + speed.rotZ() * coast, left(gap.offX(), speed.offX(), PIXELS, t),
                left(gap.offY(), speed.offY(), PIXELS, t), left(gap.offZ(), speed.offZ(), PIXELS, t));
        float share = Math.clamp(after.share() + left(shareGap, shareSpeed, SHARE, t), 0f, 1f);
        if (after.set() == null) return new Seen(null, after.add().plus(left, 1), share);
        Quat set = turned(left, limp == null ? after.set() : limp);
        return new Seen(other ? set.other() : set, after.add().plus(new PartPose(0, 0, 0, left.offX(), left.offY(), left.offZ()), 1), share);
    }

    float left(float gap, float speed, float most, float t) { return gap * gone(t) + speed * coast(speed, most, t); }

    /** What is left of a gap: all at first and nothing at the end, still at both. */
    private float gone(float t) {
        float u = Math.min(1, t / ticks);
        return 1 - u * u * u * (10 - u * (15 - 6 * u));
    }

    /** For how many ticks at its first speed something has gone on. Something fast stops soon: an arm in full swing would go right round. */
    private float coast(float speed, float most, float t) {
        float run = Math.min(ticks, most / (PEAK * Math.abs(speed)));
        return t >= run ? 0 : run * coasting(t / run);
    }

    /** Leaves 0 at full speed and is back there, still, at 1. */
    private static float coasting(float u) { return u * (1 - u * u * (6 - u * (8 - 3 * u))); }
}
