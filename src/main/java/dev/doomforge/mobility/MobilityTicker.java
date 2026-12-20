package dev.doomforge.mobility;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.player.PlayerFlyableFallEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Tracks landings and air time. Common code: the tick listener runs on both logical sides. */
public final class MobilityTicker {
    private MobilityTicker() {
    }

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        MobilityAttachments.state(player).tickGround(FactsReader.groundedForTick(player));
    }

    /**
     * Fired when the server processes the movement packet that lands the player, so a one-tick
     * landing is never missed by the per-tick check.
     */
    public static void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            recordLanding(player);
        }
    }

    public static void onFlyableFall(PlayerFlyableFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            recordLanding(player);
        }
    }

    private static void recordLanding(ServerPlayer player) {
        MobilityAttachments.state(player).land();
        MobilityAttachments.landing(player).time = player.level().getGameTime();
    }

    /** Game time of the last landing seen through a fall event, or -1 if none. */
    public static long lastServerLanding(ServerPlayer player) {
        return MobilityAttachments.landing(player).time;
    }
}
