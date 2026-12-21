package dev.doomforge.sorcery.core;

/** Range and push math for the Repulsion spell. */
public final class RepulsionMath {
    private RepulsionMath() {}

    public static boolean inRange(Vec fromCaster, double radius) {
        return fromCaster.length() <= radius;
    }

    /** Push away from the caster; falls back to the caster's facing, then to straight up. */
    public static Vec impulse(Vec fromCaster, Vec casterFacing, SorceryTuning t) {
        Vec dir = horizontalDirection(fromCaster);
        if (dir.equals(Vec.ZERO)) dir = horizontalDirection(casterFacing);
        Vec push = dir.scale(t.repulsionHorizontal());
        return new Vec(push.x(), t.repulsionVertical(), push.z());
    }

    private static Vec horizontalDirection(Vec v) {
        Vec h = v.horizontal();
        if (!h.isFinite() || h.length() < 1e-3) return Vec.ZERO;
        return h.normalized();
    }
}
