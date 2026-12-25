package dev.doomforge.combat;

import dev.doomforge.DoomForge;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;

/** Tags for the hits that get past a defence ({@code data/doomforge/tags/damage_type}). */
public final class DamageTags {
    /** The dash's invulnerability does not stop it. */
    public static final TagKey<DamageType> BYPASS_DODGE = tag("bypass_dodge");
    /** Neither the aegis nor the guard stops it, and it cannot be parried. */
    public static final TagKey<DamageType> UNBLOCKABLE = tag("unblockable");
    /** The guard stops it, but it cannot be parried. */
    public static final TagKey<DamageType> UNPARRYABLE = tag("unparryable");

    private DamageTags() {
    }

    private static TagKey<DamageType> tag(String name) {
        return TagKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, name));
    }
}
