package dev.doomforge.sorcery;

import dev.doomforge.DoomForge;
import javax.annotation.Nullable;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;

/**
 * The arcane damage types. They are datapack entries ({@code data/doomforge/damage_type}).
 * None is {@code minecraft:magic}, so the dash avoids them.
 */
public final class SorceryDamage {
    /** Repulsion and other area spells. */
    public static final ResourceKey<DamageType> ARCANE = key("arcane");
    /** The arcane bolt; tagged {@code minecraft:is_projectile}. */
    public static final ResourceKey<DamageType> ARCANE_BOLT = key("arcane_bolt");

    /** Convergence; tagged {@code minecraft:is_projectile} too. */
    public static final ResourceKey<DamageType> CONVERGENCE = key("convergence");

    /** The cut of the Arcane Edge; tagged {@code minecraft:is_projectile} too. */
    public static final ResourceKey<DamageType> ARCANE_CUT = key("arcane_cut");

    private SorceryDamage() {
    }

    private static ResourceKey<DamageType> key(String path) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, path));
    }

    /** Damage dealt directly by a caster. */
    public static DamageSource arcane(Level level, Entity caster) {
        return level.damageSources().source(ARCANE, caster);
    }

    /** Damage dealt by a bolt, credited to its owner when there is one. */
    public static DamageSource bolt(Level level, Entity projectile, @Nullable Entity owner) {
        // DamageSources.source(key, a, b) builds new DamageSource(holder, direct = a, causing = b),
        // whatever its parameter names say; vanilla arrows pass (arrow, shooter) the same way.
        return level.damageSources().source(ARCANE_BOLT, projectile, owner);
    }

    /** Damage dealt by Convergence's sphere, credited the same way. */
    public static DamageSource convergence(Level level, Entity sphere, @Nullable Entity owner) {
        return level.damageSources().source(CONVERGENCE, sphere, owner);
    }

    /** Damage dealt by a cut in flight, credited the same way. */
    public static DamageSource arcaneCut(Level level, Entity cut, @Nullable Entity owner) {
        return level.damageSources().source(ARCANE_CUT, cut, owner);
    }

    /**
     * A bolt of this caster has just hit them. Bolts do not wait for the pause after a hit, but several thrown at once by
     * a monster are one blow, however close they are thrown from.
     */
    static boolean justStruck(@Nullable Entity caster, Entity target) {
        return caster != null && target instanceof LivingEntity living && living.invulnerableTime > 10
                && living.getLastDamageSource() instanceof DamageSource last && last.is(ARCANE_BOLT) && last.getEntity() == caster;
    }

    /** The spells of a monster go by the others, unless it is fighting them. */
    public static boolean spares(@Nullable Entity caster, Entity target) {
        return caster instanceof Enemy && target instanceof Enemy && !(caster instanceof Mob mob && mob.getTarget() == target);
    }
}
