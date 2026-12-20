package dev.doomforge.mobility.client;

import dev.doomforge.DoomForge;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.mobility.FactsReader;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.mobility.core.Decision;
import dev.doomforge.mobility.core.Dir;
import dev.doomforge.mobility.core.MobilityMove;
import dev.doomforge.mobility.core.MobilityRules;
import dev.doomforge.mobility.core.MobilityState;
import dev.doomforge.mobility.core.MobilityTuning;
import dev.doomforge.mobility.core.Side;
import dev.doomforge.mobility.net.MobilityRejectedPayload;
import dev.doomforge.mobility.net.MobilityRequestPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client-side prediction of mobility moves (design 7.1, 7.4). The client decides, applies the move
 * at once and tells the server; the server may refuse and then corrects the charge counters.
 */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class ClientMobility {
    /** Jump key state at the previous input event, for rising-edge detection. */
    private static boolean jumpWasDown;

    private ClientMobility() {
    }

    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || event.getEntity() != player) {
            return;
        }
        // Read the key, not event.getInput().jumping: Epic Fight zeroes the latter while it blocks
        // movement, which would fake a rising edge when an attack ends.
        boolean down = mc.options.keyJump.isDown();
        boolean risingEdge = down && !jumpWasDown;
        jumpWasDown = down;
        if (risingEdge) {
            tryMove(player, MobilityMove.DOUBLE_JUMP, Dir.ZERO);
        }
    }

    /** Network handler for a refused move. Runs on the main thread, on a client only. */
    public static void onRejected(MobilityRejectedPayload payload, IPayloadContext context) {
        if (payload.move() == null || payload.reason() == null) {
            return;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        MobilityState state = MobilityAttachments.state(player);
        boolean applied = state.applyRejection(payload.flight(), payload.airJumpsUsed(), payload.airDashesUsed());
        // Task 7: if (applied && payload.move() == MobilityMove.AIR_DASH) dashRun.stop();
    }

    static boolean tryMove(LocalPlayer player, MobilityMove move, Dir dir) {
        MobilityTuning tuning = ServerConfig.tuning();
        MobilityState state = MobilityAttachments.state(player);
        Decision decision = MobilityRules.decide(move, state, FactsReader.read(player), tuning, Side.CLIENT);
        if (!decision.accepted()) {
            return false;
        }
        if (move == MobilityMove.DOUBLE_JUMP) {
            Vec3 v = player.getDeltaMovement();
            player.setDeltaMovement(v.x, tuning.doubleJumpVelocity(), v.z);
            player.playSound(SoundEvents.PHANTOM_FLAP, 0.4F, 1.5F);
        }
        state.record(move, player.level().getGameTime(), tuning);
        player.resetFallDistance();
        PacketDistributor.sendToServer(
                new MobilityRequestPayload(move, (float) dir.x(), (float) dir.z(), state.flight()));
        return true;
    }
}
