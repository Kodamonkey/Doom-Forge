package dev.doomforge.playtest;

import dev.doomforge.gear.GearItems;
import dev.doomforge.mobility.client.MobilityKeys;
import dev.doomforge.path.PlayerPath;
import dev.doomforge.path.core.KnownPlaces;
import dev.doomforge.progress.PlayerProgress;
import dev.doomforge.progress.ProgressAttachments;
import dev.doomforge.ruin.EmberTrapEntity;
import dev.doomforge.ruin.Fires;
import dev.doomforge.ruin.RuinRegistry;
import dev.doomforge.ruin.core.TrapClock.Phase;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Worlds saved by other versions, and what must still be there. Not part of the normal run: {@code -Pworld=folder} opens
 * a copy of the world. One of samples/worlds brings the record of what it had ({@link #sample}); any other folder is
 * taken for the world of the version that still needed another combat mod ({@link #open}).
 */
final class OldWorldScenes {
    private final Playtest t;
    private Vec3 from;

    OldWorldScenes(Playtest t) {
        this.t = t;
    }

    private static BlockPos chest(ServerPlayer p) {
        return p.blockPosition().east(6);
    }

    Scene open() {
        return new Scene("old-world-open").tags("mundo", "c0").asLoaded().at(0, () -> {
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

    // ---- The samples

    /**
     * What nobody may find more of than there was, either: it cannot come from nowhere. Not the tree: whoever had beaten
     * the last smith before he gave embers gets them on opening the world.
     */
    private static final List<String> NOTHING_NEW = List.of("inventory", "ender_chest", "seals");

    /**
     * All that the version that saved it says it had, as soon as it opens and again after leaving it: what is moved to a
     * new place the first time has to come out the same the second. And no guardian that fell is back in its place.
     */
    Scene sample(SampleWorld sample) {
        CompoundTag saved = sample.saved();
        Scene scene = new Scene("sample-" + sample.name()).tags("mundo", "c0").asLoaded().at(-10, () -> t.holdLook = false).until(0, "the land is there", 2400, t::loaded)
                .at(0, () -> compare("opened", saved)).at(1, () -> t.shot("opened"))
                .at(2, () -> t.film(t.player().position().add(7, 9, 9), t.player().position())).at(5, () -> t.shot("home")).at(6, () -> fires("home"))
                .at(12, () -> t.view(CameraType.FIRST_PERSON))
                .at(14, () -> notices(saved)).at(18, () -> compare("after looking for damage", saved))
                .at(20, t::leaveAndComeBack)
                .until(22, "inside again", 1200, () -> t.mc.player != null && t.mc.level != null)
                .until(24, "the land is there", 2400, t::loaded).at(24, () -> compare("opened twice", saved)).at(25, () -> t.shot("twice"));
        int tick = 40;
        for (Map.Entry<String, BlockPos> fallen : traps(saved)) {
            BlockPos trap = fallen.getValue();
            scene.at(tick, () -> t.travel(trap.getX() + 0.5, trap.getY() + 3, trap.getZ() + 0.5, GameType.SPECTATOR))
                    .until(tick + 2, "the land is there", 2400, t::loaded).at(tick + 2, () -> t.shot(fallen.getKey())).at(tick + 40, () -> {
                        Object phase = t.server(p -> p.serverLevel().getBlockEntity(trap) instanceof EmberTrapEntity it ? it.phase() : null);
                        t.check("nobody comes out of the " + fallen.getKey() + " again", phase == Phase.SPENT, phase + " at " + trap.toShortString());
                        fires(fallen.getKey());
                    });
            tick += 50;
        }
        return scene.at(tick, () -> t.check("the sample is as it was", sample.untouched(), sample.folder()));
    }

    /** Saved without saying whether they were lit or whose they were. */
    private void fires(String where) {
        int[] found = new int[2];
        t.server(p -> {
            BlockPos.betweenClosed(p.blockPosition().offset(-28, -16, -28), p.blockPosition().offset(28, 24, 28)).forEach(pos -> {
                BlockState state = p.serverLevel().getBlockState(pos);
                if (state.is(RuinRegistry.BRAZIER.get())) {
                    found[state.getValue(Fires.LIT) && !state.getValue(Fires.PLACED) ? 0 : 1]++;
                }
            });
            return null;
        });
        if (where.equals("bastion") || found[0] + found[1] > 0) { // Nobody else has them near.
            t.check("the braziers of the " + where + " still burn", found[0] > 0 && found[1] == 0, found[0] + " burn, " + found[1] + " do not");
        }
    }

    /** The traps of the guardians that had fallen, by the place they were in. */
    private static List<Map.Entry<String, BlockPos>> traps(CompoundTag saved) {
        CompoundTag cleared = saved.getCompound("map").getCompound("cleared");
        List<Map.Entry<String, BlockPos>> all = new ArrayList<>();
        for (String kind : cleared.getAllKeys()) {
            for (long trap : cleared.getLongArray(kind)) {
                all.add(Map.entry(kind, BlockPos.of(trap)));
            }
        }
        return all;
    }

    private void compare(String when, CompoundTag saved) {
        CompoundTag now = t.server(WorldRecord::take);
        for (String part : saved.getAllKeys()) {
            CompoundTag before = saved.getCompound(part);
            List<String> wrong = new ArrayList<>(WorldRecord.lost(before, now.getCompound(part)));
            if (NOTHING_NEW.contains(part)) {
                WorldRecord.lost(now.getCompound(part), before).forEach(more -> wrong.add("not saved: " + more));
            }
            t.check(when + ": " + part, wrong.isEmpty(), wrong.isEmpty() ? before : wrong);
        }
    }

    /** That the comparison is not blind: with something taken away or changed for a moment, it says so. */
    private void notices(CompoundTag saved) {
        Set<String> seen = t.server(p -> {
            PlayerProgress progress = ProgressAttachments.of(p);
            PlayerPath path = PlayerPath.of(p);
            ItemStack chest = p.getItemBySlot(EquipmentSlot.CHEST).copy();
            ItemStack worn = chest.copy();
            worn.setDamageValue(chest.getDamageValue() + 1);
            p.getInventory().armor.set(EquipmentSlot.CHEST.getIndex(), worn);
            p.setData(ProgressAttachments.PROGRESS, new PlayerProgress());
            p.setData(PlayerPath.DATA, path.with(KnownPlaces.NONE));
            CompoundTag damaged = WorldRecord.take(p);
            p.getInventory().armor.set(EquipmentSlot.CHEST.getIndex(), chest);
            p.setData(ProgressAttachments.PROGRESS, progress);
            p.setData(PlayerPath.DATA, path);
            return saved.getAllKeys().stream().filter(part -> !WorldRecord.lost(saved.getCompound(part),
                    damaged.getCompound(part)).isEmpty()).collect(Collectors.toCollection(TreeSet::new));
        });
        Set<String> expected = new TreeSet<>(Set.of("inventory", "tree", "forges", "map"));
        if (!saved.getCompound("seals").getList("seals", Tag.TAG_STRING).isEmpty()) {
            expected.add("seals");
        }
        t.check("damage in each part is noticed, and only there", seen.equals(expected), seen);
    }

    private ItemStack item(int slot) {
        return t.server(p -> p.getInventory().getItem(slot).copy());
    }
}
