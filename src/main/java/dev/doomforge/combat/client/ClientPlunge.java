package dev.doomforge.combat.client;

import dev.doomforge.DoomForge;
import dev.doomforge.anim.client.AnimClock;
import dev.doomforge.anim.client.PlayerAnimations;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.CombatClips;
import dev.doomforge.combat.CombatData;
import dev.doomforge.combat.CombatSounds;
import dev.doomforge.combat.Plunge;
import dev.doomforge.combat.core.ComboFlag;
import dev.doomforge.combat.core.PlungeTuning;
import dev.doomforge.combat.net.PlungeEndPayload;
import dev.doomforge.config.ClientConfig;
import dev.doomforge.config.PlungeConfig;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.mobility.FactsReader;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.mobility.client.ClientMobility;
import dev.doomforge.mobility.core.Dir;
import dev.doomforge.mobility.core.MobilityMove;
import dev.doomforge.mobility.core.MobilityState;
import dev.doomforge.mobility.core.PlungeLanding;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** The local player's plunge: when an attack means one, how it is seen and how it ends. {@link ClientMobility} makes it fall. */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class ClientPlunge {
    /** Ticks held by something in the air before it is given up. */
    private static final int PATIENCE = 3;
    /** How far the view nods on landing, in degrees, and for how many ticks. */
    private static final float NOD = 5.0F;
    private static final float NEW_CORE_NOD = 2.5F;
    private static final float NOD_TICKS = 7.0F;

    private static double landedAt = Double.NEGATIVE_INFINITY;

    private ClientPlunge() {
    }

    /** An attack in the air, on the way down and looking down. False if it is a blow like any other. */
    static boolean tryStart(LocalPlayer player, CombatData data, Set<ComboFlag> flags) {
        PlungeTuning tuning = PlungeConfig.tuning();
        if (player.onGround() || Plunge.busy(flags) || flags.contains(ComboFlag.DASHING)
                || !tuning.starts(player.getXRot(), player.getDeltaMovement().y, Plunge.clearBelow(player, tuning.clearanceFor(false)))) {
            return false;
        }
        // Minecraft only reports a hotbar change next tick, and the server would judge the plunge by the old item.
        player.connection.send(new ServerboundSetCarriedItemPacket(player.getInventory().selected));
        if (!ClientMobility.tryMove(player, MobilityMove.PLUNGE, Dir.ZERO, FactsReader.read(player))) {
            return false;
        }
        data.combo.cancel();
        PlayerAnimations.play(player.getId(), CombatClips.PLUNGE, false);
        play(player, Plunge.DIVE);
        return true;
    }

    /** The server says no: a fall like any other. */
    public static void refused(LocalPlayer player) {
        Plunge.giveUp(player);
        PlayerAnimations.stop(player.getId(), CombatClips.PLUNGE);
    }

    /** Something in the air holds the player. The server waits longer to see it for itself. */
    private static void giveUp(LocalPlayer player) {
        refused(player);
        PacketDistributor.sendToServer(new PlungeEndPayload());
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof LocalPlayer player) || player != Minecraft.getInstance().player) {
            return;
        }
        if (landedAt == AnimClock.ticks() - 1) {
            // Now their body has come down too: in the tick of the landing it is still drawn on its way.
            Plunge.dust(player.level(), player.position(), PlungeConfig.tuning().radius(), player.level()::addParticle);
        }
        MobilityState state = MobilityAttachments.state(player);
        if (!state.plunging()) {
            return;
        }
        player.resetFallDistance();
        if (Plunge.broken(player)) {
            giveUp(player);
        } else if (player.onGround()) {
            land(player);
        } else if (state.plungeStuck(player.getY(), PATIENCE)) {
            giveUp(player);
        }
    }

    private static void land(LocalPlayer player) {
        long now = AnimClock.ticks();
        Plunge.land(player, CombatAttachments.data(player), now);
        player.setDeltaMovement(0, player.getDeltaMovement().y, 0);
        PlayerAnimations.stop(player.getId(), CombatClips.PLUNGE);
        PlayerAnimations.play(player.getId(), CombatClips.PLUNGE_LANDING, false);
        Plunge.LANDING.forEach(cue -> play(player, cue));
        landedAt = now;
    }

    private static void play(LocalPlayer player, CombatSounds.Cue cue) {
        player.playSound(cue.sound(), cue.volume(), cue.pitch());
    }

    /** Neither steps nor jumps while falling and while getting up, or, with the new core, only short steps at the end. After {@link ClientMobility}. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (!(event.getEntity() instanceof LocalPlayer player)) {
            return;
        }
        MobilityState state = MobilityAttachments.state(player);
        if (state.plunging() || state.recovering(player.level().getGameTime())) {
            Input input = event.getInput();
            input.leftImpulse = 0;
            input.forwardImpulse = 0;
            input.jumping = false;
            player.setSprinting(false);
        } else if (CombatAttachments.data(player).feet.slowed(AnimClock.ticks())) {
            Input input = event.getInput();
            input.leftImpulse *= PlungeLanding.WALK;
            input.forwardImpulse *= PlungeLanding.WALK;
            player.setSprinting(false);
        }
    }

    /** The blow is felt in the neck. Follows Minecraft's own setting for how much the view shakes. */
    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        double age = AnimClock.ticks() + event.getPartialTick() - landedAt;
        if (age >= 0 && age < NOD_TICKS) {
            float nod = ServerConfig.newCore() ? NEW_CORE_NOD * ClientConfig.impactStrength() : NOD;
            float left = 1 - (float) age / NOD_TICKS;
            event.setPitch(event.getPitch() + nod * left * left * (float) Math.cos(age * 1.6)
                    * Minecraft.getInstance().options.damageTiltStrength().get().floatValue());
        }
    }

    /** Static state must not leak into the next world. */
    static void forget() {
        landedAt = Double.NEGATIVE_INFINITY;
    }
}
