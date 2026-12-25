package dev.doomforge.gear;

import dev.doomforge.DoomForge;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.SimpleTier;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Vesperite: between iron and diamond, and easier to enchant than either. */
public final class GearMaterials {
    public static final DeferredRegister<ArmorMaterial> REGISTRY =
            DeferredRegister.create(Registries.ARMOR_MATERIAL, DoomForge.MOD_ID);

    private static final int ENCHANTABILITY = 20;
    /** Times each piece's own factor. Iron has 15 and diamond 33. */
    static final int ARMOR_DURABILITY = 24;

    /** Mines what iron mines. */
    public static final TagKey<Block> INCORRECT_FOR_VESPERITE_TOOL = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "incorrect_for_vesperite_tool"));

    public static final Tier VESPERITE_TIER = new SimpleTier(INCORRECT_FOR_VESPERITE_TOOL, 750, 7.0F, 2.5F,
            ENCHANTABILITY, () -> Ingredient.of(GearItems.VESPERITE_INGOT));

    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> VESPERITE_ARMOR = REGISTRY.register("vesperite",
            id -> new ArmorMaterial(
                    Map.of(ArmorItem.Type.BOOTS, 2, ArmorItem.Type.LEGGINGS, 6, ArmorItem.Type.CHESTPLATE, 7,
                            ArmorItem.Type.HELMET, 3, ArmorItem.Type.BODY, 7),
                    ENCHANTABILITY, SoundEvents.ARMOR_EQUIP_IRON, () -> Ingredient.of(GearItems.VESPERITE_INGOT),
                    List.of(new ArmorMaterial.Layer(id)), 1.0F, 0.0F));

    private GearMaterials() {
    }
}
