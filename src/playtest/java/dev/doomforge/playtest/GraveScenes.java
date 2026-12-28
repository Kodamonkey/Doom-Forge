package dev.doomforge.playtest;

import dev.doomforge.config.ClientConfig;
import dev.doomforge.config.MapConfig;
import dev.doomforge.grave.Grave;
import dev.doomforge.grave.GraveRule;
import dev.doomforge.grave.GraveRules;
import dev.doomforge.grave.GraveSpot;
import dev.doomforge.grave.Graves;
import dev.doomforge.grave.client.MapKeys;
import dev.doomforge.grave.client.MapMarks;
import dev.doomforge.grave.core.Experience;
import dev.doomforge.grave.core.MapCorner;
import dev.doomforge.grave.core.MapMode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import javax.annotation.Nullable;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;

/** The tombstone and the map. */
final class GraveScenes {
    /** Far enough from the starting point that coming back to life does not pick the tombstone up. */
    private static final int AWAY = 30;
    private static boolean ruled;
    private final Playtest t;
    private Vec3 fell;
    private ServerBossEvent bar;
    /** The ground as it was before the landscape. */
    private final Map<BlockPos, BlockState> ground = new HashMap<>();

    GraveScenes(Playtest t) {
        this.t = t;
    }

    List<Scene> all() {
        return Scene.tagged("mundo", "c0", List.of(gear(), craftingTable(), twice(), full(), lava(), voids(), air(), look(), beam(), nether(), keep(), rule(), missingMod(),
                modes(), corners(), cave()));
    }

    // The tombstone.

    private void go(double dx, double dy, double dz) {
        t.server(p -> {
            p.teleportTo(p.serverLevel(), t.x + dx, t.y + dy, t.z + dz, 0, 0);
            return null;
        });
    }

    /** Earlier scenes may leave some: wearing netherite is an advancement worth a hundred points. */
    private void noExperience() {
        t.server(p -> {
            p.setExperienceLevels(0);
            p.setExperiencePoints(0);
            p.totalExperience = 0;
            return null;
        });
    }

    private void die() {
        t.server(p -> {
            fell = p.position();
            p.kill();
            return null;
        });
    }

    private void comeBack() {
        t.player().respawn();
        t.mc.gui.getChat().clearMessages(true);
    }

    /** Dies at {@code tick} and is back and settled 14 ticks later. */
    private Scene dying(Scene scene, int tick) {
        return scene.at(tick, this::die).at(tick + 6, this::comeBack).at(tick + 12, () -> t.mc.setScreen(null));
    }

    private List<Grave> graves() {
        return t.server(p -> List.copyOf(Graves.of(p).all()));
    }

    private int lying() {
        return t.server(p -> p.serverLevel().getEntities((Entity) null,
                new AABB(BlockPos.containing(t.x, t.y, t.z)).inflate(80),
                e -> e instanceof ItemEntity || e instanceof ExperienceOrb).size());
    }

    private int carried(Item item) {
        return t.server(p -> p.getInventory().countItem(item));
    }

    private boolean at(int slot, Item item, int count) {
        return t.server(p -> p.getInventory().getItem(slot).is(item) && p.getInventory().getItem(slot).getCount() == count);
    }

    private static Holder<Enchantment> enchantment(ServerPlayer p, ResourceKey<Enchantment> key) {
        return p.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(key);
    }

