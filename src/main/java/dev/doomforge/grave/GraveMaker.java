package dev.doomforge.grave;

import dev.doomforge.config.GraveConfig;
import dev.doomforge.grave.core.Experience;
import dev.doomforge.grave.core.GravePlace;
import dev.doomforge.grave.core.PackPlan;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;

/**
 * Turns a death into a tombstone. Minecraft drops the things as always and they are caught on their way out,
 * after every other mod had its say, so nothing is taken twice.
 */
final class GraveMaker {
    /** Which slot everything was in when they died. Lives from the death to its drops, in the same tick. */
    private static final Map<UUID, ItemStack[]> SLOTS = new HashMap<>();
    /** What comes out of the cursor and the crafting grid right now, and whose it is. */
    @Nullable
    private static Player emptying;
    private static final List<ItemStack> LOOSE = new ArrayList<>();

    private GraveMaker() {
    }

    /** With keepInventory nothing is lost, and in hardcore nobody comes back for it. */
    private static boolean leavesGrave(ServerPlayer player) {
        return GraveConfig.enabled() && !player.level().getLevelData().isHardcore()
                && !player.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY);
    }

    /** Only looks: another mod may still call the death off. */
    static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && leavesGrave(player)) {
            ItemStack[] slots = new ItemStack[PackPlan.SLOTS];
            for (int i = 0; i < slots.length; i++) {
                slots[i] = player.getInventory().getItem(i);
            }
            SLOTS.put(player.getUUID(), slots);
        }
    }

    /** The tombstone keeps it all; Minecraft would give back a part. */
    static void onExperienceDrop(LivingExperienceDropEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && leavesGrave(player)) {
            event.setDroppedExperience(0);
        }
    }

    static void onToss(ItemTossEvent event) {
        if (event.getPlayer() == emptying) {
            LOOSE.add(event.getEntity().getItem().copy());
            event.setCanceled(true);
        }
    }

    /** Also called when another mod cancelled the drops: it took the things, but not the experience. */
    static void onDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        ItemStack[] slots = SLOTS.remove(player.getUUID());
        if (!leavesGrave(player)) {
            return;
        }
        List<GraveItem> items = new ArrayList<>();
        if (!event.isCanceled()) {
            for (ItemEntity drop : event.getDrops()) {
                if (!drop.getItem().isEmpty()) {
                    items.add(new GraveItem(slotOf(drop.getItem(), slots), drop.getItem().copy()));
                }
            }
        }
        for (ItemStack loose : emptyHands(player)) {
            items.add(new GraveItem(PackPlan.NO_SLOT, loose));
        }
        long experience = Experience.total(player.experienceLevel, player.experienceProgress);
        if (player.wasExperienceConsumed()) {
            // A sculk catalyst was quicker and already has the part that Minecraft gives.
            experience -= Math.min(experience,
                    player.getExperienceReward(player.serverLevel(), event.getSource().getEntity()));
        }
        if (items.isEmpty() && experience <= 0) {
            return;
        }
        GraveSpot spot = GraveRules.place(player, event.getSource(), spot(player, event.getSource()));
        Grave grave = new Grave(UUID.randomUUID(), spot, Mth.floor(player.getYRot() / 90 + 0.5F) * 90F);
        grave.items.addAll(items);
        grave.experience = experience;
        grave.news = true;
        grave.foe = GraveRules.waiting(player, event.getSource());
        Graves.of(player).add(player, grave);
        // From here on it is all in the tombstone, and nowhere else.
        if (!event.isCanceled()) {
            event.getDrops().clear();
        }
        player.setExperienceLevels(0);
        player.setExperiencePoints(0);
        player.totalExperience = 0;
    }

    /** By identity: the dropped stack is the very one that was in the slot. */
    private static int slotOf(ItemStack stack, @Nullable ItemStack[] slots) {
        for (int i = 0; slots != null && i < slots.length; i++) {
            if (slots[i] == stack) {
                return i;
            }
        }
        return PackPlan.NO_SLOT;
    }

    /** What was on the cursor or being crafted. Minecraft would let it fall a second later. */
    private static List<ItemStack> emptyHands(ServerPlayer player) {
        LOOSE.clear();
        emptying = player;
        try {
            // Not closeContainer: that tells the client, which would close the death screen.
            player.doCloseContainer();
            player.inventoryMenu.removed(player);
        } finally {
            emptying = null;
        }
        List<ItemStack> loose = LOOSE.stream().filter(s -> !s.isEmpty()
                && !EnchantmentHelper.has(s, EnchantmentEffectComponents.PREVENT_EQUIPMENT_DROP)).toList();
        LOOSE.clear();
        return loose;
    }

    private static GraveSpot spot(ServerPlayer player, DamageSource cause) {
        ServerLevel level = player.serverLevel();
        BlockPos feet = player.blockPosition();
        boolean inLava = player.isInLava() || level.getFluidState(feet).is(FluidTags.LAVA)
                || !player.onGround() && level.getFluidState(feet.below()).is(FluidTags.LAVA);
        boolean offTheWorld = player.getY() < level.getMinBuildHeight() || !player.onGround()
                && level.getHeight(Heightmap.Types.MOTION_BLOCKING, feet.getX(), feet.getZ()) <= level.getMinBuildHeight();
        GraveSpot ground = player.getData(Graves.FOOTING).spot();
        return switch (GravePlace.of(inLava, offTheWorld, ground != null)) {
            case HERE -> here(player);
            case LAST_GROUND -> ground;
            case WORLD_SPAWN -> worldSpawn(player);
        };
    }

    private static GraveSpot here(ServerPlayer player) {
        Vec3 at = player.position();
        boolean held = player.onGround() && player.mainSupportingBlockPos.isPresent() && !player.isPassenger();
        if (held) {
            at = Footing.top(player.mainSupportingBlockPos.get(), at.y);
        }
        double highest = player.level().getMaxBuildHeight();
        return new GraveSpot(player.level().dimension(), new Vec3(at.x, Math.min(at.y, highest), at.z), !held);
    }

    private static GraveSpot worldSpawn(ServerPlayer player) {
        ServerLevel level = player.server.overworld();
        BlockPos spawn = level.getSharedSpawnPos();
        level.getChunk(spawn); // Its height is only known once it is there.
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, spawn.getX(), spawn.getZ());
        return new GraveSpot(Level.OVERWORLD, new Vec3(spawn.getX() + 0.5, y, spawn.getZ() + 0.5), false);
    }
}
