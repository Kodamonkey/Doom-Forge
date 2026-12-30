package dev.doomforge.mobility.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.doomforge.DoomForge;
import dev.doomforge.anim.client.AnimClock;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.CombatData;
import dev.doomforge.combat.client.ClientForms;
import dev.doomforge.combat.core.CutMatrix.Action;
import dev.doomforge.combat.core.ShiftOrder;
import dev.doomforge.foe.client.ThreatArcs;
import dev.doomforge.mobility.LowBody;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.mobility.core.DashMath;
import dev.doomforge.mobility.core.Dir;
import dev.doomforge.mobility.core.MobilityFacts;
import dev.doomforge.mobility.core.MobilityMove;
import dev.doomforge.mobility.core.PressBuffer;
import dev.doomforge.mobility.core.Push;
import dev.doomforge.mobility.core.Stance;
import dev.doomforge.mobility.core.StanceRules;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * With the new core: the sneak key while running or in a fight, and the slide or the roll it gives the local player.
 * {@link ClientMobility} drives it.
 */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
final class ClientRoll {
    /** The body that has to fit wherever it rolls: somebody crouching, to stand up there. */
    private static final double WIDTH = 0.6;
    private static final double HEIGHT = 1.5;
    /** What is left of the keys while a push moves the player: nothing, but Minecraft still sees them run. */
    private static final float NO_STEP = 1.0E-4F;

    private static final Push PUSH = new Push();
    /** Long enough to wait for the end of a dash that has just begun. */
    private static final PressBuffer PRESS = new PressBuffer(7);
    /** Which of the two, and where the keys pointed when it was asked for. */
    private static MobilityMove wanted = MobilityMove.ROLL;
    private static Dir wish = Dir.ZERO;
    private static boolean listening;
    private static boolean wasDown;
    /** The press that gave one is not a crouch until the key is let go. */
    private static boolean spent;
    /** It was asked for where the feet cannot give it. */
    private static boolean lost;

    private ClientRoll() {
    }

    /** Reads the key. True if it asks for one of them now. */
    static boolean asked(LocalPlayer player, Input input) {
        Minecraft mc = Minecraft.getInstance();
        KeyMapping key = mc.options.keyShift;
        boolean clicked = false;
        while (key.consumeClick()) {
            clicked = true;
        }
        boolean pressed = clicked && !wasDown && listening;
        boolean held = held(mc, key);
        wasDown = held || !mc.options.toggleCrouch().get() && key.isDown();
        listening = true;
        if (spent && held) {
            letGo(key, input); // The keyboard repeats a key that stays down.
        } else {
            spent = false;
        }
        lost = pressed && CombatAttachments.data(player).feet.loses(Action.ROLL, AnimClock.ticks());
        if (lost) {
            pressed = false;
            spent = true;
            letGo(key, input);
        }
        ShiftOrder.Does does = pressed ? order(player, input) : ShiftOrder.Does.CROUCH;
        if (does == ShiftOrder.Does.LANDING_ROLL) {
            ClientTumble.ask(player, DashMath.direction(player.getYRot(), input.forwardImpulse, input.leftImpulse));
        }
        if (ClientTumble.asked(player)) {
            // Minecraft's server works out the fall by itself and is on the ground one tick too soon. Whoever crouches there is
            // stopped as if at an edge, and taken back up if they were going fast: no roll.
            input.shiftKeyDown = false;
        }
        boolean asks = does == ShiftOrder.Does.ROLL || does == ShiftOrder.Does.SLIDE;
        PRESS.tick(asks);
        if (asks) {
            wanted = does == ShiftOrder.Does.SLIDE ? MobilityMove.SLIDE : MobilityMove.ROLL;
            wish = DashMath.direction(player.getYRot(), input.forwardImpulse, input.leftImpulse);
        }
        return asks;
    }

    /** The key was pressed in this tick and there is no roll in it: whoever hangs lets go. */
    static boolean lost() {
        return lost;
    }

    /** Without the new core the key is only Minecraft's. */
    static void ignore() {
        listening = false;
        spent = false;
        PRESS.clear();
    }

    /** Something else was asked of the feet after it. */
    static void forget() {
        PRESS.clear();
    }

    private static ShiftOrder.Does order(LocalPlayer player, Input input) {
        ShiftOrder.Facts facts = new ShiftOrder.Facts();
        facts.onGround = player.onGround();
        facts.gliding = MobilityAttachments.state(player).gliding();
        facts.falling = player.getDeltaMovement().y < 0;
        facts.moving = input.forwardImpulse != 0 || input.leftImpulse != 0;
        facts.sinceFight = CombatAttachments.data(player).feet.sinceFight(AnimClock.ticks());
        facts.sprinting = player.isSprinting();
        facts.warned = ThreatArcs.warned();
        return ShiftOrder.choose(facts);
    }