    private Scene gear() {
        Scene scene = new Scene("grave-gear").at(-8, () -> {
            go(0, 0, AWAY);
            noExperience();
            t.server(p -> {
                Inventory pack = p.getInventory();
                ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
                sword.enchant(enchantment(p, Enchantments.SHARPNESS), 3);
                pack.setItem(0, sword);
                pack.setItem(5, new ItemStack(Items.BREAD, 7));
                pack.setItem(20, new ItemStack(Items.ENDER_PEARL, 16));
                ItemStack cursed = new ItemStack(Items.IRON_AXE);
                cursed.enchant(enchantment(p, Enchantments.VANISHING_CURSE), 1);
                pack.setItem(21, cursed);
                p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                p.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
                p.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
                p.inventoryMenu.setCarried(new ItemStack(Items.GOLD_INGOT, 5));
                p.inventoryMenu.getCraftSlots().setItem(0, new ItemStack(Items.OAK_LOG, 3));
                p.giveExperiencePoints(1234);
                return null;
            });
        });
        return dying(scene, 0).at(2, () -> {
            List<Grave> graves = graves();
            t.check("one tombstone where they fell", graves.size() == 1
                    && graves.get(0).spot().at().distanceTo(fell) < 0.8, graves.size());
            t.check("nothing on the ground", lying() == 0, lying());
        }).at(16, () -> {
            t.check("back with empty hands", t.server(p -> p.getInventory().isEmpty() && p.experienceLevel == 0
                    && p.experienceProgress == 0), "");
            t.check("the client knows where it is", Graves.of(t.player()).all().size() == 1, "");
            go(-6, 0, AWAY - 5);
        }).at(20, () -> t.check("not picked up from afar", graves().size() == 1, "")).shots(t, 22)
                .at(24, () -> go(0, 0, AWAY - 1.6)).shots(t, 25).at(27, () -> {
                    t.check("the sword is in its slot, as sharp as before", t.server(p -> p.getInventory().getItem(0)
                            .getEnchantmentLevel(enchantment(p, Enchantments.SHARPNESS)) == 3), "");
                    t.check("so are the bread and the pearls", at(5, Items.BREAD, 7) && at(20, Items.ENDER_PEARL, 16), "");
                    t.check("the armor is on", t.server(p -> p.getItemBySlot(EquipmentSlot.HEAD).is(Items.IRON_HELMET)
                            && p.getItemBySlot(EquipmentSlot.CHEST).is(Items.IRON_CHESTPLATE)
                            && p.getItemBySlot(EquipmentSlot.LEGS).isEmpty()
                            && p.getItemBySlot(EquipmentSlot.FEET).is(Items.IRON_BOOTS)
                            && p.getOffhandItem().is(Items.SHIELD) && p.getArmorValue() > 0), "");
                    t.check("what was on the cursor and being crafted came too", carried(Items.GOLD_INGOT) == 5
                            && carried(Items.OAK_LOG) == 3, carried(Items.GOLD_INGOT) + " " + carried(Items.OAK_LOG));
                    t.check("the cursed axe vanished", carried(Items.IRON_AXE) == 0, carried(Items.IRON_AXE));
                    int points = t.server(p -> p.totalExperience);
                    long exact = t.server(p -> Experience.total(p.experienceLevel, p.experienceProgress));
                    t.check("all the experience", points == 1234 && exact == 1234, points + " " + exact);
                    t.check("the tombstone is gone, on both sides", graves().isEmpty()
                            && Graves.of(t.player()).all().isEmpty() && lying() == 0, graves().size());
                }).shots(t, 28).at(30, () -> { });
    }

    /** Dies with something on a crafting table, beside a sculk catalyst that takes its share of the experience. */
    private Scene craftingTable() {
        Scene scene = new Scene("grave-table").at(-8, () -> {
            go(0, 0, AWAY);
            noExperience();
            t.server(p -> p.serverLevel().setBlockAndUpdate(pos(3, 0, AWAY), Blocks.SCULK_CATALYST.defaultBlockState()));
        }).at(-1, () -> t.server(p -> {
            p.giveExperiencePoints(1234);
            p.openMenu(new SimpleMenuProvider((id, pack, who) -> new CraftingMenu(id, pack,
                    ContainerLevelAccess.create(p.level(), p.blockPosition())), Component.empty()));
            p.containerMenu.getSlot(1).set(new ItemStack(Items.DIAMOND, 9));
            p.containerMenu.setCarried(new ItemStack(Items.EMERALD, 2));
            fell = p.position();
            p.kill();
            return null;
        }));
        return scene.at(6, this::comeBack).at(12, () -> t.mc.setScreen(null)).at(13, () -> {
            t.check("nothing on the ground", lying() == 0, lying());
            go(0, 0, AWAY);
        }).at(17, () -> {
            t.check("what was on the table came back", carried(Items.DIAMOND) == 9 && carried(Items.EMERALD) == 2,
                    carried(Items.DIAMOND) + " " + carried(Items.EMERALD));
            int points = t.server(p -> p.totalExperience);
            t.check("less what the catalyst took", points == 1134, points);
            fill(pos(-6, 0, AWAY - 6), pos(8, 0, AWAY + 6), Blocks.AIR);
            fill(pos(-6, -1, AWAY - 6), pos(8, -1, AWAY + 6), Blocks.GRASS_BLOCK);
        });
    }

