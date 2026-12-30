package dev.doomforge.foe.net;

import dev.doomforge.foe.client.FaceOffSign;
import dev.doomforge.foe.client.SenseCues;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Registers what enemies tell the players around them. */
public final class FoeNetwork {
    private FoeNetwork() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        // A lambda, not a method reference: that would link the client class on a dedicated server (D-028).
        event.registrar("1").playToClient(SensePayload.TYPE, SensePayload.STREAM_CODEC,
                (payload, context) -> SenseCues.onSense(payload))
                .playToClient(FaceOffPayload.TYPE, FaceOffPayload.STREAM_CODEC, (payload, context) -> FaceOffSign.onFaceOff(payload));
    }
}
