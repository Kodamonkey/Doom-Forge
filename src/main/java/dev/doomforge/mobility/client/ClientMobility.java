package dev.doomforge.mobility.client;

import dev.doomforge.DoomForge;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.compat.epicfight.EpicFightBridge;
import dev.doomforge.compat.epicfight.client.EpicFightClientBridge;
import dev.doomforge.mobility.FactsReader;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.mobility.core.AirControl;
import dev.doomforge.mobility.core.DashMath;
import dev.doomforge.mobility.core.DashRun;
import dev.doomforge.mobility.core.Decision;
import dev.doomforge.mobility.core.Dir;
import dev.doomforge.mobility.core.Flag;
import dev.doomforge.mobility.core.MobilityMove;
import dev.doomforge.mobility.core.MobilityRules;
import dev.doomforge.mobility.core.MobilityState;
import dev.doomforge.mobility.core.MobilityFacts;
import dev.doomforge.mobility.core.MobilityTuning;
import dev.doomforge.mobility.core.Side;
import dev.doomforge.mobility.net.MobilityRejectedPayload;
import dev.doomforge.mobility.net.MobilityRequestPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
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
    /** Dash key state at the previous input event, for rising-edge detection. */
    private static boolean dashWasDown;
    /** The running dash of the local player (there is only one). */
    private static final DashRun DASH = new DashRun();
    /** Whether the running dash started on the ground: it keeps gravity and survives landing (D-033). */
    private static boolean dashFromGround;

    private ClientMobility() {
    }

    /** Static state must not leak into the next world. */
    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        DASH.reset();
        dashFromGround = false;
        jumpWasDown = false;
        dashWasDown = false;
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
        MobilityFacts facts = FactsReader.read(player);
        if (risingEdge) {
            tryMove(player, MobilityMove.DOUBLE_JUMP, Dir.ZERO, facts);
        }

        MobilityTuning tuning = ServerConfig.tuning();
        Input input = event.getInput();
        float yaw = EpicFightClientBridge.forwardYaw(player);

        // A dash ends on entering a fluid, and an air dash also on landing (D-031, D-033).
        // Both end with the normal EXIT clamp.
        if (DASH.active() && (facts.has(Flag.IN_FLUID) || (!dashFromGround && facts.has(Flag.GROUNDED)))) {
            DASH.stop();
        }

        // 1. Dash trigger: on the ground or in the air, once per press.
        // A dash needs a real key press: a click while the key was up at the previous event.
        // Key auto-repeat clicks again while the key is held; dashWasDown ignores those, so
        // holding the key dashes once. isDown() alone is not used as an edge, because closing a
        // screen, respawning or joining a world re-syncs held keys (KeyMapping.setAll) without a
        // click, which would fire a dash nobody pressed. A press and release inside one tick
        // still clicks, so it still dashes. The queue is drained every event so it never piles up.
        boolean dashDown = MobilityKeys.DASH.isDown();
        boolean dashClicked = false;
        while (MobilityKeys.DASH.consumeClick()) {
            dashClicked = true;
        }
        boolean dashEdge = dashClicked && !dashWasDown;
        dashWasDown = dashDown;
        if (dashEdge) {
            Dir dir = DashMath.direction(yaw, input.forwardImpulse, input.leftImpulse);
            if (tryMove(player, MobilityMove.DASH, dir, facts)) {
                dashFromGround = facts.has(Flag.GROUNDED);
                DASH.start(dir, tuning.dashTicks());
            }
        }

        // 2. Sustained push. An Epic Fight action (an attack) cuts the dash.
        if (EpicFightBridge.isMovementLocked(player)) {
            DASH.stop();
        }
        Vec3 v = player.getDeltaMovement();
        switch (DASH.step()) {
            case PUSH -> {
                Dir d = DASH.dir();
                // An air dash flies flat. A ground dash keeps gravity, so the player can jump
                // during it and falls off ledges.
                double y = dashFromGround ? v.y : 0;
                player.setDeltaMovement(d.x() * tuning.dashSpeed(), y, d.z() * tuning.dashSpeed());
            }
            case EXIT -> {
                Dir c = DashMath.clampHorizontal(v.x, v.z, tuning.dashExitSpeed());
                player.setDeltaMovement(c.x(), v.y, c.z());
            }
            case IDLE -> {
            }
        }

        // 3. Air control.
        boolean hasInput = input.forwardImpulse != 0F || input.leftImpulse != 0F;
        if (AirControl.allowed(facts, tuning, DASH.active(), hasInput)) {
            Dir a = DashMath.direction(yaw, input.forwardImpulse, input.leftImpulse);
            Vec3 cur = player.getDeltaMovement();
            Dir w = AirControl.steer(cur.x, cur.z,
                    a.x() * tuning.airControlBoost(), a.z() * tuning.airControlBoost(),
                    tuning.airControlMaxSpeed());
            player.setDeltaMovement(w.x(), cur.y, w.z());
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
        // A refused dash stops. The merge only applies within the same flight, and a jump during
        // a ground dash starts a new flight, so a running ground dash stops regardless (D-033).
        if (payload.move() == MobilityMove.DASH && (applied || dashFromGround)) {
            DASH.stop();
        }
    }

    static boolean tryMove(LocalPlayer player, MobilityMove move, Dir dir, MobilityFacts facts) {
        MobilityTuning tuning = ServerConfig.tuning();
        MobilityState state = MobilityAttachments.state(player);
        Decision decision = MobilityRules.decide(move, state, facts, tuning, Side.CLIENT);
        if (!decision.accepted()) {
            return false;
        }
        if (move == MobilityMove.DOUBLE_JUMP) {
            Vec3 v = player.getDeltaMovement();
            player.setDeltaMovement(v.x, tuning.doubleJumpVelocity(), v.z);
            player.playSound(SoundEvents.PHANTOM_FLAP, 0.4F, 1.5F);
        } else if (move == MobilityMove.DASH) {
            // The DashRun moves the player; only the sound is played here.
            player.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 0.6F, 1.4F);
        }
        state.record(move, player.level().getGameTime(), tuning, facts.has(Flag.GROUNDED));
        player.resetFallDistance();
        PacketDistributor.sendToServer(
                new MobilityRequestPayload(move, (float) dir.x(), (float) dir.z(), state.flight()));
        return true;
    }
}
