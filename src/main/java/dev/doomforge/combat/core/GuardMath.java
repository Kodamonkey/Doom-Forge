package dev.doomforge.combat.core;

/** Where the guard covers and what it costs. */
public final class GuardMath {
    /** Closer than this, whoever strikes is on top of the player and has no side. */
    private static final double SAME_PLACE = 1e-3;

    private GuardMath() {}

    /**
     * Whether something at this horizontal offset from the player is within the cone.
     *
     * @param yaw where the player faces, in Minecraft's degrees: 0 is +z and 90 is -x
     */
    public static boolean inFront(double yaw, double dx, double dz, double coneDegrees) {
        double distance = Math.hypot(dx, dz);
        if (distance < SAME_PLACE) return true;
        double facing = Math.toRadians(yaw);
        double cos = (-Math.sin(facing) * dx + Math.cos(facing) * dz) / distance;
        return Math.toDegrees(Math.acos(Math.clamp(cos, -1.0, 1.0))) <= coneDegrees / 2 + 1e-6;
    }

    /** Stamina that stopping a blow takes. {@code damage} without the world's difficulty. */
    public static float cost(float damage, float discount, GuardTuning t) {
        return Math.max(t.minCost(), damage * t.costShare() * (1f - discount));
    }

    /** The damage before Minecraft halved it for an easy world: {@code min(d / 2 + 1, d)}. */
    public static float undoEasy(float damage) { return damage <= 2f ? damage : (damage - 1f) * 2f; }

    /** The damage before Minecraft raised it by half for a hard world. */
    public static float undoHard(float damage) { return damage / 1.5f; }

    /** Vanilla ignores a blow this close to the last one, unless it is a harder one. */
    public static boolean ignoredByVanilla(int invulnerableTicks, boolean bypassesCooldown, float damage, float lastHurt) {
        return invulnerableTicks > 10 && !bypassesCooldown && damage <= lastHurt;
    }
}
