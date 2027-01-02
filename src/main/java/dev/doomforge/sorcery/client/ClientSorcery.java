package dev.doomforge.sorcery.client;

import dev.doomforge.DoomForge;
import dev.doomforge.anim.client.AnimClock;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.client.ClientCombat;
import dev.doomforge.combat.client.ClientForms;
import dev.doomforge.combat.core.ComboState;
import dev.doomforge.combat.core.CutMatrix.Action;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.sorcery.ArcaneBolt;
import dev.doomforge.sorcery.QuickChoice;
import dev.doomforge.sorcery.SorceryAttachments;
import dev.doomforge.sorcery.SorceryFacts;
import dev.doomforge.sorcery.SorceryParticles;
import dev.doomforge.sorcery.SorcerySounds;
import dev.doomforge.sorcery.SorceryStats;
import dev.doomforge.sorcery.SpellHands;
import dev.doomforge.sorcery.core.BoltMath;
import dev.doomforge.sorcery.core.CastDecision;
import dev.doomforge.sorcery.core.CastReject;
import dev.doomforge.sorcery.core.CastRules;
import dev.doomforge.sorcery.core.QuickSpells;
import dev.doomforge.sorcery.core.SorceryTuning;
import dev.doomforge.sorcery.core.Spell;
import dev.doomforge.sorcery.net.SorceryAction;
import dev.doomforge.sorcery.net.SorceryRejectedPayload;
import dev.doomforge.sorcery.net.SorceryRequestPayload;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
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
    private static final int NONE = -1;
    private static final float FIZZLE_VOLUME = 0.3F;
    /** Dust points of the charge circle added each tick; they rotate so the ring fills in. */
    private static final int CIRCLE_POINTS_PER_TICK = 3;
    private static final double CIRCLE_MIN_RADIUS = 0.05;
    private static final double CIRCLE_MAX_RADIUS = 0.3;

    private static final Trigger REPULSION = new Trigger(SorceryKeys.REPULSION, Spell.REPULSION);
    private static final Trigger AEGIS = new Trigger(SorceryKeys.AEGIS, Spell.AEGIS);
    private static final Trigger ARCANE_EDGE = new Trigger(SorceryKeys.ARCANE_EDGE, Spell.ARCANE_EDGE);
    /** The spells that last as long as their key, in the order they win when pressed in the same tick. */
    private static final Map<Spell, Trigger> HOLDABLE = new EnumMap<>(Map.of(
            Spell.BOLT, new Trigger(SorceryKeys.BOLT, Spell.BOLT),
            Spell.FARNESS, new Trigger(SorceryKeys.FARNESS, Spell.FARNESS),
            Spell.CONVERGENCE, new Trigger(SorceryKeys.CONVERGENCE, Spell.CONVERGENCE)));

    /** The spell whose key is being held, or null. One at a time. */
    private static Spell held;
    /** Ticks since its key went down. */
    private static int heldTicks;
    /** With the new core, the charge of a bolt let go before the contact of a strike, or {@link #NONE}. */
    private static int onEdge = NONE;
    /** A spell to hold whose key went down with that bolt still waiting, or null: there is one charge at a time. */
    private static Spell afterEdge;
    /** The bolt being held is under a strike, which hides its gesture. */
    private static boolean covered;
    /** The server has raised the Farness being held; from then on, its falling ends the hold. */
    private static boolean farnessSeenUp;
    /** Client ticks since the last accepted local cast; drives the essence bar's visibility. */
    private static int ticksSinceCast = Integer.MAX_VALUE;
    /** Accepted local casts. Never reset: only a change in it means something. */
    private static int castCount;
    /** Spells that started being held. Never reset either. */
    private static int chargeCount;

    private ClientSorcery() {
    }

    public static int ticksSinceCast() {
        return ticksSinceCast;
    }

    /**
     * True while a bolt or Convergence charges or Farness is held up: the hands are busy. With the new core a bolt
     * leaves them free.
     */
    public static boolean holdingSpell() {
        return held != null && !SpellHands.leaveSwordFree(held);
    }

    /** With the new core, the guard goes up: whatever was held or waiting to leave is given up. */
    public static void giveWay(LocalPlayer player) {
        if (held != null) {
            giveUp(player);
        } else if (onEdge != NONE) {
            send(SorceryAction.CANCEL_CHARGE, Spell.BOLT);
            fizzle(player);
        }
        onEdge = NONE;
        afterEdge = null;
    }

    /** With the new core, a strike makes contact: a bolt let go while it was coming leaves with it. */
    public static void edgeLands(LocalPlayer player) {
        if (onEdge != NONE) {
            int charge = onEdge;
            onEdge = NONE;
            tryCast(player, Spell.BOLT, charge, SorceryAction.CAST_ON_EDGE);
        }
    }

    /** Goes up by one with every cast accepted here, so the combo can notice a new one. */
    public static int castCount() {
        return castCount;
    }

    /** Goes up by one with every spell that starts being held and takes the hands, even one given up in the same tick. */
    public static int chargeCount() {
        return chargeCount;
    }

    /** Static state must not leak into the next world. */
    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        REPULSION.wasDown = false;
        AEGIS.wasDown = false;
        ARCANE_EDGE.wasDown = false;
        HOLDABLE.values().forEach(trigger -> trigger.wasDown = false);
        letGo();
        onEdge = NONE;
        afterEdge = null;
        ticksSinceCast = Integer.MAX_VALUE;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (ticksSinceCast < Integer.MAX_VALUE) {
            ticksSinceCast++;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        // Opening a screen or dying gives the spell up, whatever else is going on: a paused game would hold it for good.
        boolean plays = player != null && mc.screen == null && player.isAlive();
        if (plays && ServerConfig.newCore()
                && CombatAttachments.data(player).feet.holds(Action.SPELL, AnimClock.ticks())) {
            // The keys are left alone, and wait for the end of the first ticks of a roll.
            if (held != null) {
                heldTicks++;
            }
            return;
        }
        if (plays && ClientForms.crosses(player)) {
            covered = held != null; // By a form, as by any strike: only a bolt gets this far, and it does not grow.
            return;
        }
        // Every key is read every tick, so that no click waits for the next one.
        boolean repulsion = REPULSION.pressed();
        boolean aegis = AEGIS.pressed();
        boolean edge = ARCANE_EDGE.pressed();
        Spell pressed = null;
        for (Map.Entry<Spell, Trigger> entry : HOLDABLE.entrySet()) {
            if (entry.getValue().pressed() && pressed == null) {
                pressed = entry.getKey();
            }
        }
        if (!plays) {
            // So does leaving the world (silently).
            if (held != null) {
                giveUp(player);
            }
            onEdge = NONE;
            afterEdge = null;
            return;
        }
        boolean striking = ServerConfig.newCore() && CombatAttachments.data(player).striking();
        if (onEdge != NONE && !striking) {
            // Something else cut that strike, and its edge will not come.
            int charge = onEdge;
            onEdge = NONE;
            tryCast(player, Spell.BOLT, charge);
        }
        if (onEdge != NONE && pressed != null) {
            afterEdge = pressed;
            pressed = null;
        } else if (onEdge == NONE && afterEdge != null) {
            pressed = pressed == null ? afterEdge : pressed;
            afterEdge = null;
        }
        if (repulsion) {
            tapCast(player, Spell.REPULSION);
        }
        if (aegis) {
            tapCast(player, Spell.AEGIS);
        }
        if (edge) {
            tapCast(player, Spell.ARCANE_EDGE);
        }
        if (held != null) {
            if (!striking || !SpellHands.leaveSwordFree(held)) {
                heldTicks++; // Under a strike a bolt neither grows nor runs out.
            }
            if (covered && !striking) {
                SpellGestures.charge(player, held);
            }
            covered = striking && SpellHands.leaveSwordFree(held);
            if (HOLDABLE.get(held).isDown()) {
                keepHolding(player);
            } else {
                release(player);
            }
        } else if (pressed != null) {
            startHolding(player, pressed);
            if (held != null && !HOLDABLE.get(held).isDown()) {
                // Pressed and released within one tick: a quick tap fires a bolt with no charge.
                release(player);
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
            explain(player, payload.spell(), payload.reason());
        }
        // Drop the hold of the refused spell too (the fizzle above is enough). A refused aegis or
        // repulsion must not cut short a charge started after it.
        if (payload.spell() == held) {
            letGo();
        }
        if (player != null && HOLDABLE.containsKey(payload.spell())) {
            SpellGestures.giveUp(player, payload.spell());
        }
    }

    /** Key down: check that the spell could be cast at all, then tell the server. */
    private static void startHolding(LocalPlayer player, Spell spell) {
        CastDecision decision = CastRules.mayStart(spell, SorceryAttachments.state(player),
                SorceryFacts.read(player, spell), ServerConfig.sorcery());
        if (!decision.accepted()) {
            fizzle(player);
            explain(player, spell, decision.reason());
            return;
        }
        held = spell;
        heldTicks = 0;
        if (!SpellHands.leaveSwordFree(spell)) {
            ClientCombat.aboutToCut(CombatAttachments.data(player), AnimClock.ticks());
            chargeCount++;
        }
        farnessSeenUp = false;
        SpellGestures.charge(player, spell);
        send(SorceryAction.START_CHARGE, spell);
        if (spell == Spell.FARNESS) {
            // It is cast now and lasts as long as the key.
            player.playSound(SorcerySounds.FARNESS_RAISE, SorcerySounds.FARNESS_RAISE_VOLUME,
                    SorcerySounds.FARNESS_RAISE_PITCH);
            castAccepted();
        } else if (spell == Spell.CONVERGENCE) {
            playCue(player);
        }
    }

    private static void keepHolding(LocalPlayer player) {
        SorceryTuning tuning = ServerConfig.sorcery();
        switch (held) {
            case BOLT -> {
                if (BoltMath.cancelled(heldTicks, tuning)) {
                    giveUp(player);
                } else {
                    drawChargeCircle(player);
                }
            }
            case CONVERGENCE -> {
                if (heldTicks > tuning.convergence().cancelTicks()) {
                    giveUp(player);
                } else {
                    playCue(player);
                }
            }
            case FARNESS -> {
                boolean up = SorceryAttachments.state(player).farnessUp();
                if (farnessSeenUp && !up) {
                    // Out of essence, or the server took it down: nothing left to hold.
                    SpellGestures.giveUp(player, held);
                    letGo();
                }
                farnessSeenUp = up;
            }
            case AEGIS, REPULSION, ARCANE_EDGE -> throw new IllegalStateException("Not a held spell: " + held);
        }
    }

    /** Key up: the bolt and Convergence leave along the camera's look; Farness comes down. */
    private static void release(LocalPlayer player) {
        switch (held) {
            case BOLT -> {
                int charge = reachedCharge(player);
                letGo();
                ComboState combo = CombatAttachments.data(player).combo;
                if (ServerConfig.newCore() && combo.active() && !combo.landed()) {
                    onEdge = charge;
                } else {
                    tryCast(player, Spell.BOLT, charge);
                }
            }
            case CONVERGENCE -> {
                int ticks = heldTicks;
                if (ticks < ServerConfig.sorcery().convergence().fuseTicks()) {
                    giveUp(player);
                } else {
                    letGo();
                    tryCast(player, Spell.CONVERGENCE, ticks);
                }
            }
            case FARNESS -> {
                send(SorceryAction.CANCEL_CHARGE, held);
                SpellGestures.cast(player, held);
                // Not waiting for the server's word, or the next spell would be refused in the meantime.
                SorceryAttachments.state(player).dropFarness(SorceryStats.tuning(player));
                letGo();
            }
            case AEGIS, REPULSION, ARCANE_EDGE -> throw new IllegalStateException("Not a held spell: " + held);
        }
    }

    private static void letGo() {
        held = null;
        heldTicks = 0;
        covered = false;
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

    /** Held too long, let go too soon, a screen opened or the player left: no cast, nothing spent. */
    private static void giveUp(LocalPlayer player) {
        if (player != null) {
            SpellGestures.giveUp(player, held);
            send(SorceryAction.CANCEL_CHARGE, held);
            fizzle(player);
        }
        letGo();
    }

    private static void send(SorceryAction action, Spell spell) {
        PacketDistributor.sendToServer(new SorceryRequestPayload(action, spell, 0, 0, 0, 0));
    }

    private static void playCue(LocalPlayer player) {
        SorcerySounds.Cue cue = SorcerySounds.convergenceCue(heldTicks, ServerConfig.sorcery().convergence());
        if (cue != null) {
            player.playSound(cue.sound(), cue.volume(), cue.pitch());
        }
    }

    /** A ring of green dust in the hand, facing the camera's look, that grows until the charge is full. */
    private static void drawChargeCircle(LocalPlayer player) {
        SorceryTuning tuning = ServerConfig.sorcery();
        Vec3 forward = cameraLook();
        Vec3 seen = ConvergenceHandLayer.hand(player); // It may be down at the ground, with the body in a plunge.
        Vec3 hand = seen != null ? seen : ArcaneBolt.handPosition(player, forward);
        // Two unit vectors across the look direction span the ring's plane.
        Vec3 side = forward.cross(new Vec3(0, 1, 0));
        side = side.lengthSqr() < 1.0E-6 ? new Vec3(1, 0, 0) : side.normalize();
        Vec3 up = side.cross(forward).normalize();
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

    /** A spell of a single press. Not with the hands full of Convergence or Farness: only the bolt lets others in. */
    private static void tapCast(LocalPlayer player, Spell spell) {
        if (held == null || held == Spell.BOLT) {
            tryCast(player, spell, 0);
        } else {
            fizzle(player);
        }
    }

    private static void tryCast(LocalPlayer player, Spell spell, int chargeTicks) {
        tryCast(player, spell, chargeTicks, SorceryAction.CAST);
    }

    private static void tryCast(LocalPlayer player, Spell spell, int chargeTicks, SorceryAction how) {
        CastDecision decision = CastRules.decide(spell, chargeTicks, SorceryAttachments.state(player),
                SorceryFacts.read(player, spell), ServerConfig.sorcery());
        if (!decision.accepted()) {
            fizzle(player);
            explain(player, spell, decision.reason());
            if (HOLDABLE.containsKey(spell)) {
                // Its charge is over all the same: the hand comes down, here and for everyone else.
                SpellGestures.giveUp(player, spell);
                send(SorceryAction.CANCEL_CHARGE, spell);
            }
            return;
        }
        switch (spell) {
            case REPULSION -> player.playSound(SorcerySounds.REPULSION, SorcerySounds.REPULSION_VOLUME,
                    SorcerySounds.REPULSION_PITCH);
            case BOLT -> player.playSound(SorcerySounds.BOLT_CAST, SorcerySounds.BOLT_CAST_VOLUME,
                    SorcerySounds.BOLT_CAST_PITCH);
            case AEGIS -> player.playSound(SorcerySounds.AEGIS_RAISE, SorcerySounds.AEGIS_RAISE_VOLUME,
                    SorcerySounds.AEGIS_RAISE_PITCH);
            case CONVERGENCE -> player.playSound(SorcerySounds.CONVERGENCE_CAST, SorcerySounds.CONVERGENCE_CAST_VOLUME,
                    SorcerySounds.CONVERGENCE_CAST_PITCH);
            case ARCANE_EDGE -> player.playSound(SorcerySounds.EDGE_LIGHT.sound(), SorcerySounds.EDGE_LIGHT.volume(),
                    SorcerySounds.EDGE_LIGHT.pitch());
            case FARNESS -> throw new IllegalStateException("Farness is cast by holding its key");
        }
        castAccepted();
        if (how == SorceryAction.CAST_ON_EDGE) {
            CombatAttachments.data(player).seenCasts++; // It does not cut the strike it leaves with.
        } else {
            ClientCombat.aboutToCut(CombatAttachments.data(player), AnimClock.ticks());
            SpellGestures.cast(player, spell);
        }
        Vector3f aim = Minecraft.getInstance().gameRenderer.getMainCamera().getLookVector();
        PacketDistributor.sendToServer(
                new SorceryRequestPayload(how, spell, chargeTicks, aim.x(), aim.y(), aim.z()));
    }

    private static void castAccepted() {
        ticksSinceCast = 0;
        castCount++;
    }

    /** Every other reason is seen on the bars or in the hand; these would look like a broken key. */
    private static void explain(LocalPlayer player, Spell spell, CastReject reason) {
        if (reason == CastReject.NOT_LEARNED) {
            player.displayClientMessage(Component.translatable("hint.doomforge.not_learned",
                    Component.translatable("ability.doomforge." + SorceryFacts.ability(spell).name().toLowerCase(Locale.ROOT))),
                    true);
        } else if (reason == CastReject.NO_WEAPON) {
            player.displayClientMessage(Component.translatable("hint.doomforge.no_weapon"), true);
        }
    }

    /** A short local fizzle; only this player hears it. */
    private static void fizzle(LocalPlayer player) {
        player.playSound(SoundEvents.FIRE_EXTINGUISH, FIZZLE_VOLUME, 1.6F);
    }

    /**
     * A key with the edge rule of the dash (ClientMobility): a real click while the key was up at the
     * previous tick. Held-key auto-repeat and the re-sync of held keys after a screen closes do not cast.
     */
    private static final class Trigger {
        private final KeyMapping key;
        private final Spell spell;
        private boolean wasDown;

        private Trigger(KeyMapping key, Spell spell) {
            this.key = key;
            this.spell = spell;
        }

        /** Another key for the same, only with the new core: the one that the player has put it on, or null. */
        @Nullable
        private KeyMapping quick() {
            LocalPlayer player = Minecraft.getInstance().player;
            return switch ((player == null ? QuickSpells.USUAL : QuickChoice.of(player)).keyOf(spell)) {
                case 0 -> SorceryKeys.QUICK_1;
                case 1 -> SorceryKeys.QUICK_2;
                default -> null;
            };
        }

        private boolean isDown() {
            KeyMapping quick = quick();
            return key.isDown() || quick != null && quick.isDown() && casts(quick);
        }

        /** In creative it does not while it is one of the keys that keep and bring back toolbars: Minecraft comes first. */
        private static boolean casts(KeyMapping quick) {
            Minecraft mc = Minecraft.getInstance();
            return ServerConfig.newCore() && !(mc.player != null && mc.player.isCreative()
                    && (quick.same(mc.options.keySaveHotbarActivator) || quick.same(mc.options.keyLoadHotbarActivator)));
        }

        /** Call once per tick: it empties the queue of clicks. */
        private boolean pressed() {
            boolean clicked = false;
            while (key.consumeClick()) {
                clicked = true;
            }
            KeyMapping quick = quick();
            while (quick != null && quick.consumeClick()) {
                clicked |= casts(quick);
            }
            boolean edge = clicked && !wasDown;
            wasDown = isDown();
            return edge;
        }
    }
}
