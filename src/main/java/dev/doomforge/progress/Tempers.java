package dev.doomforge.progress;

import dev.doomforge.DoomForge;
import dev.doomforge.combat.CombatWeapons;
import dev.doomforge.config.ProgressConfig;
import dev.doomforge.progress.core.Tempering;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** Tempered weapons: the level is a component of the stack, and the damage and the name follow from it. */
public final class Tempers {
    private static final ResourceLocation MODIFIER = ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "temper");

    private Tempers() {
    }

    public static int level(ItemStack stack) {
        return Tempering.clamp(stack.getOrDefault(ProgressRegistry.TEMPER.get(), 0));
    }

    public static boolean canTemper(ItemStack stack) {
        return CombatWeapons.isComboWeapon(stack);
    }

    /** The weapon at this level, as a new stack. */
    public static ItemStack at(ItemStack weapon, int level) {
        ItemStack stack = weapon.copy();
        stack.set(ProgressRegistry.TEMPER.get(), Tempering.clamp(level));
        rename(stack);
        return stack;
    }

    /** {@code Sword +2}. A name given at an anvil stays as it was given; the tooltip adds the level to that one. */
    private static void rename(ItemStack stack) {
        stack.set(DataComponents.ITEM_NAME, withLevel(stack.getItem().getName(stack), level(stack)));
    }

    private static Component withLevel(Component name, int level) {
        return Component.translatable("item.doomforge.tempered", name, level);
    }

    /** On top of everything the weapon already does, so the tooltip shows it too. */
    public static void onAttributes(ItemAttributeModifierEvent event) {
        int level = level(event.getItemStack());
        if (level > 0) {
            event.replaceModifier(Attributes.ATTACK_DAMAGE, new AttributeModifier(MODIFIER,
                    Tempering.bonus(level, ProgressConfig.temperDamage()), AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                    EquipmentSlotGroup.MAINHAND);
        }
    }

    /** Smithing copies the name along with the rest: the sword it became must not keep the name of what it was. */
    public static void onEquipmentChange(LivingEquipmentChangeEvent event) {
        ItemStack stack = event.getTo();
        if (event.getSlot() == EquipmentSlot.MAINHAND && !event.getEntity().level().isClientSide && level(stack) > 0
                && !withLevel(stack.getItem().getName(stack), level(stack)).equals(stack.get(DataComponents.ITEM_NAME))) {
            rename(stack);
        }
    }

    public static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (level(stack) > 0 && stack.has(DataComponents.CUSTOM_NAME) && !event.getToolTip().isEmpty()) {
            event.getToolTip().set(0, Component.empty().append(event.getToolTip().get(0))
                    .append(Component.literal(" +" + level(stack)).withStyle(ChatFormatting.GOLD)));
        }
    }
}
