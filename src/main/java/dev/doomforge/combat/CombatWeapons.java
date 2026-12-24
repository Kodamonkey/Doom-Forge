package dev.doomforge.combat;

import dev.doomforge.DoomForge;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/** Which items fight with the combo, and which blocks they still break like in Minecraft. */
public final class CombatWeapons {
    /** All swords by default, including modded ones tagged {@code minecraft:swords}. */
    public static final TagKey<Item> COMBO_WEAPONS =
            TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "combo_weapons"));
    /** Blocks a combo weapon breaks with the attack button instead of striking. */
    public static final TagKey<Block> WEAPON_BREAKABLE =
            TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "weapon_breakable"));

    private CombatWeapons() {
    }

    public static boolean isComboWeapon(ItemStack stack) {
        return !stack.isEmpty() && stack.is(COMBO_WEAPONS);
    }
}
