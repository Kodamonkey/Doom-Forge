package dev.doomforge.playtest;

import dev.doomforge.gear.GearItems;
import dev.doomforge.mobility.client.MobilityKeys;
import dev.doomforge.sorcery.SorceryAttachments;
import dev.doomforge.sorcery.core.SorceryState;
import dev.doomforge.sorcery.core.Vec;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A world saved while Epic Fight was installed, and what must still be there once it is not.
 * Neither scene belongs to the normal run: {@code -Pscenes=old-world-make} leaves the world in the playtest's
 * saves folder, and {@code -Pworld=folder} opens a copy of it.
 */
final class OldWorldScenes {
    static final String MAKE = "old-world-make";
    private final Playtest t;
    private Vec3 from;

    OldWorldScenes(Playtest t) {
        this.t = t;
    }

    Scene make() {
        return new Scene(MAKE).at(0, () -> {
            boolean all = t.server(p -> List.of("iron_greatsword", "skillbook", "iron_spear", "iron_longsword", "iron_dagger")
                    .stream().allMatch(name -> epicFight(name) != Items.AIR));
            t.check("Epic Fight's items exist", all, "");
            t.server(p -> {
                fill(p);
                return p.server.saveEverything(true, true, true);
            });
        }).at(20, () -> { });
    }

    private static Item epicFight(String name) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("epicfight", name));
    }

    private static BlockPos chest(ServerPlayer p) {
        return p.blockPosition().east(6);
    }

    private static void fill(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        sword.set(DataComponents.CUSTOM_NAME, Component.literal("Vieja"));
        sword.enchant(level.registryAccess().registryOrThrow(Registries.ENCHANTMENT)
                .getHolderOrThrow(Enchantments.SHARPNESS), 2);
        ItemStack box = new ItemStack(Items.SHULKER_BOX);
        box.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(
                List.of(new ItemStack(Items.DIAMOND, 3), new ItemStack(epicFight("iron_spear")))));
        p.getInventory().setItem(0, sword);
        p.getInventory().setItem(1, new ItemStack(epicFight("iron_greatsword")));
        p.getInventory().setItem(2, new ItemStack(epicFight("skillbook")));
        p.getInventory().setItem(3, new ItemStack(GearItems.VESPERITE_SWORD.get()));
        p.getInventory().setItem(4, box);
        p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));

        level.setBlockAndUpdate(chest(p), Blocks.CHEST.defaultBlockState());
        Container chest = (Container) level.getBlockEntity(chest(p));
        chest.setItem(0, new ItemStack(Items.DIAMOND_SWORD));
        chest.setItem(1, new ItemStack(epicFight("iron_longsword")));
        chest.setItem(2, new ItemStack(Items.BREAD, 5));
        level.setBlockAndUpdate(chest(p).south(), Blocks.GOLD_BLOCK.defaultBlockState());

        Husk husk = EntityType.HUSK.create(level);
        husk.setNoAi(true);
        husk.setPersistenceRequired();
        husk.setCustomName(Component.literal("Viejo"));
        husk.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(epicFight("iron_dagger")));
        husk.moveTo(p.getX(), p.getY(), p.getZ() - 4, 0, 0);
        level.addFreshEntity(husk);

        p.addEffect(new MobEffectInstance(BuiltInRegistries.MOB_EFFECT
                .getHolder(ResourceLocation.fromNamespaceAndPath("epicfight", "stun_immunity")).orElseThrow(), 12000));
        p.setData(SorceryAttachments.STATE, new SorceryState(40, 0, null, 0, Vec.ZERO));
    }

    Scene open() {
        return new Scene("old-world-open").asLoaded().at(0, () -> {
            ItemStack sword = item(0);
            int sharpness = t.server(p -> sword.getEnchantmentLevel(p.registryAccess()
                    .registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.SHARPNESS)));
            t.check("the named and enchanted sword is there", sword.is(Items.IRON_SWORD)
                    && sword.getHoverName().getString().equals("Vieja") && sharpness == 2, sword + " " + sharpness);
            t.check("so is the vesperite one", item(3).is(GearItems.VESPERITE_SWORD.get()), item(3));
            int diamonds = item(4).getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).stream()
                    .filter(s -> s.is(Items.DIAMOND)).mapToInt(ItemStack::getCount).sum();
            t.check("the shulker box keeps its diamonds", item(4).is(Items.SHULKER_BOX) && diamonds == 3,
                    item(4) + " " + diamonds);
            ItemStack chestplate = t.server(p -> p.getItemBySlot(EquipmentSlot.CHEST).copy());
            t.check("the armor is still on", chestplate.is(Items.IRON_CHESTPLATE), chestplate);
            String chest = t.server(p -> p.serverLevel().getBlockEntity(chest(p)) instanceof Container c
                    ? c.countItem(Items.DIAMOND_SWORD) + " " + c.countItem(Items.BREAD) : "no chest");
            t.check("the chest keeps the sword and the bread", chest.equals("1 5"), chest);
            t.check("the gold block is there", t.server(p -> p.serverLevel().getBlockState(chest(p).south())
                    .is(Blocks.GOLD_BLOCK)), "");
            int husks = t.server(p -> p.serverLevel().getEntitiesOfClass(Husk.class,
                    new AABB(p.blockPosition()).inflate(8), h -> h.isAlive() && h.hasCustomName()
                            && h.getCustomName().getString().equals("Viejo")).size());
            t.check("the husk is alive", husks == 1, husks);
            t.check("the essence was kept, not refilled", t.essence() >= 40 && t.essence() < 90, t.essence());
            t.check("what is left in slots 1 and 2", true, item(1) + ", " + item(2));
        }).at(2, () -> {
            from = t.player().position();
            t.tap(MobilityKeys.DASH);
        }).shots(t, 1, 6).at(16, () -> {
            double gone = t.player().position().subtract(from).horizontalDistance();
            t.check("the dash works", gone > 2.5, gone);
        });
    }

    private ItemStack item(int slot) {
        return t.server(p -> p.getInventory().getItem(slot).copy());
    }
}
