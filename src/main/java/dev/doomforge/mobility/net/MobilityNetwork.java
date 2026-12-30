package dev.doomforge.mobility.net;

import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.server.ServerDelay;
import dev.doomforge.foe.SenseHooks;
import dev.doomforge.mobility.client.ClientMobility;
import dev.doomforge.mobility.core.Decision;
import dev.doomforge.mobility.core.Dir;
import dev.doomforge.mobility.core.MobilityMove;
import dev.doomforge.mobility.server.ServerLedge;
import dev.doomforge.mobility.server.ServerMobility;
import dev.doomforge.mobility.server.ServerTumble;
import dev.doomforge.murk.HeldBreath;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** Registers the mobility payloads. Handlers run on the main thread (the default). */
public final class MobilityNetwork {
    private MobilityNetwork() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(MobilityRequestPayload.TYPE, MobilityRequestPayload.STREAM_CODEC,
                (payload, context) -> {
                    if (payload.move() != null && context.player() instanceof ServerPlayer player) {
                        Decision decision = ServerMobility.request(player, payload.move(),
                                new Dir(payload.dirX(), payload.dirZ()), payload.flight());
                        if (decision.accepted() && payload.move() == MobilityMove.DASH) {
                            CombatAttachments.data(player).dashMade = ServerDelay.made(player, payload.tick());
                            HeldBreath.letGo(player);
                        }
                        if (decision.accepted()) {
                            SenseHooks.moved(player, payload.move());
                        }
                    }
                });
        registrar.playToServer(GlideEndPayload.TYPE, GlideEndPayload.STREAM_CODEC,
                (payload, context) -> {
                    if (context.player() instanceof ServerPlayer player) {
                        ServerMobility.stopGliding(player);
                    }
                });
        registrar.playToServer(LetGoPayload.TYPE, LetGoPayload.STREAM_CODEC,
                (payload, context) -> {
                    if (context.player() instanceof ServerPlayer player) {
                        ServerLedge.letGo(player);
                    }
                });
        registrar.playToServer(LateJumpPayload.TYPE, LateJumpPayload.STREAM_CODEC,
                (payload, context) -> {
                    if (context.player() instanceof ServerPlayer player) {
                        ServerMobility.jumpLate(player);
                    }
                });
        registrar.playToServer(LandingRollPayload.TYPE, LandingRollPayload.STREAM_CODEC,
                (payload, context) -> {
                    if (context.player() instanceof ServerPlayer player) {
                        ServerTumble.onTold(player, payload);
                    }
                });
        // A lambda, not ClientMobility::onRejected: a method reference would link the client class
        // during register(), which also runs on a dedicated server. The lambda loads it only when called.
        registrar.playToClient(MobilityRejectedPayload.TYPE, MobilityRejectedPayload.STREAM_CODEC,
                (payload, context) -> ClientMobility.onRejected(payload, context));
    }
}