    private Scene twice() {
        Scene scene = new Scene("grave-twice").at(-8, () -> {
            go(0, 0, AWAY);
            t.give(0, new ItemStack(Items.IRON_SWORD));
        });
        dying(scene, 0).at(14, () -> {
            go(8, 0, AWAY);
            t.give(0, new ItemStack(Items.STONE_SWORD));
            t.give(1, new ItemStack(Items.APPLE, 4));
        });
        return dying(scene, 18).at(32, () -> {
            t.check("dying again leaves a second one and keeps the first", graves().size() == 2, graves().size());
            go(4, 0, AWAY - 7);
        }).shots(t, 36).at(38, () -> go(8, 0, AWAY)).at(40, () -> t.check("the newer one first",
                at(0, Items.STONE_SWORD, 1) && at(1, Items.APPLE, 4) && graves().size() == 1, graves().size()))
                .at(41, () -> go(0, 0, AWAY)).at(44, () -> {
                    t.check("the older one takes its slot and moves what was there", at(0, Items.IRON_SWORD, 1)
                            && carried(Items.STONE_SWORD) == 1 && at(1, Items.APPLE, 4), "");
                    t.check("none left", graves().isEmpty(), graves().size());
                });
    }

    private Scene full() {
        Scene scene = new Scene("grave-full").at(-8, () -> {
            go(0, 0, AWAY);
            t.give(0, new ItemStack(Items.IRON_SWORD));
            t.give(12, new ItemStack(Items.BREAD, 9));
            t.server(p -> {
                p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                return null;
            });
        });
        return dying(scene, 0).at(14, () -> {
            IntStream.range(0, 36).forEach(i -> t.give(i, new ItemStack(Items.COBBLESTONE, 64)));
            go(0, 0, AWAY);
        }).at(18, () -> {
            t.check("a full pack loses nothing", carried(Items.COBBLESTONE) == 36 * 64 && lying() == 0,
                    carried(Items.COBBLESTONE) + " " + lying());
            t.check("the helmet had room", t.server(p -> p.getItemBySlot(EquipmentSlot.HEAD).is(Items.IRON_HELMET)), "");
            t.check("the rest waits in the tombstone", graves().size() == 1 && carried(Items.IRON_SWORD) == 0, "");
        }).shots(t, 19).at(22, () -> t.give(30, ItemStack.EMPTY)).at(36, () -> {
            t.check("with one free slot the sword comes first", at(0, Items.IRON_SWORD, 1)
                    && carried(Items.COBBLESTONE) == 35 * 64 && carried(Items.BREAD) == 0, "");
            t.give(31, ItemStack.EMPTY);
        }).at(50, () -> t.check("and then the bread", carried(Items.BREAD) == 9 && graves().isEmpty() && lying() == 0,
                carried(Items.BREAD))).at(52, () -> { });
    }

    private BlockPos pos(int dx, int dy, int dz) {
        return BlockPos.containing(t.x + dx, t.y + dy, t.z + dz);
    }

    private void fill(BlockPos from, BlockPos to, Block block) {
        t.server(p -> {
            BlockPos.betweenClosed(from, to)
                    .forEach(b -> p.serverLevel().setBlock(b, block.defaultBlockState(), Block.UPDATE_CLIENTS));
            return null;
        });
    }

    private Scene lava() {
        Scene scene = new Scene("grave-lava").at(-10, () -> {
            // Walls first: the ground here is four blocks thick.
            fill(pos(-3, -2, AWAY - 3), pos(3, -1, AWAY + 3), Blocks.STONE);
            fill(pos(-2, -1, AWAY - 2), pos(2, -1, AWAY + 2), Blocks.LAVA);
            go(0, 0, AWAY - 4);
        }).at(-4, () -> {
            t.give(0, new ItemStack(Items.IRON_SWORD));
            go(0, -0.6, AWAY);
        });
        return dying(scene, 2).at(16, () -> {
            Vec3 at = graves().get(0).spot().at();
            BlockPos bank = pos(0, 0, AWAY - 4);
            t.check("on the bank, not in the lava", at.distanceTo(bank.getBottomCenter()) < 0.8, at + " " + bank);
            go(-4, 0, AWAY - 8);
        }).shots(t, 20).at(22, () -> go(0, 0, AWAY - 4)).at(25, () -> {
            t.check("and there it is picked up", at(0, Items.IRON_SWORD, 1), "");
            fill(pos(-3, -1, AWAY - 3), pos(3, -1, AWAY + 3), Blocks.GRASS_BLOCK);
        });
    }

