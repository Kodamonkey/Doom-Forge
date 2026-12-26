package dev.doomforge.progress.net;

import dev.doomforge.progress.ForgeRequests;
import dev.doomforge.progress.client.ClientProgress;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** Registers the progress payloads. Handlers run on the main thread (the default). */
public final class ProgressNetwork {
    private ProgressNetwork() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(ForgeRequestPayload.TYPE, ForgeRequestPayload.STREAM_CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) {
                ForgeRequests.onRequest(player, payload);
            }
        });
        // Lambdas, not method references: those would link the client class on a dedicated server (D-028).
        registrar.playToClient(OpenForgePayload.TYPE, OpenForgePayload.STREAM_CODEC,
                (payload, context) -> ClientProgress.onOpen(payload));
        registrar.playToClient(NoticePayload.TYPE, NoticePayload.STREAM_CODEC,
                (payload, context) -> ClientProgress.onNotice(payload));
        registrar.playToClient(SparkPayload.TYPE, SparkPayload.STREAM_CODEC,
                (payload, context) -> ClientProgress.onSpark(payload));
        registrar.playToClient(NextStepPayload.TYPE, NextStepPayload.STREAM_CODEC,
                (payload, context) -> ClientProgress.onNextStep(payload));
    }
}
