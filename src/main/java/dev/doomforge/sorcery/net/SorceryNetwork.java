package dev.doomforge.sorcery.net;

import dev.doomforge.sorcery.client.ClientSorcery;
import dev.doomforge.sorcery.client.WorldEffects;
import dev.doomforge.sorcery.server.ServerSorcery;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** Registers the sorcery payloads. Handlers run on the main thread (the default). */
public final class SorceryNetwork {
    private SorceryNetwork() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(SorceryRequestPayload.TYPE, SorceryRequestPayload.STREAM_CODEC,
                (payload, context) -> {
                    if (context.player() instanceof ServerPlayer player) {
                        ServerSorcery.onRequest(player, payload);
                    }
                });
        // Lambdas, not ClientSorcery::onRejected: a method reference would link the client class
        // during register(), which also runs on a dedicated server (D-028).
        registrar.playToClient(SorceryRejectedPayload.TYPE, SorceryRejectedPayload.STREAM_CODEC,
                (payload, context) -> ClientSorcery.onRejected(payload));
        registrar.playToClient(SpellBurstPayload.TYPE, SpellBurstPayload.STREAM_CODEC,
                (payload, context) -> WorldEffects.onBurst(payload));
    }
}
