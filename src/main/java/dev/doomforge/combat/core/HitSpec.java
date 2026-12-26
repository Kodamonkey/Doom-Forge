package dev.doomforge.combat.core;

/** One hit of a combo: when it lands, how long it lasts and how hard it is. Out-of-range values are corrected. */
public record HitSpec(int impactTick, int durationTicks, float damageFraction, float knockback) {
    public HitSpec {
        durationTicks = Math.max(1, durationTicks);
        impactTick = Math.clamp(impactTick, 0, durationTicks - 1);
        damageFraction = Math.max(0f, damageFraction);
        knockback = Math.max(0f, knockback);
    }

    /** When the blade is heard, with the new core: a tick before it lands. */
    public int whistleTick() { return Math.max(0, impactTick - 1); }
}
