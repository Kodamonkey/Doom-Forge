package dev.doomforge.sorcery;

import dev.doomforge.anim.net.AnimNetwork;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.sorcery.core.SorceryState;
import dev.doomforge.sorcery.core.SorceryTuning;
import dev.doomforge.sorcery.server.ServerEdge;
import dev.doomforge.sorcery.server.ServerFarness;
import dev.doomforge.sorcery.server.SpellEffects;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Essence regen, cooldowns, the aegis window, Farness and the Arcane Edge. Common code: it runs on both logical sides. The
 * server is the authority and syncs its owner; the client advances its own copy the same way so the
 * bar moves smoothly between syncs.
 */
public final class SorceryTicker {
    /** Ticks between periodic syncs while the essence changes or the aegis is up. */
    private static final int SYNC_INTERVAL_TICKS = 20;
    /** Ticks between redraws of the aegis arc, sent by the server to everyone nearby. */
    private static final int AEGIS_ARC_INTERVAL_TICKS = 2;

    private SorceryTicker() {
    }

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        FarnessField.watch(player);
        // On a client only the local player's state is synced; other players' copies are never read.
        // Player.isLocalPlayer is common code (LocalPlayer overrides it), so no client class loads here.
        if (player.level().isClientSide() && !player.isLocalPlayer()) {
            return;
        }
        SorceryTuning tuning = SorceryStats.tuning(player);
        SorceryState state = SorceryAttachments.state(player);
        boolean wasFull = state.essence() >= tuning.maxEssence();
        state.clampTo(tuning);
        state.tick(tuning);
        if (player.level().isClientSide() && !player.isPassenger()) {
            // Someone else's Farness: this client moves this player, so it is the one that slows it down.
            FarnessField.holdOff(player);
        }
        if (player.level().isClientSide()) {
            return;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            ServerFarness.tick(serverPlayer, state);
            ServerEdge.tick(serverPlayer, state);
            waitForSword(serverPlayer);
            SpellEffects.convergenceCues(serverPlayer, tuning.convergence());
        }
        if (state.aegisActive() && player.tickCount % AEGIS_ARC_INTERVAL_TICKS == 0
                && player.level() instanceof ServerLevel level) {
            SpellEffects.aegisArc(level, player, state.aegisFacing(), tuning.aegisConeDegrees());
        }
        boolean full = state.essence() >= tuning.maxEssence();
        boolean periodic = player.tickCount % SYNC_INTERVAL_TICKS == 0 && (!full || state.aegisActive());
        // One last sync when regen fills up, so the client ends exactly at the server's value; and one soon after
        // joining, because the client's copy may have been clamped before it heard about the armor.
        if (periodic || (full && !wasFull) || player.tickCount == SYNC_INTERVAL_TICKS) {
            player.syncData(SorceryAttachments.STATE);
        }
    }

    /** What is charged beside a hit of the sword does not grow until it ends, and then the hand shows it again. */
    private static void waitForSword(ServerPlayer player) {
        SorceryAttachments.ChargeMark mark = SorceryAttachments.charge(player);
        if (!SpellHands.leaveSwordFree(mark.spell())) {
            return;
        }
        if (CombatAttachments.data(player).combo.active()) {
            mark.pause();
        } else if (mark.resume()) {
            AnimNetwork.show(player, SpellClips.charge(mark.spell()), SpellClips.offHand(player));
        }
    }
}
