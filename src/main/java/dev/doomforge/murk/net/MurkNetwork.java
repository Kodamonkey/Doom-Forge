package dev.doomforge.murk.net;

import dev.doomforge.murk.HeldBreath;
import dev.doomforge.murk.client.ClientMurk;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** Registers the payloads of the fog. */
public final class MurkNetwork {
    private MurkNetwork() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(BreathPayload.TYPE, BreathPayload.STREAM_CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) {
                HeldBreath.asked(player, payload.action());
            }
        });
        // A lambda, not a method reference: that would link the client class on a dedicated server (D-028).
        registrar.playToClient(MurkViewPayload.TYPE, MurkViewPayload.STREAM_CODEC,
                (payload, context) -> ClientMurk.onView(payload));
    }
}
