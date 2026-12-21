package dev.doomforge.sorcery;

import dev.doomforge.config.ServerConfig;
import dev.doomforge.sorcery.core.SorceryState;
import dev.doomforge.sorcery.core.SorceryTuning;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Essence regen, cooldowns and the aegis window. Common code: it runs on both logical sides. The
 * server is the authority and syncs its owner; the client advances its own copy the same way so the
 * bar moves smoothly between syncs.
 */
public final class SorceryTicker {
    /** Ticks between periodic syncs while regenerating or while the aegis is up. */
    private static final int SYNC_INTERVAL_TICKS = 20;

    private SorceryTicker() {
    }

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        SorceryTuning tuning = ServerConfig.sorcery();
        SorceryState state = SorceryAttachments.state(player);
        boolean wasFull = state.essence() >= tuning.maxEssence();
        state.clampTo(tuning);
        state.tick(tuning);
        if (player.level().isClientSide()) {
            return;
        }
        boolean full = state.essence() >= tuning.maxEssence();
        boolean periodic = player.tickCount % SYNC_INTERVAL_TICKS == 0 && (!full || state.aegisActive());
        // One last sync when regen fills up, so the client ends exactly at the server's value.
        if (periodic || (full && !wasFull)) {
            player.syncData(SorceryAttachments.STATE);
        }
    }
}
