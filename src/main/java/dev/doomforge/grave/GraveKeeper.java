package dev.doomforge.grave;

import dev.doomforge.config.GraveConfig;
import dev.doomforge.grave.core.Experience;
import dev.doomforge.grave.core.PackPlan;
import dev.doomforge.grave.core.PackPlan.Kept;
import dev.doomforge.grave.core.PackPlan.Pile;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Gives a tombstone back to its owner, and tells them where it is. */
final class GraveKeeper {
    /** Ticks between attempts to give back what did not fit, while they stand on it. */
    private static final int TRY_AGAIN = 10;
    /** From the foot of the stone to its middle. */
    private static final double MIDDLE = 0.6;
    private static final int ARMOR = 36;
    private static final int OFF_HAND = 40;

    private GraveKeeper() {
    }

    static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isAlive() || player.isSpectator()) {
            return;
        }
        Footing.watch(player);
        List<Grave> graves = Graves.of(player).all();
        // Backwards: giving one back may take it off the list.
        for (int i = graves.size() - 1; i >= 0; i--) {
            Grave grave = graves.get(i);
            if (grave.dormant()) {
                continue;
            }
            if (!touches(player, grave.spot())) {
                grave.touched = false;
            } else if (!grave.touched || player.level().getGameTime() >= grave.tryAgainAt) {
                giveBack(player, grave);
            }
        }
    }

    private static boolean touches(ServerPlayer player, GraveSpot spot) {
        double reach = GraveConfig.reach();
        return spot.dimension() == player.level().dimension()
                && player.getBoundingBox().distanceToSqr(spot.at().add(0, MIDDLE, 0)) < reach * reach;
    }

    private static void giveBack(ServerPlayer player, Grave grave) {
        boolean first = !grave.touched;
        grave.touched = true;
        grave.tryAgainAt = player.level().getGameTime() + TRY_AGAIN;
        boolean gave = giveThings(player, grave);
        if (grave.experience > 0) {
            giveExperience(player, grave.experience);
            grave.experience = 0;
            gave = true;
        }
        grave.news = false;
        long left = grave.items.stream().filter(GraveItem::readable).count();
        long unreadable = grave.items.size() - left;
        if (gave) {
            celebrate(player, grave.spot().at(), left == 0);
        }
        if (left > 0 && first) {
            player.displayClientMessage(Component.translatable("grave.doomforge.full", left)
                    .withStyle(ChatFormatting.GOLD), true);
        } else if (left == 0 && unreadable > 0) {
            player.sendSystemMessage(Component.translatable("grave.doomforge.unreadable", unreadable)
                    .withStyle(ChatFormatting.GRAY));
        }
        if (grave.isEmpty()) {
            Graves.of(player).remove(player, grave);
        } else if (grave.dormant()) {
            player.syncData(Graves.DATA);
        }
    }

    /** Whether anything moved. */
    private static boolean giveThings(ServerPlayer player, Grave grave) {
        Inventory inventory = player.getInventory();
        List<ItemStack> kinds = new ArrayList<>();
        Pile[] pack = new Pile[PackPlan.SLOTS];
        boolean[] stuck = new boolean[PackPlan.SLOTS];
        for (int i = 0; i < pack.length; i++) {
            ItemStack stack = inventory.getItem(i);
            pack[i] = stack.isEmpty() ? null : pile(stack, kinds);
            stuck[i] = i >= ARMOR && i < OFF_HAND
                    && EnchantmentHelper.has(stack, EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE);
        }
        List<Kept> kept = new ArrayList<>();
        List<GraveItem> readable = grave.items.stream().filter(GraveItem::readable).toList();
        for (GraveItem item : readable) {
            kept.add(new Kept(item.slot(), pile(item.stack(), kinds)));
        }
        PackPlan.Result result = PackPlan.restore(pack, stuck, kept);
        boolean moved = false;
        for (int i = 0; i < pack.length; i++) {
            Pile now = result.pack()[i];
            if (now != null && !now.equals(pack[i])) {
                inventory.setItem(i, kinds.get(now.kind()).copyWithCount(now.count()));
                moved = true;
            }
        }
        List<GraveItem> rest = new ArrayList<>(grave.items.stream().filter(item -> !item.readable()).toList());
        for (int i = 0; i < readable.size(); i++) {
            if (result.left()[i] > 0) {
                rest.add(new GraveItem(readable.get(i).slot(),
                        readable.get(i).stack().copyWithCount(result.left()[i])));
            }
        }
        grave.items.clear();
        grave.items.addAll(rest);
        return moved;
    }

    private static Pile pile(ItemStack stack, List<ItemStack> kinds) {
        int kind = 0;
        while (kind < kinds.size() && !ItemStack.isSameItemSameComponents(kinds.get(kind), stack)) {
            kind++;
        }
        if (kind == kinds.size()) {
            kinds.add(stack.copy());
        }
        return new Pile(kind, stack.getCount(), stack.getMaxStackSize());
    }

    /** By hand and not with giveExperiencePoints, which adds a share at a time and rounds each one. */
    private static void giveExperience(ServerPlayer player, long points) {
        long total = Experience.total(player.experienceLevel, player.experienceProgress) + points;
        player.setExperienceLevels(Experience.level(total));
        player.setExperiencePoints(Experience.rest(total));
        player.totalExperience = (int) Math.min(Integer.MAX_VALUE, player.totalExperience + points);
    }

    /** Only for its owner: nobody else knows there was a stone. */
    private static void celebrate(ServerPlayer player, Vec3 at, boolean all) {
        player.playNotifySound(SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.PLAYERS, 0.8F, all ? 1.5F : 0.9F);
        if (all) {
            player.playNotifySound(SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.25F, 1.7F);
        }
        // Low and few: whoever comes for it may be in the middle of a fight.
        player.serverLevel().sendParticles(player, ParticleTypes.SMALL_FLAME, false, at.x, at.y + 0.3, at.z, 12, 0.4,
                0.2, 0.4, 0.03);
        player.serverLevel().sendParticles(player, ParticleTypes.GLOW, false, at.x, at.y + 0.2, at.z, 8, 0.5, 0.2,
                0.5, 0);
    }

    static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        for (Grave grave : Graves.of(player).all()) {
            if (grave.news) {
                grave.news = false;
                player.sendSystemMessage(whereabouts(player, grave.spot()));
                if (grave.foe != null) {
                    player.sendSystemMessage(Component.translatable("grave.doomforge.foe", grave.foe)
                            .withStyle(ChatFormatting.RED));
                }
            }
        }
    }

    private static MutableComponent whereabouts(ServerPlayer player, GraveSpot spot) {
        Component place = Component.literal(Mth.floor(spot.at().x) + ", "
                + Mth.floor(spot.at().y) + ", " + Mth.floor(spot.at().z))
                .withStyle(ChatFormatting.GREEN);
        MutableComponent message = spot.dimension() == player.level().dimension()
                ? Component.translatable("grave.doomforge.where", place)
                : Component.translatable("grave.doomforge.where_else", place, name(spot.dimension()));
        return message.withStyle(ChatFormatting.GRAY);
    }

    /** A dimension without a name in the language file shows its identifier. */
    private static Component name(ResourceKey<Level> dimension) {
        return Component.translatableWithFallback(dimension.location().toLanguageKey("dimension"),
                dimension.location().toString()).withStyle(ChatFormatting.GREEN);
    }
}
