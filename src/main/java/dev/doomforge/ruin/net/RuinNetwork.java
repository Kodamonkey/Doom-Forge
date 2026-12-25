package dev.doomforge.ruin.net;

import dev.doomforge.ruin.client.SteleScreen;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Registers the payloads of the ruins. */
public final class RuinNetwork {
    private RuinNetwork() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        // A lambda, not a method reference: that would link the client class on a dedicated server (D-028).
        event.registrar("1").playToClient(StelePayload.TYPE, StelePayload.STREAM_CODEC,
                (payload, context) -> SteleScreen.open(payload));
    }
}
