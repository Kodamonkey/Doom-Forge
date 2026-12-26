package dev.doomforge.combat;

import dev.doomforge.DoomForge;
import javax.annotation.Nullable;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * The damage types of the weapons ({@code data/doomforge/damage_type}). Their tags let quick
 * hits through Minecraft's brief invulnerability and leave the knockback to the combo.
 */
public final class CombatDamage {
    public static final ResourceKey<DamageType> STRIKE = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "strike"));
    public static final ResourceKey<DamageType> SHOCKWAVE = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "shockwave"));

    private CombatDamage() {
    }

    /** A direct hit by the player, like a vanilla sword hit: enchantments, loot and anger all see it. */
    public static DamageSource strike(Level level, Player attacker) {
        return level.damageSources().source(STRIKE, attacker);
    }

    /** What a weapon sends along the ground: the same, but from afar. A guard stops it and nobody parries it. */
    public static DamageSource shockwave(Level level, @Nullable Entity attacker) {
        return level.damageSources().source(SHOCKWAVE, attacker);
    }
}