    private Scene voids() {
        Scene scene = new Scene("grave-void").at(-8, () -> {
            go(3, 0, AWAY);
            t.give(0, new ItemStack(Items.IRON_SWORD));
        }).at(0, () -> go(3, -40, AWAY)).at(1, () -> t.check("below the world", t.server(p -> p.getY()
                < p.level().getMinBuildHeight()), ""));
        return dying(scene, 2).at(16, () -> {
            Vec3 at = graves().get(0).spot().at();
            t.check("on the last ground they stood on", at.distanceTo(pos(3, 0, AWAY).getBottomCenter()) < 0.8, at);
        });
    }

    private Scene air() {
        Scene scene = new Scene("grave-air").at(-8, () -> {
            t.server(p -> {
                p.setNoGravity(true);
                return null;
            });
            t.player().setNoGravity(true);
            go(0, 5, AWAY);
            t.give(0, new ItemStack(Items.IRON_SWORD));
        });
        return dying(scene, 0).at(14, () -> {
            GraveSpot spot = graves().get(0).spot();
            t.check("it hangs where they fell", spot.floating() && Math.abs(spot.at().y - t.y - 5) < 0.5, spot);
            go(2, 0, AWAY - 6);
            t.pitch = -25;
        }).shots(t, 18, 34).at(36, () -> { });
    }

    /** Close, from every side, by day, in the dark and beside a wall. */
    private Scene look() {
        Scene scene = new Scene("grave-look").at(-8, () -> {
            fill(pos(-4, 0, AWAY + 2), pos(-1, 3, AWAY + 2), Blocks.STONE_BRICKS);
            go(0, 0, AWAY);
            t.give(0, new ItemStack(Items.IRON_SWORD));
        });
        dying(scene, 0).at(14, () -> stand(0, -2.6, 0)).shots(t, 17).at(18, () -> stand(-2.6, 0, -90)).shots(t, 21)
                .at(22, () -> stand(1.9, -1.9, 45)).shots(t, 25).at(26, () -> stand(2.6, 1.2, 115)).shots(t, 29)
                .at(30, () -> time(18000)).at(31, () -> stand(-0.8, -2.8, -15)).shots(t, 38)
                .at(40, () -> stand(-5, -14, -20)).shots(t, 44);
        return scene.at(46, () -> fill(pos(-4, 0, AWAY + 2), pos(-1, 3, AWAY + 2), Blocks.AIR));
    }

    private void time(int time) {
        t.server(p -> {
            p.serverLevel().setDayTime(time);
            return null;
        });
    }

    /** Beside the tombstone, looking at it. */
    private void stand(double dx, double dz, float yaw) {
        t.holdLook = false;
        t.server(p -> {
            p.teleportTo(p.serverLevel(), fell.x + dx, fell.y, fell.z + dz, yaw, dz < -10 ? 0 : 25);
            return null;
        });
    }

    private Scene beam() {
        Scene scene = new Scene("grave-beam").at(-8, () -> {
            go(0, 0, 150);
            t.give(0, new ItemStack(Items.IRON_SWORD));
        });
        return dying(scene, 10).at(26, () -> t.pitch = -10).shots(t, 40).at(42, () -> time(18000)).shots(t, 68)
                .at(70, () -> {
                    time(6000);
                    go(0, 0, 110);
                }).shots(t, 95).at(97, () -> t.check("the map has it at its edge", MapConfig.mode() == MapMode.NORMAL, ""));
    }

    private Scene nether() {
        Scene scene = new Scene("grave-nether").at(-8, () -> t.server(p -> {
            ServerLevel nether = p.server.getLevel(Level.NETHER);
            BlockPos floor = new BlockPos(0, 70, 0);
            BlockPos.betweenClosed(floor.offset(-3, 1, -3), floor.offset(3, 5, 3))
                    .forEach(b -> nether.setBlock(b, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS));
            BlockPos.betweenClosed(floor.offset(-3, 0, -3), floor.offset(3, 0, 3))
                    .forEach(b -> nether.setBlock(b, Blocks.NETHERRACK.defaultBlockState(), Block.UPDATE_CLIENTS));
            p.getInventory().setItem(0, new ItemStack(Items.IRON_SWORD));
            p.teleportTo(nether, 0.5, 71, 0.5, 0, 0);
            return null;
        })).shots(t, 25).at(26, () -> t.check("in the Nether", t.server(p -> p.level().dimension() == Level.NETHER), ""));
        return dying(scene, 30).at(56, () -> {
            t.check("the tombstone stayed there", graves().get(0).spot().dimension() == Level.NETHER
                    && t.server(p -> p.level().dimension() == Level.OVERWORLD), graves().get(0).spot());
            t.check("and the client knows", Graves.of(t.player()).all().size() == 1, "");
        }).shots(t, 57).at(58, () -> t.server(p -> {
            p.teleportTo(p.server.getLevel(Level.NETHER), 0.5, 71, 0.5, 0, 0);
            return null;
        })).shots(t, 88).at(90, () -> t.check("picked up there", at(0, Items.IRON_SWORD, 1) && graves().isEmpty(), ""));
    }

