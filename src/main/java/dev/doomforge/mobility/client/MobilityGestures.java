package dev.doomforge.mobility.client;

import dev.doomforge.DoomForge;
import dev.doomforge.anim.client.PlayerAnimations;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.mobility.MobilityClips;
import dev.doomforge.mobility.core.Dir;
import dev.doomforge.mobility.core.Heading;
import dev.doomforge.mobility.core.Landing;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.player.PlayerFlyableFallEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** What the body does in a dash, in every kind of jump and in a hard landing. */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class MobilityGestures {
    /** Clips drawn sideways: the body has to face the crosshair for them to point the right way. */
    private static final Set<String> SIDEWAYS = Set.of(MobilityClips.DASH_LEFT, MobilityClips.DASH_RIGHT,
            MobilityClips.WALL_JUMP_LEFT, MobilityClips.WALL_JUMP_RIGHT, MobilityClips.WALL_JUMP_BACK,
            MobilityClips.ROLL_LEFT, MobilityClips.ROLL_RIGHT, MobilityClips.ROLL_BACK);
    /** Share of the way to the crosshair that the body turns in each tick of one of them. */
    private static final float TURN = 0.8F;

    private MobilityGestures() {
    }

    static void dash(LocalPlayer player, Dir dir) {
        int push = ServerConfig.tuning().dashTicks();
        PlayerAnimations.play(player.getId(), MobilityClips.dash(Heading.of(player.getYRot(), dir)), push,
                MobilityClips.dashDuration(push));
    }

    static void roll(LocalPlayer player, Dir dir) {
        PlayerAnimations.play(player.getId(), MobilityClips.roll(Heading.of(player.getYRot(), dir)), false);
    }

    static void slide(LocalPlayer player) {
        PlayerAnimations.play(player.getId(), MobilityClips.SLIDE, false);
    }

    static void rollRefused(LocalPlayer player) {
        for (Heading heading : Heading.values()) {
            PlayerAnimations.stop(player.getId(), MobilityClips.roll(heading));
        }
    }

    static void doubleJump(LocalPlayer player) {
        PlayerAnimations.play(player.getId(), MobilityClips.DOUBLE_JUMP, false);
    }

    static void dashJump(LocalPlayer player) {
        PlayerAnimations.play(player.getId(), MobilityClips.DASH_JUMP, false);
    }

    /** @param away the way out of the wall */
    static void wallJump(LocalPlayer player, Dir away) {
        PlayerAnimations.play(player.getId(), MobilityClips.wallJump(Heading.of(player.getYRot(), away)), false);
    }

    static void dashRefused(LocalPlayer player) {
        for (Heading heading : Heading.values()) {
            PlayerAnimations.stop(player.getId(), MobilityClips.dash(heading));
        }
    }

    static void leapRefused(LocalPlayer player) {
        stopLeap(player);
    }

    private static void stopLeap(Player player) {
        PlayerAnimations.feet(player.getId()).map(PlayerAnimations.Playing::id).filter(MobilityClips::isLeap)
                .ifPresent(id -> PlayerAnimations.stop(player.getId(), id));
    }

    /** Minecraft works out falls on the client too, for the player who plays there. */
    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        land(event.getEntity(), event.getDistance(), event.getDamageMultiplier());
    }

    @SubscribeEvent
    public static void onFlyableFall(PlayerFlyableFallEvent event) {
        land(event.getEntity(), event.getDistance(), event.getMultiplier());
    }

    private static void land(LivingEntity entity, float distance, float multiplier) {
        // In single player the server's copy of the player comes through here as well.
        if (entity == Minecraft.getInstance().player && entity.level().isClientSide()
                && !ClientTumble.lands(Minecraft.getInstance().player, distance, multiplier)
                && !MobilityAttachments.state(Minecraft.getInstance().player).plunging() // It has a landing of its own.
                && Landing.isHard(distance, multiplier)) {
            PlayerAnimations.play(entity.getId(), MobilityClips.HARD_LANDING, false);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide()) {
            return;
        }
        if (player.onGround()) {
            stopLeap(player);
        }
        // Minecraft turns the body to where it moves, and then a sideways lean would point elsewhere.
        PlayerAnimations.feet(player.getId()).map(PlayerAnimations.Playing::id)
                .filter(SIDEWAYS::contains)
                .ifPresent(id -> player.yBodyRot += Mth.wrapDegrees(player.getYHeadRot() - player.yBodyRot) * TURN);
    }
}
