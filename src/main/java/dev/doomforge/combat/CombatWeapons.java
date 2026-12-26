package dev.doomforge.combat;

import dev.doomforge.DoomForge;
import dev.doomforge.combat.core.ComboTuning;
import dev.doomforge.combat.core.MoveTable;
import dev.doomforge.combat.core.WeaponKind;
import dev.doomforge.config.GuardConfig;
import dev.doomforge.config.ServerConfig;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/** Which items fight with the combo, and which blocks they still break like in Minecraft. */
public final class CombatWeapons {
    /** All swords by default, including modded ones tagged {@code minecraft:swords}. */
    public static final TagKey<Item> COMBO_WEAPONS =
            TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "combo_weapons"));
    /** Slow, hard and long. Also combo weapons. */
    public static final TagKey<Item> HEAVY_WEAPONS =
            TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "heavy_weapons"));
    /** Quick, soft and short. Also combo weapons. */
    public static final TagKey<Item> LIGHT_WEAPONS =
            TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "light_weapons"));
    /** Blocks a combo weapon breaks with the attack button instead of striking. */
    public static final TagKey<Block> WEAPON_BREAKABLE =
            TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "weapon_breakable"));

    /** Blocks that the use button still uses, instead of raising the guard. */
    public static final TagKey<Block> USE_WITH_WEAPON =
            TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "use_with_weapon"));
    /** What the off hand still uses, instead of raising the guard. Food needs no tag: it counts while it can be eaten. */
    public static final TagKey<Item> OFFHAND_OVER_GUARD =
            TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "offhand_over_guard"));

    private CombatWeapons() {
    }

    public static boolean isComboWeapon(ItemStack stack) {
        return !stack.isEmpty() && stack.is(COMBO_WEAPONS);
    }

    public static WeaponKind kind(ItemStack stack) {
        return stack.is(HEAVY_WEAPONS) ? WeaponKind.HEAVY : stack.is(LIGHT_WEAPONS) ? WeaponKind.LIGHT : WeaponKind.NORMAL;
    }

    /** The combo as this player's weapon plays it. The only way to read it for a hit, on both sides. */
    public static ComboTuning tuning(Player player) {
        return ServerConfig.combat(kind(player.getMainHandItem()));
    }

    /** With the new core, the strikes of this player's weapon. */
    public static MoveTable moves(Player player) {
        WeaponKind kind = kind(player.getMainHandItem());
        return MoveTable.of(kind, ServerConfig.combat(kind), GuardConfig.critical(kind).hit());
    }
}
