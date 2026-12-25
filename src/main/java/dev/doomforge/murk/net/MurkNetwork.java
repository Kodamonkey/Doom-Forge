package dev.doomforge.murk.net;

import dev.doomforge.murk.client.ClientMurk;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Registers the payloads of the fog. */
public final class MurkNetwork {
    private MurkNetwork() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        // A lambda, not a method reference: that would link the client class on a dedicated server (D-028).
        event.registrar("1").playToClient(MurkViewPayload.TYPE, MurkViewPayload.STREAM_CODEC,
                (payload, context) -> ClientMurk.onView(payload));
    }
}
