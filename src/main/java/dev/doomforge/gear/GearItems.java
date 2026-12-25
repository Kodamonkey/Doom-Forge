package dev.doomforge.gear;

import dev.doomforge.DoomForge;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.component.Unbreakable;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Every item of the mod, in the order of its creative tab. The damage and speed given here are what a
 * plain vanilla attack uses; the combo takes the damage and has its own times.
 */
public final class GearItems {
    public static final DeferredRegister.Items REGISTRY = DeferredRegister.createItems(DoomForge.MOD_ID);
    private static final Tier TIER = GearMaterials.VESPERITE_TIER;

    public static final DeferredItem<BlockItem> VESPERITE_ORE = REGISTRY.registerSimpleBlockItem(GearBlocks.VESPERITE_ORE);
    public static final DeferredItem<BlockItem> DEEPSLATE_VESPERITE_ORE =
            REGISTRY.registerSimpleBlockItem(GearBlocks.DEEPSLATE_VESPERITE_ORE);
    public static final DeferredItem<Item> RAW_VESPERITE = REGISTRY.registerSimpleItem("raw_vesperite");
    public static final DeferredItem<Item> VESPERITE_INGOT = REGISTRY.registerSimpleItem("vesperite_ingot");
    public static final DeferredItem<BlockItem> RAW_VESPERITE_BLOCK =
            REGISTRY.registerSimpleBlockItem(GearBlocks.RAW_VESPERITE_BLOCK);
    public static final DeferredItem<BlockItem> VESPERITE_BLOCK =
            REGISTRY.registerSimpleBlockItem(GearBlocks.VESPERITE_BLOCK);

    public static final DeferredItem<SwordItem> VESPERITE_SWORD = sword("vesperite_sword", 3.0F, -2.4F);
    public static final DeferredItem<SwordItem> VESPERITE_GREATSWORD = sword("vesperite_greatsword", 5.5F, -3.0F);
    public static final DeferredItem<SwordItem> VESPERITE_DAGGERS = sword("vesperite_daggers", 1.0F, -1.6F);

    public static final DeferredItem<ShovelItem> VESPERITE_SHOVEL = REGISTRY.registerItem("vesperite_shovel",
            p -> new ShovelItem(TIER, p.attributes(DiggerItem.createAttributes(TIER, 1.5F, -3.0F))));
    public static final DeferredItem<PickaxeItem> VESPERITE_PICKAXE = REGISTRY.registerItem("vesperite_pickaxe",
            p -> new PickaxeItem(TIER, p.attributes(DiggerItem.createAttributes(TIER, 1.0F, -2.8F))));
    public static final DeferredItem<AxeItem> VESPERITE_AXE = REGISTRY.registerItem("vesperite_axe",
            p -> new AxeItem(TIER, p.attributes(DiggerItem.createAttributes(TIER, 5.5F, -3.0F))));
    public static final DeferredItem<HoeItem> VESPERITE_HOE = REGISTRY.registerItem("vesperite_hoe",
            p -> new HoeItem(TIER, p.attributes(DiggerItem.createAttributes(TIER, -2.5F, -0.5F))));

    public static final DeferredItem<ArmorItem> VESPERITE_HELMET = armor("vesperite_helmet", ArmorItem.Type.HELMET);
    public static final DeferredItem<ArmorItem> VESPERITE_CHESTPLATE =
            armor("vesperite_chestplate", ArmorItem.Type.CHESTPLATE);
    public static final DeferredItem<ArmorItem> VESPERITE_LEGGINGS =
            armor("vesperite_leggings", ArmorItem.Type.LEGGINGS);
    public static final DeferredItem<ArmorItem> VESPERITE_BOOTS = armor("vesperite_boots", ArmorItem.Type.BOOTS);

    /** The weapons of the guardians, a little above vesperite. */
    public static final DeferredItem<TrophyItem> OATH = trophy("oath", 4.0F, -2.4F, new Item.Properties());
    public static final DeferredItem<TrophyItem> VEILED_NEEDLE =
            trophy("veiled_needle", 2.0F, -1.6F, new Item.Properties());
    public static final DeferredItem<TrophyItem> ANVILBREAKER =
            trophy("anvilbreaker", 6.5F, -3.0F, new Item.Properties());
    public static final DeferredItem<TrophyItem> LAST_BLADE = trophy("last_blade", 5.0F, -2.4F,
            new Item.Properties().component(DataComponents.UNBREAKABLE, new Unbreakable(true)));

    private GearItems() {
    }

    /** {@code damage} goes on top of the material's and of the player's own 1. */
    private static DeferredItem<SwordItem> sword(String name, float damage, float speed) {
        return REGISTRY.registerItem(name,
                p -> new SwordItem(TIER, p.attributes(SwordItem.createAttributes(TIER, damage, speed))));
    }

    private static DeferredItem<TrophyItem> trophy(String name, float damage, float speed, Item.Properties p) {
        return REGISTRY.registerItem(name, properties -> new TrophyItem(TIER,
                properties.attributes(SwordItem.createAttributes(TIER, damage, speed))), p.fireResistant().rarity(Rarity.EPIC));
    }

    private static DeferredItem<ArmorItem> armor(String name, ArmorItem.Type type) {
        return REGISTRY.registerItem(name, p -> new VesperiteArmorItem(type,
                p.durability(type.getDurability(GearMaterials.ARMOR_DURABILITY))));
    }
}