    private Scene keep() {
        Scene scene = new Scene("grave-keep").at(-8, () -> {
            keepInventory(true);
            noExperience();
            go(0, 0, AWAY);
            t.give(0, new ItemStack(Items.IRON_SWORD));
            t.server(p -> {
                p.giveExperiencePoints(500);
                return null;
            });
        });
        return dying(scene, 0).at(16, () -> {
            t.check("keepInventory leaves no tombstone", graves().isEmpty() && at(0, Items.IRON_SWORD, 1)
                    && t.server(p -> p.totalExperience) == 500, graves().size());
            keepInventory(false);
        });
    }

    private void keepInventory(boolean on) {
        t.server(p -> {
            p.serverLevel().getGameRules().getRule(GameRules.RULE_KEEPINVENTORY).set(on, p.getServer());
            return null;
        });
    }

    /** What a boss room and a rival do with it. */
    private Scene rule() {
        Scene scene = new Scene("grave-rule").at(-8, () -> {
            ruled = true;
            GraveRules.register(new GraveRule() {
                @Nullable
                @Override
                public GraveSpot place(ServerPlayer dead, DamageSource cause, GraveSpot proposed) {
                    return ruled ? new GraveSpot(proposed.dimension(), proposed.at().add(-10, 0, 0), false) : null;
                }

                @Nullable
                @Override
                public Component waiting(ServerPlayer dead, DamageSource cause) {
                    return ruled ? Component.literal("Oren") : null;
                }
            });
            t.mc.gui.getChat().clearMessages(true);
            go(0, 0, AWAY);
            t.give(0, new ItemStack(Items.IRON_SWORD));
        });
        return dying(scene, 0).at(14, () -> {
            ruled = false;
            Vec3 at = graves().get(0).spot().at();
            t.check("a place may move it to its edge", Math.abs(at.x - fell.x + 10) < 1, at);
            t.server(p -> {
                GraveSpot spot = Graves.of(p).all().get(0).spot();
                Graves.move(p, s -> true, new GraveSpot(spot.dimension(), spot.at().add(0, 0, 5), false));
                return null;
            });
        }).shots(t, 16).at(17, () -> {
            double moved = Graves.of(t.player()).all().get(0).spot().at().z - graves().get(0).spot().at().z;
            t.check("and move it later, on both sides", moved == 0 && Math.abs(graves().get(0).spot().at().z - fell.z - 5) < 1,
                    graves().get(0).spot());
        });
    }

    /** The world is saved and opened again without the mod that one of the things came from. */
    private Scene missingMod() {
        Scene scene = new Scene("grave-missing-mod").at(-8, () -> {
            go(0, 0, AWAY);
            t.give(0, new ItemStack(Items.IRON_SWORD));
            t.give(1, new ItemStack(Items.APPLE, 3));
        });
        return dying(scene, 0).at(14, () -> {
            CompoundTag disk = save();
            ListTag things = things(disk);
            t.check("both are on disk", things.size() == 2, things);
            things.getCompound(1).getCompound("item").putString("id", "gone_mod:relic");
            load(disk);
            t.check("one bad thing does not take the tombstone", graves().size() == 1, "");
            go(0, 0, AWAY);
        }).at(18, () -> {
            t.check("the rest comes back", at(0, Items.IRON_SWORD, 1), "");
            t.check("the stone is gone for its owner", Graves.of(t.player()).all().isEmpty(), "");
            CompoundTag disk = save();
            ListTag things = things(disk);
            t.check("what cannot be read is still on disk as it was", things.size() == 1
                    && things.getCompound(0).getCompound("item").getString("id").equals("gone_mod:relic")
                    && things.getCompound(0).getCompound("item").getInt("count") == 3, things);
            things.getCompound(0).getCompound("item").putString("id", "minecraft:apple");
            load(disk);
        }).at(22, () -> t.check("and comes back with its mod", carried(Items.APPLE) == 3 && graves().isEmpty(),
                carried(Items.APPLE)));
    }

