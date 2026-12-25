package dev.doomforge.gear;

import dev.doomforge.DoomForge;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.neoforged.neoforge.common.PercentageAttribute;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** What equipment can do for a caster. Synced, because the client draws the bar and predicts the regen. */
public final class GearAttributes {
    public static final DeferredRegister<Attribute> REGISTRY =
            DeferredRegister.create(Registries.ATTRIBUTE, DoomForge.MOD_ID);

    /** Essence on top of the configured maximum. */
    public static final DeferredHolder<Attribute, Attribute> MAX_ESSENCE = REGISTRY.register("max_essence",
            () -> new RangedAttribute("attribute.name.doomforge.max_essence", 0.0, 0.0, 1024.0).setSyncable(true));
    /** Multiplies the configured regeneration. */
    public static final DeferredHolder<Attribute, Attribute> ESSENCE_REGEN = REGISTRY.register("essence_regen",
            () -> new PercentageAttribute("attribute.name.doomforge.essence_regen", 1.0, 0.0, 1024.0).setSyncable(true));

    private GearAttributes() {
    }

    public static void addToPlayers(EntityAttributeModificationEvent event) {
        event.add(EntityType.PLAYER, MAX_ESSENCE);
        event.add(EntityType.PLAYER, ESSENCE_REGEN);
    }
}
