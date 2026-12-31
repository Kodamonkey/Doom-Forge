package dev.doomforge.mobility.client;

import dev.doomforge.DoomForge;
import dev.doomforge.anim.client.AnimClock;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.Plunge;
import dev.doomforge.combat.client.ClientCombat;
import dev.doomforge.combat.client.ClientForms;
import dev.doomforge.combat.client.ClientLift;
import dev.doomforge.combat.client.ClientPlunge;
import dev.doomforge.combat.core.ComboState;
import dev.doomforge.combat.core.CutMatrix.Action;
import dev.doomforge.combat.core.Footwork;
import dev.doomforge.combat.core.Move;
import dev.doomforge.combat.core.MoveSpec;
import dev.doomforge.config.ClientConfig;
import dev.doomforge.config.PlungeConfig;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.mobility.FactsReader;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.mobility.RollSounds;
import dev.doomforge.mobility.WallFinder;
import dev.doomforge.mobility.core.AirControl;
import dev.doomforge.mobility.core.DashJump;
import dev.doomforge.mobility.core.DashMath;
import dev.doomforge.mobility.core.DashRun;
import dev.doomforge.mobility.core.Decision;
import dev.doomforge.mobility.core.Dir;
import dev.doomforge.mobility.core.Flag;
import dev.doomforge.mobility.core.GroundMotion;
import dev.doomforge.mobility.core.JumpGrace;
import dev.doomforge.mobility.core.MobilityMove;
import dev.doomforge.mobility.core.MobilityRules;
import dev.doomforge.mobility.core.MobilityState;
import dev.doomforge.mobility.core.MobilityFacts;
import dev.doomforge.mobility.core.MobilityTuning;
import dev.doomforge.mobility.core.PressBuffer;
import dev.doomforge.mobility.core.RejectReason;
import dev.doomforge.mobility.core.Side;
import dev.doomforge.mobility.core.Stance;
import dev.doomforge.mobility.core.StanceRules;
import dev.doomforge.mobility.core.Wall;
import dev.doomforge.mobility.core.WallJump;
import dev.doomforge.mobility.net.LateJumpPayload;
import dev.doomforge.mobility.net.MobilityRejectedPayload;
import dev.doomforge.mobility.net.MobilityRequestPayload;
import dev.doomforge.stamina.Stamina;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent.LivingJumpEvent;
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
    /** A jump pressed up to this many ticks early still comes out: as long as a dash lasts. */
    private static final PressBuffer JUMP = new PressBuffer(6);
    private static final PressBuffer DASH_PRESS = new PressBuffer(4);
    private static final PressBuffer NEW_CORE_DASH_PRESS = new PressBuffer(6);
    /** With the new core: a jump pressed just before the ground, or while the feet hold it back, comes out on its own. */
    private static final PressBuffer HOP = new PressBuffer(6);
    private static final ClientGlide GLIDE = new ClientGlide();
    /** The wall just jumped off, and for how long keys that go back into it do nothing. */
    private static Wall leftWall;
    private static int leavingWall;

    /** What is left each tick of the way a plunge was going. */
    private static final double PLUNGE_DRIFT = 0.75;

    private ClientMobility() {
    }

    /** Static state must not leak into the next world. */
    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        DASH.reset();
        dashFromGround = false;
        jumpWasDown = false;
        dashWasDown = false;
        JUMP.clear();
        DASH_PRESS.clear();
        NEW_CORE_DASH_PRESS.clear();
        HOP.clear();
        ClientRoll.reset();
        ClientTumble.reset();
        ClientLunge.reset();
        ClientFlight.reset();
        ClientLedge.reset();
        ClientAdvance.reset();
        GLIDE.reset();
        leavingWall = 0;
    }

    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || event.getEntity() != player) {
            return;
        }
        // Read the key, not event.getInput().jumping: another mod may clear the latter for a while,
        // which would fake a rising edge when it stops.
        ClientAdvance.forget(player);
        boolean down = mc.options.keyJump.isDown();
        boolean risingEdge = down && !jumpWasDown;
        jumpWasDown = down;
        if (MobilityAttachments.state(player).plunging() && !dashesOut(player, risingEdge)) {
            fallStraight(player);
            return;
        }
        if (ClientForms.crosses(player)) {
            // It carries the player, also over a gap: they are not falling, and no jump would lift them.
            risingEdge = false;
            JUMP.clear();
            HOP.clear();
        }
        MobilityFacts facts = FactsReader.read(player);
        MobilityTuning tuning = ServerConfig.tuning();
        Input input = event.getInput();
        float yaw = player.getYRot();
        if (leavingWall > 0) {
            leavingWall--;
        }

        boolean newCore = ServerConfig.newCore();
        PressBuffer dashPress = newCore ? NEW_CORE_DASH_PRESS : DASH_PRESS;
        if (!newCore) {
            ClientRoll.ignore();
        } else {
            if (ClientRoll.asked(player, input)) {
                dashPress.clear();
            }
            if (risingEdge) {
                ClientRoll.forget();
                dashPress.clear();
            }
            if (ClientLift.takes(player, input, risingEdge, down)) {
                risingEdge = false;
                down = false;
            } else if (ClientLedge.takes(player, input, facts, risingEdge, down)) {
                HOP.clear();
                JUMP.clear(); // One pressed before the edge would jump off it.
                risingEdge = false;
                down = false;
            } else if (forgiven(player, input, risingEdge)) {
                risingEdge = false;
            }
            ClientTumble.tell(player);
        }

        // A press on the ground is Minecraft's own jump, and in water or on a ladder it swims or climbs.
        JUMP.tick(risingEdge);
        if (FactsReader.groundedForTick(player)) {
            JUMP.clear();
        }
        if (JUMP.waiting() && jumpInAir(player, facts, DashMath.direction(yaw, input.forwardImpulse, input.leftImpulse))) {
            JUMP.clear();
        }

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
        dashPress.tick(dashEdge);
        if (dashEdge) {
            ClientRoll.forget();
        }
        if (newCore) {
            ClientRoll.tryStart(player, input, facts);
        }
        if (dashPress.waiting() && ClientForms.lets(player) && !(ClientLedge.active()
                && CombatAttachments.data(player).feet.holds(Action.DASH, AnimClock.ticks()))) {
            Dir dir = DashMath.direction(yaw, input.forwardImpulse, input.leftImpulse);
            Decision decision = decide(player, MobilityMove.DASH, facts);
            if (decision.accepted()) {
                perform(player, MobilityMove.DASH, dir, facts, decision);
                dashFromGround = facts.has(Flag.GROUNDED);
                DASH.start(dir, tuning.dashTicks());
            }
            // Only worth waiting for if time is all that is missing.
            if (decision.reason() != RejectReason.TOO_SOON && decision.reason() != RejectReason.LOCKED) {
                dashPress.clear();
            }
        }

        // 2. Sustained push. Whatever locks the movement cuts the dash.
        if (facts.has(Flag.MOVEMENT_LOCKED)) {
            DASH.stop();
            ClientLunge.stop();
            ClientFlight.reset();
        }
        Vec3 v = player.getDeltaMovement();
        switch (DASH.step()) {
            case PUSH -> {
                Dir d = DASH.dir();
                // An air dash flies flat. A ground dash keeps gravity, so the player can jump
                // during it and falls off ledges.
                double y = dashFromGround ? v.y : 0;
                double speed = tuning.dashSpeed();
                ComboState combo = CombatAttachments.data(player).combo;
                if (newCore && (combo.buffered() || combo.active() && combo.move() == Move.DASH)) {
                    ClientRoll.holdStill(input); // The key would carry the player past where the push stops.
                    speed = ClientLunge.shortOf(player, d, speed);
                }
                player.setDeltaMovement(d.x() * speed, y, d.z() * speed);
            }
            case EXIT -> {
                double kept = MobilityAttachments.state(player).momentum() ? tuning.moves().dashJumpFactor() : 1;
                Dir c = DashMath.clampHorizontal(v.x, v.z, tuning.dashExitSpeed() * kept);
                player.setDeltaMovement(c.x(), v.y, c.z());
            }
            case IDLE -> {
            }
        }
        ClientRoll.step(player, input, facts, tuning.dashExitSpeed());
        ClientLunge.step(player, input, tuning.dashExitSpeed());
        ClientForms.step(player, input);
        if (newCore) {
            ClientLedge.step(player, input);
        }
        ClientFlight.step(player, input);

        // 3. The wings, once nothing else wants the key.
        GLIDE.tick(player, FactsReader.read(player), risingEdge, down, pushed());

        // 4. Ground and air movement: see onMovementInputLate.
    }

    /** Some push of ours moves the player, and not the keys. */
    private static boolean pushed() {
        return DASH.active() || ClientRoll.active() || ClientLunge.active() || ClientFlight.active() || ClientForms.moves() || ClientLedge.active();
    }

    /** Whatever was pushing the player stops: something else is about to. */
    public static void halt() {
        DASH.reset();
        ClientRoll.halt();
        ClientLunge.reset();
        ClientFlight.reset();
    }

    /** The keys do not add their step to a push. */
    public static void holdStill(Input input) {
        ClientRoll.holdStill(input);
    }

    /**
     * With the new core, whether a press in the air is still Minecraft's own jump: just off an edge it comes out now,
     * and just over the ground, on landing. A roll holds a jump back in the same way.
     */
    private static boolean forgiven(LocalPlayer player, Input input, boolean pressed) {
        Footwork feet = CombatAttachments.data(player).feet;
        boolean held = feet.holds(Action.JUMP, AnimClock.ticks());
        boolean grounded = FactsReader.groundedForTick(player);
        double falls = JumpGrace.fallAhead(player.getDeltaMovement().y);
        boolean landing = !grounded && falls > 0 && !player.getAbilities().flying
                && !player.level().noCollision(player, player.getBoundingBox().expandTowards(0, -falls, 0));
        HOP.tick(pressed && (landing || held));
        if (held) {
            input.jumping = false;
            return pressed;
        }
        if (grounded) {
            if (HOP.waiting()) {
                HOP.clear();
                input.jumping = true;
            }
            return false;
        }
        if (pressed && !player.getAbilities().flying && JumpGrace.offTheEdge(
                MobilityAttachments.state(player).airTicks(), player.getDeltaMovement().y, feet.jumping())) {
            HOP.clear();
            player.jumpFromGround();
            PacketDistributor.sendToServer(new LateJumpPayload());
            return true;
        }
        return pressed && landing;
    }

    /**
     * With the new core, the strike of a dash carries the player on instead of what was left of its push. Called once
     * the player has moved in this tick: if that was the dash, it already was the first of {@code speeds}.
     */
    public static void lunge(LocalPlayer player, List<Double> speeds) {
        if (speeds.isEmpty()) {
            return;
        }
        ClientLunge.start(player, DASH.active() ? speeds.subList(1, speeds.size()) : speeds, DASH.active() && !dashFromGround);
        DASH.reset();
    }

    /** With the new core, the critical on somebody open walks up to them, in place of whatever else moved the player. */
    public static void lungeAt(LocalPlayer player, LivingEntity foe, List<Double> speeds) {
        if (speeds.isEmpty()) {
            return;
        }
        DASH.reset();
        ClientRoll.halt();
        ClientLunge.startCarefully(player, foe, speeds);
    }

    /** With the new core, a silent strike takes the player through the air to somebody, in so many ticks. */
    public static void flyTo(LocalPlayer player, LivingEntity foe, int ticks) {
        halt();
        ClientFlight.start(player, foe, ticks);
    }

    /** With the new core, a strike of the chain steps forward with whoever walks forward. */
    public static void advance(LocalPlayer player, MoveSpec strike) {
        if (Minecraft.getInstance().options.keyUp.isDown() && !strike.push().isEmpty()) {
            ClientAdvance.start(player, strike);
        }
    }

    public static void stopLunge() {
        ClientLunge.stop();
        ClientFlight.reset();
        ClientAdvance.stop();
    }

    /**
     * With the new core, a dash still comes out of a plunge if there is one left, and a jump is kept for the ground.
     *
     * @return whether the plunge is over, with the press still to be answered
     */
    private static boolean dashesOut(LocalPlayer player, boolean jumps) {
        if (!ServerConfig.newCore()) {
            return false;
        }
        HOP.tick(jumps);
        ClientRoll.ignore(); // Lost.
        boolean clicked = false;
        while (MobilityKeys.DASH.consumeClick()) {
            clicked = true;
        }
        boolean pressed = clicked && !dashWasDown;
        dashWasDown = MobilityKeys.DASH.isDown();
        if (!pressed || !ClientForms.lets(player)
                || !decide(player, MobilityMove.DASH, FactsReader.read(player).unlocked()).accepted()) {
            return false;
        }
        Plunge.giveUp(player);
        NEW_CORE_DASH_PRESS.tick(true);
        return true;
    }

    /** A plunge: nothing the keys ask for happens until the ground. */
    private static void fallStraight(LocalPlayer player) {
        JUMP.clear();
        DASH_PRESS.clear();
        NEW_CORE_DASH_PRESS.clear();
        while (MobilityKeys.DASH.consumeClick()) {
            // Not kept for later.
        }
        dashWasDown = MobilityKeys.DASH.isDown();
        Vec3 v = player.getDeltaMovement();
        player.setDeltaMovement(v.x * PLUNGE_DRIFT, -PlungeConfig.tuning().speed(), v.z * PLUNGE_DRIFT);
    }

    /** The wall jump goes first; a double jump is there anywhere else. */
    private static boolean jumpInAir(LocalPlayer player, MobilityFacts facts, Dir wish) {
        MobilityTuning tuning = ServerConfig.tuning();
        MobilityState state = MobilityAttachments.state(player);
        Wall wall = WallJump.pick(WallFinder.around(player, tuning.moves().wallReach()), state.lastWall(), wish);
        return wall != null && tryMove(player, MobilityMove.WALL_JUMP, wall.normal(), facts.withWall(wall))
                || tryMove(player, MobilityMove.DOUBLE_JUMP, Dir.ZERO, facts);
    }

    /** Minecraft's own jump, right after it: out of a dash it keeps more speed. */
    @SubscribeEvent
    public static void onJump(LivingJumpEvent event) {
        if (!(event.getEntity() instanceof LocalPlayer player) || player != Minecraft.getInstance().player) {
            return;
        }
        if (CombatAttachments.data(player).feet.stance(AnimClock.ticks()) == Stance.SLIDE) {
            ClientRoll.halt(); // The jump keeps the way: there is nothing to brake.
        }
        CombatAttachments.data(player).jumped(AnimClock.ticks());
        MobilityTuning tuning = ServerConfig.tuning();
        double factor = tuning.moves().dashJumpFactor();
        boolean offTumble = MobilityAttachments.state(player).offTumble(player.level().getGameTime(), 0);
        if (!MobilityAttachments.state(player).jumped(player.level().getGameTime(), tuning, 0) || factor <= 1) {
            return;
        }
        if (offTumble) {
            DASH.reset();
            ClientRoll.halt(); // Its end would hold this jump back.
        }
        if (!DASH.active()) { // else the push goes on, and its end keeps the speed
            Vec3 v = player.getDeltaMovement();
            Dir w = DashJump.launch(v.x, v.z, offTumble ? ClientTumble.dir() : DASH.dir(), tuning.dashExitSpeed(), factor);
            player.setDeltaMovement(w.x(), v.y, w.z());
        }
        player.playSound(SoundEvents.PHANTOM_FLAP, 0.4F, 1.15F);
        MobilityGestures.dashJump(player);
    }

    /**
     * 4. The glide, responsive ground movement (D-035) and air control (D-036).
     *
     * <p>A second listener at the lowest priority, so it runs after onMovementInput (after the dash
     * step) and after other mods' listeners on this event, which can rewrite the input.
     * It has to run inside this event: LocalPlayer.aiStep fires it, then scales the impulses by 0.2
     * for item use, and then LivingEntity.aiStep jumps and travels. No later client hook comes before
     * travel, so the velocity is set here and the remaining vanilla steps are reproduced exactly.
     * getSpeed() already holds the value travel will use: Player.aiStep sets it after travel, for
     * the next tick.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onMovementInputLate(MovementInputUpdateEvent event) {
        steer(event);
        if (event.getEntity() instanceof LocalPlayer player && player == Minecraft.getInstance().player) {
            ClientAdvance.step(player, event.getInput(), pushed());
        }
    }

    private static void steer(MovementInputUpdateEvent event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || event.getEntity() != player || mc.getCameraEntity() != player
                || player.isDeadOrDying() || player.isSleeping()) {
            return;
        }
        boolean groundOn = ClientConfig.responsiveGroundMovement();
        boolean airOn = ClientConfig.responsiveAirMovement();
        MobilityState state = MobilityAttachments.state(player);
        if (!groundOn && !airOn && !state.gliding()) {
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
            if (!GroundMotion.allowed(facts, pushed(), player.hurtTime > 0, FactsReader.stuckInBlock(player),
                    player.shouldDiscardFriction(), friction, FactsReader.groundSpeedFactor(player))) {
                return;
            }
            Dir a = GroundMotion.inputVector(strafe, up, forward,
                    GroundMotion.acceleration(speed, friction), sin, cos);
            GroundMotion.respond(v.x, v.y, v.z, a, speed)
                    .ifPresent(w -> player.setDeltaMovement(w.x(), v.y, w.z()));
            return;
        }

        // Player.getFlyingSpeed when not flying; sprinting ends later this tick without forward input.
        float flyingSpeed = player.isSprinting() && forward > 1.0E-5F ? 0.025999999F : 0.02F;
        Dir airAccel = GroundMotion.inputVector(strafe, up, forward, flyingSpeed, sin, cos);
        if (state.gliding()) {
            ClientGlide.carry(player, airAccel, Math.hypot(airAccel.x(), airAccel.z()));
            return;
        }
        if (!airOn) {
            return;
        }
        boolean hasInput = strafe * strafe + up * up + forward * forward >= 1.0E-7F;
        // Knockback is left alone in the air too, so a hit still pushes.
        if (player.hurtTime > 0 || !AirControl.allowed(facts, pushed(), hasInput)) {
            return;
        }
        Dir groundAccel = GroundMotion.inputVector(strafe, up, forward,
                GroundMotion.acceleration(speed, GroundMotion.DEFAULT_FRICTION), sin, cos);
        MobilityTuning tuning = ServerConfig.tuning();
        double faster = state.momentum() ? tuning.moves().dashJumpFactor() : 1;
        double target = AirControl.targetSpeed(faster * Math.hypot(groundAccel.x(), groundAccel.z()),
                Math.hypot(airAccel.x(), airAccel.z()));
        Dir to = leavingWall > 0 ? WallJump.steer(groundAccel, leftWall) : groundAccel;
        Dir w = AirControl.steer(v.x, v.z, to.x(), to.z(), target, tuning.airResponsiveness());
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
        boolean applied = state.applyRejection(payload.flight(), payload.airJumpsUsed(), payload.airDashesUsed(),
                payload.wallJumpsUsed());
        // A refused dash stops. The merge only applies within the same flight, and a jump during
        // a ground dash starts a new flight, so a running ground dash stops regardless (D-033).
        if (payload.move().onlyOnGround()) {
            CombatAttachments.data(player).feet.refused();
            MobilityGestures.rollRefused(player);
        } else if (payload.move().ofTheHands()) {
            ClientLedge.refused(player, payload.move());
        } else if (payload.move() == MobilityMove.DASH && (applied || dashFromGround)) {
            CombatAttachments.data(player).feet.refused();
            DASH.stop();
            MobilityGestures.dashRefused(player);
        } else if (payload.move() == MobilityMove.GLIDE) {
            GLIDE.onRefused(player, payload.reason());
        } else if (payload.move() == MobilityMove.PLUNGE) {
            ClientPlunge.refused(player);
        } else if (payload.move() != MobilityMove.DASH) {
            MobilityGestures.leapRefused(player);
        }
    }

    /** Performs the move if the rules allow it. {@code dir} is where a dash goes, or the way out of a wall. */
    public static boolean tryMove(LocalPlayer player, MobilityMove move, Dir dir, MobilityFacts facts) {
        Decision decision = decide(player, move, facts);
        if (decision.accepted()) {
            perform(player, move, dir, facts, decision);
        }
        return decision.accepted();
    }

    private static Decision decide(LocalPlayer player, MobilityMove move, MobilityFacts facts) {
        return MobilityRules.decide(move, MobilityAttachments.state(player), facts, ServerConfig.tuning(), Side.CLIENT);
    }

    private static void perform(LocalPlayer player, MobilityMove move, Dir dir, MobilityFacts facts, Decision decision) {
        MobilityTuning tuning = ServerConfig.tuning();
        MobilityState state = MobilityAttachments.state(player);
        if (move == MobilityMove.DASH || move.onlyOnGround()) {
            ClientCombat.aboutToCut(CombatAttachments.data(player), AnimClock.ticks());
            ClientForms.cut(player);
        }
        // The server takes it off too; this only keeps the bar from lagging behind the key.
        if (StanceRules.of(move.stance()).tires() || !move.onlyOnGround()) {
            Stamina.state(player).spend(decision.staminaCost(), Stamina.tuning(player));
        } else {
            Stamina.state(player).take(decision.staminaCost(), 0, Stamina.tuning(player));
        }
        if (ServerConfig.newCore()) {
            CombatAttachments.data(player).moved(move, AnimClock.ticks(), tuning.dashTicks(), 0);
            ClientRoll.halt();
            ClientLunge.reset();
            ClientFlight.reset();
        }
        Vec3 v = player.getDeltaMovement();
        switch (move) {
            case DOUBLE_JUMP -> {
                player.setDeltaMovement(v.x, tuning.doubleJumpVelocity(), v.z);
                player.playSound(SoundEvents.PHANTOM_FLAP, 0.4F, 1.5F);
                MobilityGestures.doubleJump(player);
            }
            case DASH -> {
                // The DashRun moves the player; only the sound and the gesture start here.
                player.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 0.6F, 1.4F);
                MobilityGestures.dash(player, dir);
            }
            case WALL_JUMP -> {
                DASH.reset(); // The wall already stopped it; its end would hold this jump back.
                leftWall = facts.wall();
                leavingWall = tuning.moves().wallSteerTicks();
                Dir w = WallJump.launch(v.x, v.z, leftWall, tuning.moves().wallJumpPush());
                player.setDeltaMovement(w.x(), tuning.moves().wallJumpUp(), w.z());
                BlockPos pos = WallFinder.block(player, leftWall);
                SoundType type = player.level().getBlockState(pos).getSoundType(player.level(), pos, player);
                player.playSound(type.getHitSound(), 0.7F * type.getVolume(), 0.8F * type.getPitch());
                player.playSound(SoundEvents.PHANTOM_FLAP, 0.3F, 1.8F);
                MobilityGestures.wallJump(player, leftWall.normal());
            }
            case ROLL -> {
                DASH.reset(); // Its push is over; only the braking was left.
                RollSounds.play(player);
                MobilityGestures.roll(player, dir);
            }
            case SLIDE -> {
                DASH.reset();
                RollSounds.play(player);
                MobilityGestures.slide(player);
            }
            case LEDGE, CLIMB_UP, VAULT -> {
                DASH.reset();
                ClientLedge.begins(player, move, facts);
            }
            case LEDGE_JUMP -> {
                leftWall = state.grip().held().wall();
                leavingWall = tuning.moves().wallSteerTicks();
                ClientLedge.begins(player, move, facts);
            }
            case GLIDE -> player.playSound(SoundEvents.PHANTOM_FLAP, 0.5F, 0.7F);
            case PLUNGE -> {
                DASH.reset();
                state.startPlunge(player.getY(), player.fallDistance);
                player.setDeltaMovement(v.x * PLUNGE_DRIFT, -PlungeConfig.tuning().speed(), v.z * PLUNGE_DRIFT);
            }
        }
        state.record(move, facts, tuning);
        if (move == MobilityMove.PLUNGE && ServerConfig.newCore()) {
            state.rested();
        }
        player.resetFallDistance();
        PacketDistributor.sendToServer(
                new MobilityRequestPayload(move, (float) dir.x(), (float) dir.z(), state.flight(), AnimClock.ticks()));
    }
}