    /** Starts what was asked for as soon as the hands and the feet let it out. */
    static void tryStart(LocalPlayer player, Input input, MobilityFacts facts) {
        if (!PRESS.waiting()) {
            return;
        }
        input.shiftKeyDown = false;
        CombatData data = CombatAttachments.data(player);
        long now = AnimClock.ticks();
        if (data.guard.loses(Action.ROLL, now)) {
            PRESS.clear();
            return;
        }
        if (data.guard.broken(now) || !ClientForms.lets(player) || !data.feet.lets(Action.ROLL, now, data.combo)
                || !ClientMobility.tryMove(player, wanted, wish, facts)) {
            return;
        }
        PRESS.clear();
        PUSH.start(wish, StanceRules.of(wanted.stance()).speeds());
        spent = true;
        letGo(Minecraft.getInstance().options.keyShift, input);
    }

    /** The one out of a fall, from the next tick on. */
    static void carry(LocalPlayer player, Dir dir) {
        PRESS.clear();
        PUSH.start(dir, StanceRules.of(Stance.ROLL).speeds());
        spent = true;
        letGo(Minecraft.getInstance().options.keyShift, player.input);
    }

    /** Another movement takes its place. */
    static void halt() {
        PUSH.reset();
    }

    static boolean active() {
        return PUSH.active();
    }

    static void reset() {
        PUSH.reset();
        PRESS.clear();
        spent = false;
        wasDown = false;
    }

    /** One tick of the push. */
    static void step(LocalPlayer player, Input input, MobilityFacts facts, double exitSpeed) {
        CombatData data = CombatAttachments.data(player);
        long now = AnimClock.ticks();
        data.feet.check(facts, MobilityAttachments.state(player).airTicks(), now);
        StanceRules rules = StanceRules.of(data.feet.stance(now));
        if (rules.speeds().isEmpty()) {
            PUSH.stop();
        }
        Vec3 v = player.getDeltaMovement();
        switch (PUSH.step()) {
            case PUSH -> {
                holdStill(input);
                double speed = PUSH.speed();
                if (rules.endsOnHit() && (data.combo.buffered() || data.combo.active())) {
                    speed = ClientLunge.shortOf(player, PUSH.dir(), speed);
                }
                Vec3 way = new Vec3(PUSH.dir().x() * speed, 0, PUSH.dir().z() * speed);
                if (!rules.fitsGaps()) {
                    way = fitting(player, way);
                }
                player.setDeltaMovement(way.x, v.y, way.z);
            }
            case EXIT -> {
                Dir c = DashMath.clampHorizontal(v.x, v.z, exitSpeed);
                player.setDeltaMovement(c.x(), v.y, c.z());
            }
            case IDLE -> {
            }
        }
    }

    /** The keys do not add their step to a push. */
    static void holdStill(Input input) {
        input.forwardImpulse *= NO_STEP;
        input.leftImpulse *= NO_STEP;
    }

    /** As far as that body would get, on this floor or a step higher: the low one would fit under more. */
    private static Vec3 fitting(LocalPlayer player, Vec3 way) {
        Vec3 at = player.position();
        AABB body = new AABB(at.x - WIDTH / 2, at.y, at.z - WIDTH / 2, at.x + WIDTH / 2, at.y + HEIGHT, at.z + WIDTH / 2);
        Vec3 here = Entity.collideBoundingBox(player, way, body, player.level(), List.of());
        AABB higher = body.move(0, player.maxUpStep(), 0);
        if (!player.level().noCollision(player, higher)) {
            return here;
        }
        Vec3 above = Entity.collideBoundingBox(player, way, higher, player.level(), List.of());
        return above.horizontalDistanceSqr() > here.horizontalDistanceSqr() ? above : here;
    }

    /** The key itself, whatever Minecraft makes of it: with the option to toggle, it stays on after it is let go. */
    private static boolean held(Minecraft mc, KeyMapping key) {
        return key.getKey().getType() == InputConstants.Type.KEYSYM && !key.isUnbound()
                && InputConstants.isKeyDown(mc.getWindow().getWindow(), key.getKey().getValue());
    }

    private static void letGo(KeyMapping key, Input input) {
        if (key.isDown()) {
            key.setDown(false);
        }
        if (key.isDown()) {
            key.setDown(true); // With the option to toggle, one more press turns it off.
        }
        input.shiftKeyDown = false;
    }

    /** The box follows the feet: this player's by their own count, the others' by what the server says. */
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide()) {
            return;
        }
        if (player == Minecraft.getInstance().player) {
            LowBody.set(player, CombatAttachments.data(player).feet.low(AnimClock.ticks()));
        } else {
            LowBody.fit(player);
        }
    }
}
