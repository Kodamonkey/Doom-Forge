package dev.doomforge.combat.core;

/** Damage and knockback of a combo hit, before enchantments and armor. */
public final class StrikeMath {
    /** Knockback vanilla gives per level of the Knockback enchantment. */
    private static final float KNOCKBACK_PER_LEVEL = 0.5f;

    private StrikeMath() {}

    public static float hitDamage(float weaponDamage, HitSpec spec) {
        return shareOf(weaponDamage, spec.damageFraction());
    }

    public static float shareOf(float weaponDamage, float share) {
        return Math.max(0f, weaponDamage * share);
    }

    /**
     * The same with what enchantments and lights add to the weapon: in the same share, but never more than once.
     *
     * @param whole the damage of a full blow with all that
     */
    public static float shareOf(float weaponDamage, float whole, float share) {
        return Math.max(0f, weaponDamage * share + (whole - weaponDamage) * Math.min(1f, share));
    }

    /** A share of the hit, or vanilla's sweeping damage if that is more; never above the hit itself. */
    public static float secondaryDamage(float hitDamage, float secondaryFraction, float sweepRatio) {
        return Math.min(hitDamage, Math.max(secondaryFraction * hitDamage, 1f + sweepRatio * hitDamage));
    }

    public static float knockback(float knockback, float enchantKnockback) {
        return knockback + KNOCKBACK_PER_LEVEL * enchantKnockback;
    }
}
