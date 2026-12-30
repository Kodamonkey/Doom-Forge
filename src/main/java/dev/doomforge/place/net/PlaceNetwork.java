package dev.doomforge.place.net;

import dev.doomforge.place.Places;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Registers the payloads of the places. Handlers run on the main thread (the default). */
public final class PlaceNetwork {
    private PlaceNetwork() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(LeavePlacePayload.TYPE, LeavePlacePayload.STREAM_CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player && player.isAlive()) {
                Places.leave(player);
            }
        });
    }
}
