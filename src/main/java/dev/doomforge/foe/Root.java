package dev.doomforge.foe;

import dev.doomforge.DoomForge;
import java.util.Locale;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Reasons why somebody cannot walk or jump of their own will. They still fall and can still be pushed. Never saved. */
enum Root {
    STRIKING, STAGGERED, WAITING;

    private final ResourceLocation id =
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "rooted_" + name().toLowerCase(Locale.ROOT));

    void hold(LivingEntity entity) {
        hold(entity, Attributes.MOVEMENT_SPEED);
        hold(entity, Attributes.FLYING_SPEED);
        hold(entity, Attributes.JUMP_STRENGTH);
    }

    private void hold(LivingEntity entity, Holder<Attribute> attribute) {
        AttributeInstance value = entity.getAttribute(attribute);
        if (value != null && !value.hasModifier(id)) {
            value.addTransientModifier(new AttributeModifier(id, -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    void release(LivingEntity entity) {
        release(entity, Attributes.MOVEMENT_SPEED);
        release(entity, Attributes.FLYING_SPEED);
        release(entity, Attributes.JUMP_STRENGTH);
    }

    private void release(LivingEntity entity, Holder<Attribute> attribute) {
        AttributeInstance value = entity.getAttribute(attribute);
        if (value != null) {
            value.removeModifier(id);
        }
    }
}
