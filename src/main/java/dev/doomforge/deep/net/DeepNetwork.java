package dev.doomforge.deep.net;

import dev.doomforge.deep.client.DeepMoments;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Registers the payloads of the Deep Forge. */
public final class DeepNetwork {
    private DeepNetwork() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        // A lambda, not a method reference: that would link the client class on a dedicated server (D-028).
        event.registrar("1").playToClient(MomentPayload.TYPE, MomentPayload.STREAM_CODEC,
                (payload, context) -> DeepMoments.onMoment(payload));
    }
}
