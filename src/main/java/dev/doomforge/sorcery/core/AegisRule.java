package dev.doomforge.sorcery.core;

/** Decides whether the Aegis shield stops a hit. */
public final class AegisRule {
    private AegisRule() {}

    /** True when {@code toSource} is within half the cone of {@code facing}, or has almost no length. */
    public static boolean inCone(Vec facing, Vec toSource, double coneDegrees) {
        Vec source = toSource.normalized();
        if (source.equals(Vec.ZERO)) return true;
        return AimCheck.angleDegrees(facing.normalized(), source) <= coneDegrees / 2.0;
    }

    public static boolean blocks(boolean active, Vec facing, AegisHit hit, double coneDegrees) {
        if (!active || hit.selfInflicted() || hit.toSource() == null || hit.explosion() || hit.unblockable()) {
            return false;
        }
        return inCone(facing, hit.toSource(), coneDegrees);
    }
}
