package dev.doomforge.gear;

import com.google.common.base.Suppliers;
import dev.doomforge.DoomForge;
import dev.doomforge.config.ServerConfig;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;

/** Armor for casters: each piece holds more essence, and the four together recover it faster. */
public final class VesperiteArmorItem extends ArmorItem {
    private static final double ESSENCE_PER_PIECE = 10.0;
    private static final List<EquipmentSlot> SET =
            List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
    private static final ResourceLocation SET_BONUS = id("vesperite_set");

    private final Supplier<ItemAttributeModifiers> modifiers;

    public VesperiteArmorItem(Type type, Properties properties) {
        super(GearMaterials.VESPERITE_ARMOR, type, properties);
        // Its own id per slot: two modifiers of an attribute with the same id replace each other.
        modifiers = Suppliers.memoize(() -> super.getDefaultAttributeModifiers().withModifierAdded(
                GearAttributes.MAX_ESSENCE,
                new AttributeModifier(id("armor." + type.getName()), ESSENCE_PER_PIECE,
                        AttributeModifier.Operation.ADD_VALUE),
                EquipmentSlotGroup.bySlot(type.getSlot())));
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, path);
    }

    @Override
    public ItemAttributeModifiers getDefaultAttributeModifiers() {
        return modifiers.get();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.doomforge.vesperite_armor.set",
                Math.round(100 * ServerConfig.vesperiteSetRegen())).withStyle(ChatFormatting.DARK_GREEN));
    }

    /**
     * Gives or takes the bonus of the full set. Server only. The modifier is never saved: Minecraft reports
     * the armor as just put on whenever a player joins or respawns.
     */
    public static void onEquipmentChange(LivingEquipmentChangeEvent event) {
        if (!(event.getEntity() instanceof Player player) || !event.getSlot().isArmor()) {
            return;
        }
        AttributeInstance regen = player.getAttribute(GearAttributes.ESSENCE_REGEN);
        if (regen == null) {
            return;
        }
        if (SET.stream().allMatch(slot -> player.getItemBySlot(slot).getItem() instanceof VesperiteArmorItem)) {
            regen.addOrUpdateTransientModifier(new AttributeModifier(SET_BONUS, ServerConfig.vesperiteSetRegen(),
                    AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        } else {
            regen.removeModifier(SET_BONUS);
        }
    }
}
