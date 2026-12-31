package dev.doomforge.combat.net;

import dev.doomforge.combat.client.ClientCombat;
import dev.doomforge.combat.client.ClientDelay;
import dev.doomforge.combat.client.ClientGuard;
import dev.doomforge.combat.client.ClientSilence;
import dev.doomforge.combat.server.ServerCombat;
import dev.doomforge.combat.server.ServerDelay;
import dev.doomforge.combat.server.ServerForms;
import dev.doomforge.combat.server.ServerGuard;
import dev.doomforge.combat.server.ServerLift;
import dev.doomforge.combat.server.ServerPlunge;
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
        registrar.playToServer(FormPayload.TYPE, FormPayload.STREAM_CODEC,
                (payload, context) -> {
                    if (context.player() instanceof ServerPlayer player) {
                        ServerForms.onPress(player, payload);
                    }
                });
        registrar.playToServer(CriticalPayload.TYPE, CriticalPayload.STREAM_CODEC,
                (payload, context) -> {
                    if (context.player() instanceof ServerPlayer player) {
                        ServerCombat.onCritical(player, payload);
                    }
                });
        registrar.playToServer(GuardPayload.TYPE, GuardPayload.STREAM_CODEC,
                (payload, context) -> {
                    if (context.player() instanceof ServerPlayer player) {
                        ServerGuard.onButton(player, payload);
                    }
                });
        registrar.playToServer(StrikeLandedPayload.TYPE, StrikeLandedPayload.STREAM_CODEC,
                (payload, context) -> {
                    if (context.player() instanceof ServerPlayer player) {
                        ServerCombat.onLanded(player, payload);
                    }
                });
        registrar.playToServer(ParryHeardPayload.TYPE, ParryHeardPayload.STREAM_CODEC,
                (payload, context) -> {
                    if (context.player() instanceof ServerPlayer player) {
                        ServerCombat.onParryHeard(player, payload);
                    }
                });
        registrar.playToServer(LiftPayload.TYPE, LiftPayload.STREAM_CODEC,
                (payload, context) -> {
                    if (context.player() instanceof ServerPlayer player) {
                        ServerLift.onLift(player, payload);
                    }
                });
        registrar.playToServer(PlungeEndPayload.TYPE, PlungeEndPayload.STREAM_CODEC,
                (payload, context) -> {
                    if (context.player() instanceof ServerPlayer player) {
                        ServerPlunge.onGivenUp(player);
                    }
                });
        registrar.playToServer(DelayAnswerPayload.TYPE, DelayAnswerPayload.STREAM_CODEC,
                (payload, context) -> {
                    if (context.player() instanceof ServerPlayer player) {
                        ServerDelay.onAnswer(player, payload);
                    }
                });
        // A lambda, not ClientCombat::onRejected: a method reference would link the client class
        // during register(), which also runs on a dedicated server (D-028).
        registrar.playToClient(ComboRejectedPayload.TYPE, ComboRejectedPayload.STREAM_CODEC,
                (payload, context) -> ClientCombat.onRejected(payload));
        registrar.playToClient(ComboCorrectedPayload.TYPE, ComboCorrectedPayload.STREAM_CODEC,
                (payload, context) -> ClientCombat.onCorrected(payload));
        registrar.playToClient(SilentKillPayload.TYPE, SilentKillPayload.STREAM_CODEC,
                (payload, context) -> ClientSilence.onKill(payload));
        registrar.playToClient(GuardOutcomePayload.TYPE, GuardOutcomePayload.STREAM_CODEC,
                (payload, context) -> ClientGuard.onOutcome(payload));
        registrar.playToClient(DelayAskPayload.TYPE, DelayAskPayload.STREAM_CODEC,
                (payload, context) -> ClientDelay.onAsk(payload));
    }
}
