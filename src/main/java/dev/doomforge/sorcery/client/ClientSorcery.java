package dev.doomforge.sorcery.client;

import dev.doomforge.DoomForge;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.sorcery.ArcaneBolt;
import dev.doomforge.sorcery.SorceryAttachments;
import dev.doomforge.sorcery.SorceryFacts;
import dev.doomforge.sorcery.SorceryParticles;
import dev.doomforge.sorcery.SorcerySounds;
import dev.doomforge.sorcery.SpellClips;
import dev.doomforge.sorcery.core.BoltMath;
import dev.doomforge.sorcery.core.CastDecision;
import dev.doomforge.sorcery.core.CastRules;
import dev.doomforge.sorcery.core.SorceryTuning;
import dev.doomforge.sorcery.core.Spell;
import dev.doomforge.sorcery.net.SorceryAction;
import dev.doomforge.sorcery.net.SorceryRejectedPayload;
import dev.doomforge.sorcery.net.SorceryRequestPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Vector3f;

/**
 * Sorcery keys on the client. It checks the rules against its synced copy of the essence to answer
 * at once, then asks the server. It never charges or records anything locally: the real state comes
 * back through the attachment sync.
 */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class ClientSorcery {
    private static final float FIZZLE_VOLUME = 0.3F;
    /** Dust points of the charge circle added each tick; they rotate so the ring fills in. */
    private static final int CIRCLE_POINTS_PER_TICK = 3;
    private static final double CIRCLE_MIN_RADIUS = 0.05;
    private static final double CIRCLE_MAX_RADIUS = 0.3;

    /** Key states at the previous tick, for rising-edge detection. */
    private static boolean repulsionWasDown;
    private static boolean aegisWasDown;
    private static boolean boltWasDown;
    /** True between an accepted bolt key press and its release or cancel. */
    private static boolean charging;
    /** Ticks since the bolt charge started. */
    private static int heldTicks;
    /** Client ticks since the last accepted local cast; drives the essence bar's visibility. */
    private static int ticksSinceCast = Integer.MAX_VALUE;
    /** Accepted local casts. Never reset: only a change in it means something. */
    private static int castCount;

    private ClientSorcery() {
    }

    public static int ticksSinceCast() {
        return ticksSinceCast;
    }

    /** True while the bolt key is held and its charge grows. */
    public static boolean chargingBolt() {
        return charging;
    }

    /** Goes up by one with every cast accepted here, so the combo can notice a new one. */
    public static int castCount() {
        return castCount;
    }

    /** Static state must not leak into the next world. */
    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        repulsionWasDown = false;
        aegisWasDown = false;
        boltWasDown = false;
        charging = false;
        heldTicks = 0;
        ticksSinceCast = Integer.MAX_VALUE;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (ticksSinceCast < Integer.MAX_VALUE) {
            ticksSinceCast++;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        // Same edge rule as the dash (ClientMobility): a real click while the key was up at the
        // previous tick. Held-key auto-repeat and the re-sync of held keys after a screen closes do
        // not cast. The click queue is drained every tick so it never piles up.
        boolean down = SorceryKeys.REPULSION.isDown();
        boolean clicked = false;
        while (SorceryKeys.REPULSION.consumeClick()) {
            clicked = true;
        }
        boolean edge = clicked && !repulsionWasDown;
        repulsionWasDown = down;

        boolean aegisDown = SorceryKeys.AEGIS.isDown();
        boolean aegisClicked = false;
        while (SorceryKeys.AEGIS.consumeClick()) {
            aegisClicked = true;
        }
        boolean aegisEdge = aegisClicked && !aegisWasDown;
        aegisWasDown = aegisDown;

        boolean boltDown = SorceryKeys.BOLT.isDown();
        boolean boltClicked = false;
        while (SorceryKeys.BOLT.consumeClick()) {
            boltClicked = true;
        }
        boolean boltEdge = boltClicked && !boltWasDown;
        boltWasDown = boltDown;

        if (player == null || mc.screen != null) {
            // Opening a screen cancels a charge; so does leaving the world (silently).
            if (charging) {
                cancelCharge(player);
            }
            return;
        }
        if (edge) {
            tryCast(player, Spell.REPULSION);
        }
        if (aegisEdge) {
            tryCast(player, Spell.AEGIS);
        }
        if (charging) {
            heldTicks++;
            if (!boltDown) {
                releaseBolt(player);
            } else if (BoltMath.cancelled(heldTicks, ServerConfig.sorcery())) {
                cancelCharge(player);
            } else {
                drawChargeCircle(player);
            }
        } else if (boltEdge) {
            startCharge(player);
            if (charging && !boltDown) {
                // Pressed and released within one tick: a quick tap fires with no charge.
                releaseBolt(player);
            }
        }
    }

    /** Network handler for a refused cast. Runs on the main thread, on a client only. */
    public static void onRejected(SorceryRejectedPayload payload) {
        if (payload.spell() == null || payload.reason() == null) {
            return;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            fizzle(player);
        }
        // The server refused the bolt: drop a charge in progress too (the fizzle above is enough). A
        // refused aegis or repulsion must not cut short a bolt charge started after it.
        if (payload.spell() == Spell.BOLT) {
            charging = false;
            heldTicks = 0;
            if (player != null) {
                SpellGestures.giveUp(player, Spell.BOLT);
            }
        }
    }

    /** Key down: check that a bolt could be cast at all, then tell the server the charge started. */
    private static void startCharge(LocalPlayer player) {
        CastDecision decision = CastRules.decide(Spell.BOLT, 0, SorceryAttachments.state(player),
                SorceryFacts.read(player), ServerConfig.sorcery());
        if (!decision.accepted()) {
            fizzle(player);
            return;
        }
        charging = true;
        heldTicks = 0;
        SpellGestures.charge(player, Spell.BOLT);
        PacketDistributor.sendToServer(new SorceryRequestPayload(SorceryAction.START_CHARGE, Spell.BOLT, 0, 0, 0, 0));
    }

    /** Key up: re-check with the reached charge and fire along the camera's look. */
    private static void releaseBolt(LocalPlayer player) {
        int charge = reachedCharge(player);
        charging = false;
        heldTicks = 0;
        tryCast(player, Spell.BOLT, charge);
    }

    /**
     * The charge the bolt has reached: the ticks held, but never past the full charge or past the
     * largest charge the synced essence can pay, so a long hold with little essence still fires. When
     * not even an uncharged bolt is affordable this is 0 and the release check fizzles. The cancel
     * after holding too long still counts the real ticks held.
     */
    private static int reachedCharge(LocalPlayer player) {
        SorceryTuning tuning = ServerConfig.sorcery();
        int affordable = BoltMath.maxAffordableCharge(SorceryAttachments.state(player).essence(), tuning);
        return Math.max(0, Math.min(Math.min(heldTicks, tuning.boltChargeTicks()), affordable));
    }

    /** Held too long, a screen opened or the player left: no cast, nothing spent. */
    private static void cancelCharge(LocalPlayer player) {
        charging = false;
        heldTicks = 0;
        if (player != null) {
            SpellGestures.giveUp(player, Spell.BOLT);
            PacketDistributor.sendToServer(new SorceryRequestPayload(SorceryAction.CANCEL_CHARGE, Spell.BOLT, 0, 0, 0, 0));
            fizzle(player);
        }
    }

    /** A ring of green dust in the hand, facing the camera's look, that grows until the charge is full. */
    private static void drawChargeCircle(LocalPlayer player) {
        SorceryTuning tuning = ServerConfig.sorcery();
        Vec3 forward = cameraLook();
        Vec3 hand = ArcaneBolt.handPosition(player, forward);
        // Two unit vectors across the look direction span the ring's plane.
        Vec3 side = forward.cross(new Vec3(0, 1, 0));
        side = side.lengthSqr() < 1.0E-6 ? new Vec3(1, 0, 0) : side.normalize();
        Vec3 up = side.cross(forward).normalize();
        if (SpellClips.offHand(player) == (player.getMainArm() == HumanoidArm.RIGHT)) {
            // The left hand makes the gesture: the ring goes with it.
            hand = hand.subtract(side.scale(2 * hand.subtract(player.getEyePosition()).dot(side)));
        }
        double radius = CIRCLE_MIN_RADIUS
                + (CIRCLE_MAX_RADIUS - CIRCLE_MIN_RADIUS) * BoltMath.chargeFraction(reachedCharge(player), tuning);
        for (int i = 0; i < CIRCLE_POINTS_PER_TICK; i++) {
            double angle = 2 * Math.PI * (heldTicks * 0.13 + (double) i / CIRCLE_POINTS_PER_TICK);
            Vec3 point = hand.add(side.scale(Math.cos(angle) * radius)).add(up.scale(Math.sin(angle) * radius));
            player.level().addParticle(SorceryParticles.ARCANE_DUST_SMALL, point.x, point.y, point.z, 0, 0, 0);
        }
    }

    private static Vec3 cameraLook() {
        return new Vec3(Minecraft.getInstance().gameRenderer.getMainCamera().getLookVector()).normalize();
    }

    private static void tryCast(LocalPlayer player, Spell spell) {
        tryCast(player, spell, 0);
    }

    private static void tryCast(LocalPlayer player, Spell spell, int chargeTicks) {
        CastDecision decision = CastRules.decide(spell, chargeTicks, SorceryAttachments.state(player),
                SorceryFacts.read(player), ServerConfig.sorcery());
        if (!decision.accepted()) {
            fizzle(player);
            return;
        }
        switch (spell) {
            case REPULSION -> player.playSound(SorcerySounds.REPULSION, SorcerySounds.REPULSION_VOLUME,
                    SorcerySounds.REPULSION_PITCH);
            case BOLT -> player.playSound(SorcerySounds.BOLT_CAST, SorcerySounds.BOLT_CAST_VOLUME,
                    SorcerySounds.BOLT_CAST_PITCH);
            case AEGIS -> player.playSound(SorcerySounds.AEGIS_RAISE, SorcerySounds.AEGIS_RAISE_VOLUME,
                    SorcerySounds.AEGIS_RAISE_PITCH);
            case FARNESS, CONVERGENCE -> {
            }
        }
        SpellGestures.cast(player, spell);
        ticksSinceCast = 0;
        castCount++;
        Vector3f aim = Minecraft.getInstance().gameRenderer.getMainCamera().getLookVector();
        PacketDistributor.sendToServer(
                new SorceryRequestPayload(SorceryAction.CAST, spell, chargeTicks, aim.x(), aim.y(), aim.z()));
    }

    /** A short local fizzle; only this player hears it. */
    private static void fizzle(LocalPlayer player) {
        player.playSound(SoundEvents.FIRE_EXTINGUISH, FIZZLE_VOLUME, 1.6F);
    }
}
