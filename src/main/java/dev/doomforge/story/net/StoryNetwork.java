package dev.doomforge.story.net;

import dev.doomforge.story.client.StoryLines;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Registers what the scenes send. */
public final class StoryNetwork {
    private StoryNetwork() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        // A lambda, not a method reference: that would link the client class on a dedicated server (D-028).
        event.registrar("1").playToClient(LinePayload.TYPE, LinePayload.STREAM_CODEC,
                (payload, context) -> StoryLines.onLine(payload));
    }
}
