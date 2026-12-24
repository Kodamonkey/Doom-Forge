package dev.doomforge.combat.net;

import dev.doomforge.combat.client.ClientCombat;
import dev.doomforge.combat.server.ServerCombat;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** Registers the combat payloads. Handlers run on the main thread (the default). */
public final class CombatNetwork {
    private CombatNetwork() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(ComboPressPayload.TYPE, ComboPressPayload.STREAM_CODEC,
                (payload, context) -> {
                    if (context.player() instanceof ServerPlayer player) {
                        ServerCombat.onPress(player, payload);
                    }
                });
        // A lambda, not ClientCombat::onRejected: a method reference would link the client class
        // during register(), which also runs on a dedicated server (D-028).
        registrar.playToClient(ComboRejectedPayload.TYPE, ComboRejectedPayload.STREAM_CODEC,
                (payload, context) -> ClientCombat.onRejected(payload));
        registrar.playToClient(PlayerAnimPayload.TYPE, PlayerAnimPayload.STREAM_CODEC,
                (payload, context) -> ClientCombat.onPlayerAnim(payload));
    }
}
