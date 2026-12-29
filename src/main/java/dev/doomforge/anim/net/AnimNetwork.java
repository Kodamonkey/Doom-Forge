package dev.doomforge.anim.net;

import dev.doomforge.anim.client.PlayerAnimations;
import dev.doomforge.anim.core.BodyHalf;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Shows a player's animations to everyone watching that player. The player is left out: their own client
 * starts the clip at once, without waiting for the server.
 */
public final class AnimNetwork {
    private AnimNetwork() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("2");
        // A lambda, not a method reference: that would link the client class on a dedicated server (D-028).
        registrar.playToClient(PlayerAnimPayload.TYPE, PlayerAnimPayload.STREAM_CODEC,
                (payload, context) -> PlayerAnimations.onPayload(payload));
    }

    /** The clip at the pace it was drawn for. */
    public static void show(ServerPlayer player, String clip, boolean offHand) {
        send(player, new PlayerAnimPayload(player.getId(), clip, false, 0, 0, offHand));
    }

    /** The clip with its contact and its end moved to these ticks. */
    public static void show(ServerPlayer player, String clip, int contactTick, int durationTicks) {
        send(player, new PlayerAnimPayload(player.getId(), clip, false, contactTick, durationTicks, false));
    }

    /** Fades the clip out if it is still the one playing. */
    public static void stop(ServerPlayer player, String clip) {
        send(player, new PlayerAnimPayload(player.getId(), clip, true, 0, 0, false));
    }

    /** Whatever this half is playing fades out; the other half goes on. */
    public static void stop(ServerPlayer player, BodyHalf half) {
        send(player, new PlayerAnimPayload(player.getId(), half, PlayerAnimPayload.ANY, true, 0, 0, false));
    }

    private static void send(ServerPlayer player, PlayerAnimPayload payload) {
        PacketDistributor.sendToPlayersTrackingEntity(player, payload);
    }
}
