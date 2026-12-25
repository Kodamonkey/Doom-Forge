package dev.doomforge.deep;

import dev.doomforge.config.DeepConfig;
import dev.doomforge.grave.GraveRule;
import dev.doomforge.grave.GraveRules;
import dev.doomforge.grave.GraveSpot;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorStandItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BoatItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.EndCrystalItem;
import net.minecraft.world.item.FireChargeItem;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.HangingEntityItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.MinecartItem;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** What can and cannot be done in the hall. Nobody builds there, nobody leaves through the air and nobody is lost. */
final class HallRules implements GraveRule {
    /** So long after being thrown back, nothing throws them again: they are landing. */
    private static final int LANDING = 20;

    private HallRules() {
    }

    static void register(IEventBus bus) {
        GraveRules.register(new HallRules());
        bus.addListener(HallRules::onBreak);
        bus.addListener(HallRules::onPlace);
        bus.addListener(HallRules::onUseOnBlock);
        bus.addListener(HallRules::onUse);
        bus.addListener(HallRules::onExplosion);
        bus.addListener(HallRules::onPearl);
        bus.addListener(HallRules::onChorus);
        bus.addListener(HallRules::onPlayerTick);
        bus.addListener(HallRules::onLogin);
        bus.addListener(HallRules::onSpawn);
        bus.addListener(HallRules::onDamage);
    }

    private static boolean inHall(Object level) {
        return level instanceof Level l && Hall.is(l);
    }

    private static void onBreak(BlockEvent.BreakEvent event) {
        if (inHall(event.getLevel())) {
            event.setCanceled(true);
        }
    }

    private static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (inHall(event.getLevel())) {
            event.setCanceled(true);
        }
    }

    /** Asked on both sides, so that the client does not show what is not going to happen. */
    private static void onUseOnBlock(PlayerInteractEvent.RightClickBlock event) {
        if (inHall(event.getLevel()) && changesThePlace(event.getItemStack().getItem())) {
            event.setUseItem(TriState.FALSE);
        }
    }

    private static void onUse(PlayerInteractEvent.RightClickItem event) {
        Item item = event.getItemStack().getItem();
        if (inHall(event.getLevel()) && (item instanceof BucketItem || item instanceof BoatItem)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
        }
    }

    private static boolean changesThePlace(Item item) {
        return item instanceof BlockItem || item instanceof BucketItem || item instanceof HangingEntityItem
                || item instanceof ArmorStandItem || item instanceof EndCrystalItem || item instanceof FlintAndSteelItem
                || item instanceof FireChargeItem || item instanceof MinecartItem || item instanceof SpawnEggItem;
    }

    private static void onExplosion(ExplosionEvent.Detonate event) {
        if (inHall(event.getLevel())) {
            event.getAffectedBlocks().clear();
        }
    }

    private static void onPearl(EntityTeleportEvent.EnderPearl event) {
        keepInside(event);
    }

    private static void onChorus(EntityTeleportEvent.ChorusFruit event) {
        keepInside(event);
    }

    private static void keepInside(EntityTeleportEvent event) {
        if (inHall(event.getEntity().level()) && !Hall.holds(event.getTarget())) {
            ((ICancellableEvent) event).setCanceled(true);
        }
    }

    /** Whatever comes by itself has no place here. */
    private static void onSpawn(FinalizeSpawnEvent event) {
        if (inHall(event.getLevel().getLevel()) && event.getEntity() instanceof Mob
                && event.getSpawnType() == MobSpawnType.NATURAL) {
            event.setSpawnCancelled(true);
        }
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !Hall.is(player.level())) {
            return;
        }
        if (player.isFallFlying()) {
            player.stopFallFlying();
        }
        if (player.isAlive() && !player.isSpectator() && !player.getAbilities().flying && !Hall.holds(player.position())) {
            throwBack(player);
        }
    }

    /** The heat below throws them back onto the floor, and it hurts. */
    private static void throwBack(ServerPlayer player) {
        Vec3 to = Hall.backFrom(player.position());
        player.stopRiding();
        player.setDeltaMovement(Vec3.ZERO);
        player.resetFallDistance();
        player.clearFire();
        player.connection.teleport(to.x, to.y, to.z, player.getYRot(), player.getXRot());
        player.serverLevel().playSound(null, to.x, to.y, to.z, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1, 0.7F);
        if (!DeepHall.ending() && !player.isCreative() && !player.hasInfiniteMaterials()) {
            player.hurt(player.damageSources().lava(), DeepConfig.fallDamage());
            player.clearFire();
        }
    }

    /** While the end is told, nothing in the hall hurts whoever has won. */
    private static void onDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof Player player && DeepHall.ending() && Hall.is(player.level())
                && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setCanceled(true);
        }
    }

    /** Whoever left from inside comes back at its edge, with the way back at their side. */
    private static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        LastBlade.settle(player);
        if (Hall.is(player.level()) && player.isAlive()) {
            if (DeepConfig.enabled()) {
                Hall.build(player.serverLevel());
                DeepDoor.toEdge(player, player.serverLevel());
            } else {
                DeepDoor.goBack(player);
            }
        }
    }

    /** Beside where they come in, so that they have their things before he wakes. */
    @Nullable
    @Override
    public GraveSpot place(ServerPlayer dead, DamageSource cause, GraveSpot proposed) {
        return Hall.is(dead.level()) ? new GraveSpot(Hall.DEEP, Hall.GRAVES, false) : null;
    }

    @Nullable
    @Override
    public Component waiting(ServerPlayer dead, DamageSource cause) {
        Vhal smith = Hall.is(dead.level()) ? DeepHall.smith() : null;
        return smith == null ? null : smith.getDisplayName();
    }
}
