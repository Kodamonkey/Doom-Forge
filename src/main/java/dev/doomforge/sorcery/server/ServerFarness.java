package dev.doomforge.sorcery.server;

import dev.doomforge.anim.net.AnimNetwork;
import dev.doomforge.anim.net.PlayerAnimPayload;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.sorcery.AegisGeometry;
import dev.doomforge.sorcery.FarnessField;
import dev.doomforge.sorcery.SorceryAttachments;
import dev.doomforge.sorcery.SorceryFacts;
import dev.doomforge.sorcery.SorcerySounds;
import dev.doomforge.sorcery.SorceryStats;
import dev.doomforge.sorcery.SpellClips;
import dev.doomforge.sorcery.core.FarnessRules;
import dev.doomforge.sorcery.core.SorceryState;
import dev.doomforge.sorcery.core.Spell;
import dev.doomforge.sorcery.net.SpellBurstPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.ExplosionKnockbackEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Farness on the server: who holds it, until when, and the damage it does not let through. */
public final class ServerFarness {
    /** How far from the body centre the ripple of a stopped blow appears. */
    private static final double RIPPLE_DISTANCE = 0.9;
    /** Speed with which a player who got too close is sent back, in blocks per tick. */
    private static final double SEND_BACK = 0.3;

    private ServerFarness() {
    }

    /** The essence is already paid. The caller syncs the state. */
    static void raise(ServerPlayer player, SorceryState state) {
        state.raiseFarness();
        player.setData(SorceryAttachments.FARNESS, true);
        // The caster already heard it from its own client: playSound(player, ...) excludes them.
        player.level().playSound(player, player.getX(), player.getEyeY(), player.getZ(), SorcerySounds.FARNESS_RAISE,
                player.getSoundSource(), SorcerySounds.FARNESS_RAISE_VOLUME, SorcerySounds.FARNESS_RAISE_PITCH);
    }

    /** Whatever the reason. Nothing happens if it is not up. */
    public static void drop(ServerPlayer player) {
        if (!FarnessField.isUp(player)) {
            return;
        }
        SorceryAttachments.state(player).dropFarness(SorceryStats.tuning(player));
        player.setData(SorceryAttachments.FARNESS, false);
        player.syncData(SorceryAttachments.STATE);
        AnimNetwork.stop(player, SpellClips.charge(Spell.FARNESS));
        player.level().playSound(null, player.getX(), player.getEyeY(), player.getZ(), SorcerySounds.FARNESS_DROP,
                player.getSoundSource(), SorcerySounds.FARNESS_DROP_VOLUME, SorcerySounds.FARNESS_DROP_PITCH);
    }

    /** Every tick, after the state's own. */
    public static void tick(ServerPlayer player, SorceryState state) {
        if (!FarnessField.isUp(player)) {
            return;
        }
        if (!state.farnessUp() || !ServerConfig.sorcery().enabled() || !SorceryFacts.read(player).isEmpty()) {
            drop(player);
            return;
        }
        // Each player's client slows its own player. This is only for one that does not.
        double tooClose = FarnessRules.hold(FarnessField.radius()) / 2;
        for (Player other : player.level().players()) {
            if (other != player && FarnessField.stops(player, other) && FarnessField.gap(other, player) < tooClose) {
                Vec3 out = other.position().subtract(player.position()).multiply(1, 0, 1);
                if (other.getKnownMovement().dot(out) < -1.0E-3) {
                    other.setDeltaMovement(out.normalize().scale(SEND_BACK));
                    other.hurtMarked = true;
                }
            }
        }
    }

    /** Decides whether Farness stops this damage and, if it does, shows where it came from. */
    public static boolean tryBlock(ServerPlayer player, DamageSource source) {
        if (!FarnessField.isUp(player)) {
            return false;
        }
        Vec3 origin = AegisGeometry.damageOrigin(source);
        boolean own = source.getEntity() == player;
        boolean hasOrigin = origin != null || source.getDirectEntity() != null;
        if (!FarnessRules.blocks(own, hasOrigin, source.is(DamageTypeTags.BYPASSES_INVULNERABILITY))) {
            return false;
        }
        if (origin != null) {
            Vec3 centre = player.getBoundingBox().getCenter();
            Vec3 towards = origin.subtract(centre).normalize();
            SpellBurstPayload.send(player, SpellBurstPayload.Kind.WARD, centre.add(towards.scale(RIPPLE_DISTANCE)),
                    towards, 1);
        }
        return true;
    }

    /** For players without an Epic Fight patch; see {@link AegisDefense#onIncomingDamage}. */
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && tryBlock(player, event.getSource())) {
            event.setCanceled(true);
        }
    }

    /** The push of an explosion does not arrive either. Minecraft gives it even when the damage is stopped. */
    public static void onExplosionKnockback(ExplosionKnockbackEvent event) {
        if (event.getAffectedEntity() instanceof Player player && FarnessField.isUp(player)
                && event.getExplosion().getIndirectSourceEntity() != player) {
            event.setKnockbackVelocity(Vec3.ZERO);
        }
    }

    /**
     * No blows from inside, with or without a combo weapon: whoever holds the world off cannot hit it.
     * Both sides, so that the client does not play a hit that never was.
     */
    public static void onAttack(AttackEntityEvent event) {
        if (FarnessField.isUp(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    /** Shooting or throwing something from inside takes it down, as using any other item does. */
    public static void onShot(EntityJoinLevelEvent event) {
        if (!event.loadedFromDisk() && event.getEntity() instanceof Projectile shot
                && shot.getOwner() instanceof ServerPlayer holder) {
            drop(holder);
        }
    }

    public static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        dropIfServer(event);
    }

    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        dropIfServer(event);
    }

    /** The barrier itself is a synced attachment; its gesture began before this player was looking. */
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer holder && FarnessField.isUp(holder)
                && event.getEntity() instanceof ServerPlayer watcher) {
            PacketDistributor.sendToPlayer(watcher, new PlayerAnimPayload(holder.getId(), SpellClips.charge(Spell.FARNESS),
                    false, 0, 0, SpellClips.offHand(holder)));
        }
    }

    private static void dropIfServer(PlayerEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            drop(player);
        }
    }
}