    private CompoundTag save() {
        return t.server(p -> p.saveWithoutId(new CompoundTag()));
    }

    private void load(CompoundTag tag) {
        t.server(p -> {
            p.load(tag);
            p.syncData(Graves.DATA);
            return null;
        });
    }

    private static ListTag things(CompoundTag player) {
        return player.getCompound("neoforge:attachments").getCompound("doomforge:graves")
                .getList("graves", Tag.TAG_COMPOUND).getCompound(0).getList("items", Tag.TAG_COMPOUND);
    }

    // The map.

    /** Something to see in a flat world: a hill, a lake, sand, a wood, a road and snow. */
    private void landscape() {
        t.server(p -> {
            ServerLevel level = p.serverLevel();
            BlockPos o = BlockPos.containing(t.x, t.y - 1, t.z);
            BlockPos.betweenClosed(o.offset(-56, -3, -56), o.offset(56, 13, 56))
                    .forEach(b -> ground.put(b.immutable(), level.getBlockState(b)));
            for (int x = -56; x <= 56; x++) {
                for (int z = -56; z <= 56; z++) {
                    double hill = 9 - Math.hypot(x + 26, z + 22) * 0.55 + Math.sin(x * 0.5) + Math.cos(z * 0.4);
                    double lake = 15 + 3 * Math.sin(z * 0.3) - Math.hypot(x - 28, z + 14);
                    double sand = 20 + 3 * Math.sin(z * 0.3) - Math.hypot(x - 28, z + 14);
                    double wood = 16 - Math.hypot(x + 22, z - 30);
                    BlockPos top = o.offset(x, 0, z);
                    if (hill > 0) {
                        for (int y = 1; y <= hill; y++) {
                            level.setBlock(top.above(y), (hill > 7 ? Blocks.SNOW_BLOCK : y + 1 > hill && hill < 4
                                    ? Blocks.GRASS_BLOCK : Blocks.STONE).defaultBlockState(), Block.UPDATE_CLIENTS);
                        }
                    } else if (lake > 0) {
                        for (int y = 0; y > -Math.min(3, lake / 2); y--) {
                            level.setBlock(top.above(y), Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS);
                        }
                    } else if (sand > 0) {
                        level.setBlock(top, Blocks.SAND.defaultBlockState(), Block.UPDATE_CLIENTS);
                    } else if (wood > 0 && Math.floorMod(x * 7 + z * 13, 5) < 3) {
                        level.setBlock(top.above(5 + Math.floorMod(x * 3 + z, 3)), Blocks.OAK_LEAVES.defaultBlockState(),
                                Block.UPDATE_CLIENTS);
                    } else if (Math.abs(x - 3 - Math.sin(z * 0.12) * 5) < 1.5) {
                        level.setBlock(top, Blocks.DIRT_PATH.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
            }
            return null;
        });
    }

    /** The scenes that come next fight on this ground: whoever fought in the lake lost. */
    private void flatAgain() {
        t.server(p -> {
            ServerLevel level = p.serverLevel();
            ground.forEach((b, was) -> {
                if (level.getBlockState(b) != was) {
                    level.setBlock(b, was, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
            });
            t.check("the ground is as it was", ground.entrySet().stream().allMatch(e -> level.getBlockState(e.getKey()) == e.getValue()), ground.size());
            ground.clear();
            return null;
        });
    }

    private void marks(boolean on) {
        ResourceKey<Level> here = t.mc.level.dimension();
        MapMarks.set("playtest", !on ? List.of() : List.of(
                new MapMarks.Mark(MapMarks.Kind.FORGE, here, t.x + 20, t.y, t.z + 24),
                new MapMarks.Mark(MapMarks.Kind.FORGE, here, t.x + 400, t.y, t.z - 60),
                new MapMarks.Mark(MapMarks.Kind.RIVAL, here, t.x - 300, t.y, t.z + 240),
                new MapMarks.Mark(MapMarks.Kind.SPARK, here, t.x + 5, t.y, t.z - 900),
                new MapMarks.Mark(MapMarks.Kind.STRUCTURE, here, t.x - 34, t.y + 20, t.z - 12),
                new MapMarks.Mark(MapMarks.Kind.TOMBSTONE, here, t.x + 24, t.y - 20, t.z - 30),
                new MapMarks.Mark(MapMarks.Kind.TOMBSTONE, Level.NETHER, t.x, t.y, t.z)));
    }

    private Scene modes() {
        // Far ground is read again every twelve seconds, so the new landscape takes that long to be on the map.
        return new Scene("map-modes").at(-11, this::landscape).at(-2, () -> marks(true)).at(0, () -> {
            MapConfig.setMode(MapMode.NORMAL);
            t.pitch = 20;
        }).shots(t, 250).at(252, () -> t.tap(MapKeys.MAP)).at(254, () -> t.check("the key makes it big",
                MapConfig.mode() == MapMode.BIG, MapConfig.mode())).shots(t, 280).at(282, () -> t.tap(MapKeys.MAP))
                .at(284, () -> t.check("then off", MapConfig.mode() == MapMode.OFF, MapConfig.mode())).shots(t, 285)
                .at(286, () -> t.tap(MapKeys.MAP)).at(288, () -> t.check("and normal again",
                        MapConfig.mode() == MapMode.NORMAL, MapConfig.mode()))
                .at(289, () -> go(-44, 0, 6)).shots(t, 300)
                .at(301, () -> t.server(p -> { // Digging shows at once.
                    BlockPos o = p.blockPosition();
                    BlockPos.betweenClosed(o.offset(-6, -1, 4), o.offset(6, -1, 12)).forEach(b -> p.serverLevel()
                            .setBlock(b, Blocks.GOLD_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS));
                    return null;
                })).shots(t, 326).at(328, () -> { });
    }

    /** With everything Minecraft puts at the top of the screen, on a normal and on a small one. */
    private Scene corners() {
        return new Scene("map-corners").at(-4, () -> {
            marks(true);
            t.server(p -> {
                bar = new ServerBossEvent(Component.literal("Oren, el Juramentado"), BossEvent.BossBarColor.RED,
                        BossEvent.BossBarOverlay.NOTCHED_10);
                bar.addPlayer(p);
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 2000));
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 2000));
                return null;
            });
        }).shots(t, 16).at(18, () -> t.server(p -> p.addEffect(new MobEffectInstance(MobEffects.POISON, 100))))
                .shots(t, 36).at(38, () -> MapConfig.setMode(MapMode.BIG)).shots(t, 60).at(62, () -> window(640, 480))
                .shots(t, 66).at(68, () -> MapConfig.setMode(MapMode.NORMAL)).shots(t, 72).at(74, () -> {
                    window(854, 480);
                    corner(MapCorner.TOP_LEFT);
                }).shots(t, 80).at(82, () -> corner(MapCorner.BOTTOM_LEFT)).shots(t, 86)
                .at(88, () -> corner(MapCorner.BOTTOM_RIGHT)).shots(t, 92).at(94, () -> {
                    corner(MapCorner.TOP_RIGHT);
                    marks(false);
                    t.server(p -> {
                        bar.removeAllPlayers();
                        return null;
                    });
                }).at(96, () -> { });
    }

    private void corner(MapCorner corner) {
        ModConfigSpec.EnumValue<MapCorner> value = ClientConfig.SPEC.getValues().get("map.corner");
        value.set(corner);
        value.save(); // Or the file, read again after the last change of mode, would undo it.
    }

    private void window(int width, int height) {
        t.mc.getWindow().setWindowed(width, height);
    }

    private Scene cave() {
        BlockPos[] room = new BlockPos[2];
        return new Scene("map-cave").at(-8, () -> {
            room[0] = pos(-5, -1, AWAY - 5);
            room[1] = pos(5, 9, AWAY + 5);
            fill(room[0], room[1], Blocks.STONE);
            fill(pos(-3, 0, AWAY - 3), pos(3, 3, AWAY + 3), Blocks.AIR);
            t.server(p -> p.serverLevel().setBlockAndUpdate(pos(2, 0, AWAY + 2), Blocks.TORCH.defaultBlockState()));
            marks(true);
            go(0, 0, AWAY);
        }).shots(t, 30).at(32, () -> go(0, 0, 10)).shots(t, 50).at(52, () -> {
            marks(false);
            fill(room[0].above(), room[1], Blocks.AIR);
            t.view(CameraType.FIRST_PERSON);
            flatAgain();
        });
    }
}
