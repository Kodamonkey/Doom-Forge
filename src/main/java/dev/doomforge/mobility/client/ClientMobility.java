package dev.doomforge.mobility.client;

import dev.doomforge.DoomForge;
import dev.doomforge.config.ClientConfig;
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
import dev.doomforge.mobility.core.GroundMotion;
import dev.doomforge.mobility.core.MobilityMove;
import dev.doomforge.mobility.core.MobilityRules;
import dev.doomforge.mobility.core.MobilityState;
import dev.doomforge.mobility.core.MobilityFacts;
import dev.doomforge.mobility.core.MobilityTuning;
import dev.doomforge.mobility.core.Side;
import dev.doomforge.mobility.net.MobilityRejectedPayload;
import dev.doomforge.mobility.net.MobilityRequestPayload;
import dev.doomforge.stamina.Stamina;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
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

        // 3. Ground and air movement: see onMovementInputLate.
    }

    /**
     * 3. Responsive ground movement (D-035) and air control (D-036).
     *
     * <p>A second listener at the lowest priority, so it runs after onMovementInput (after the dash
     * step) and after Epic Fight's own listener on this event, which can zero or rewrite the input.
     * It has to run inside this event: LocalPlayer.aiStep fires it, then scales the impulses by 0.2
     * for item use, and then LivingEntity.aiStep jumps and travels. No later client hook comes before
     * travel, so the velocity is set here and the remaining vanilla steps are reproduced exactly.
     * getSpeed() already holds the value travel will use: Player.aiStep sets it after travel, for
     * the next tick.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onMovementInputLate(MovementInputUpdateEvent event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || event.getEntity() != player || mc.getCameraEntity() != player
                || player.isDeadOrDying() || player.isSleeping()) {
            return;
        }
        boolean groundOn = ClientConfig.responsiveGroundMovement();
        boolean airOn = ClientConfig.responsiveAirMovement();
        if (!groundOn && !airOn) {
            return;
        }
        MobilityFacts facts = FactsReader.read(player);
        Input input = event.getInput();
        // The impulses exactly as travel will see them: x0.2 while using an item (LocalPlayer.aiStep,
        // after this event), then x0.98 (LivingEntity.aiStep). Sneaking is already in the impulses.
        float itemScale = player.isUsingItem() && !player.isPassenger() ? 0.2F : 1.0F;
        float strafe = input.leftImpulse * itemScale * 0.98F;
        float forward = input.forwardImpulse * itemScale * 0.98F;
        float up = player.yya * 0.98F;
        // Entity.getInputVector rotates by the body yaw with Mth's sine table.
        float yawRad = player.getYRot() * (float) (Math.PI / 180.0);
        double sin = Mth.sin(yawRad);
        double cos = Mth.cos(yawRad);
        float speed = player.getSpeed();
        Vec3 v = player.getDeltaMovement();

        if (facts.has(Flag.GROUNDED)) {
            if (!groundOn) {
                return;
            }
            float friction = FactsReader.groundFriction(player);
            if (!GroundMotion.allowed(facts, DASH.active(), player.hurtTime > 0, FactsReader.stuckInBlock(player),
                    player.shouldDiscardFriction(), friction, FactsReader.groundSpeedFactor(player))) {
                return;
            }
            Dir a = GroundMotion.inputVector(strafe, up, forward,
                    GroundMotion.acceleration(speed, friction), sin, cos);
            GroundMotion.respond(v.x, v.y, v.z, a, speed)
                    .ifPresent(w -> player.setDeltaMovement(w.x(), v.y, w.z()));
            return;
        }

        if (!airOn) {
            return;
        }
        boolean hasInput = strafe * strafe + up * up + forward * forward >= 1.0E-7F;
        // Knockback is left alone in the air too, so a hit still pushes.
        if (player.hurtTime > 0 || !AirControl.allowed(facts, ServerConfig.tuning(), DASH.active(), hasInput)) {
            return;
        }
        Dir groundAccel = GroundMotion.inputVector(strafe, up, forward,
                GroundMotion.acceleration(speed, GroundMotion.DEFAULT_FRICTION), sin, cos);
        // Player.getFlyingSpeed when not flying; sprinting ends later this tick without forward input.
        float flyingSpeed = player.isSprinting() && forward > 1.0E-5F ? 0.025999999F : 0.02F;
        Dir airAccel = GroundMotion.inputVector(strafe, up, forward, flyingSpeed, sin, cos);
        double target = AirControl.targetSpeed(Math.hypot(groundAccel.x(), groundAccel.z()),
                Math.hypot(airAccel.x(), airAccel.z()));
        Dir w = AirControl.steer(v.x, v.z, groundAccel.x(), groundAccel.z(), target,
                ServerConfig.tuning().airResponsiveness());
        player.setDeltaMovement(w.x(), v.y, w.z());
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
            MobilityGestures.dashRefused(player);
        } else if (payload.move() == MobilityMove.DOUBLE_JUMP) {
            MobilityGestures.doubleJumpRefused(player);
        }
    }

    static boolean tryMove(LocalPlayer player, MobilityMove move, Dir dir, MobilityFacts facts) {
        MobilityTuning tuning = ServerConfig.tuning();
        MobilityState state = MobilityAttachments.state(player);
        Decision decision = MobilityRules.decide(move, state, facts, tuning, Side.CLIENT);
        if (!decision.accepted()) {
            return false;
        }
        // The server takes it off too; this only keeps the bar from lagging behind the key.
        Stamina.state(player).spend(decision.staminaCost(), ServerConfig.stamina());
        if (move == MobilityMove.DOUBLE_JUMP) {
            Vec3 v = player.getDeltaMovement();
            player.setDeltaMovement(v.x, tuning.doubleJumpVelocity(), v.z);
            player.playSound(SoundEvents.PHANTOM_FLAP, 0.4F, 1.5F);
            MobilityGestures.doubleJump(player);
        } else if (move == MobilityMove.DASH) {
            // The DashRun moves the player; only the sound and the gesture start here.
            player.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 0.6F, 1.4F);
            MobilityGestures.dash(player, dir);
        }
        state.record(move, player.level().getGameTime(), tuning, facts.has(Flag.GROUNDED));
        player.resetFallDistance();
        PacketDistributor.sendToServer(
                new MobilityRequestPayload(move, (float) dir.x(), (float) dir.z(), state.flight()));
        return true;
    }
}
