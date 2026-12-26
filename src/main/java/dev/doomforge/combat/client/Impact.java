package dev.doomforge.combat.client;

import dev.doomforge.DoomForge;
import dev.doomforge.anim.client.AnimClock;
import dev.doomforge.anim.client.PlayerAnimations;
import dev.doomforge.combat.core.CameraPush;
import dev.doomforge.combat.core.ImpactKind;
import dev.doomforge.config.ClientConfig;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.foe.client.StruckPause;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ViewportEvent;

/**
 * What the local player sees when a blow of theirs lands: both bodies stop for a moment and the view nods. It is only
 * drawing: no blow, step or button waits for it. Nothing happens without the new core.
 */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class Impact {
    private static final CameraPush PUSH = new CameraPush();

    private Impact() {
    }

    /**
     * Their blow lands in this tick, with its clip already playing. Once for each body it touches: it counts as one.
     *
     * @param target whoever is hit or parried, or null for nobody
     */
    public static void landed(ImpactKind kind, @Nullable Entity target) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || !ServerConfig.newCore()) {
            return;
        }
        double now = AnimClock.ticks();
        float pause = ClientConfig.impactPause();
        PUSH.add(now, kind.degrees(), kind == ImpactKind.PARRY ? 0 : side(player, now), ClientConfig.impactStrength());
        PlayerAnimations.hold(player.getId(), kind.striker() * pause);
        if (target instanceof Player other) {
            PlayerAnimations.hold(other.getId(), kind.struck() * pause);
        } else if (target instanceof LivingEntity struck) {
            StruckPause.hold(struck, kind.struck() * pause);
        }
    }

    /** Where the blow goes, which is where the hips turn: below 0 to the left. */
    private static float side(LocalPlayer player, double now) {
        return PlayerAnimations.get(player.getId()).map(playing -> {
            boolean mirror = player.getMainArm() == HumanoidArm.LEFT != playing.offHand();
            return playing.clip().turning(now) * (mirror ? -1 : 1);
        }).orElse(0F);
    }

    /** Follows Minecraft's own setting for how much the view shakes, too. */
    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        double now = AnimClock.ticks() + event.getPartialTick();
        float share = Minecraft.getInstance().options.damageTiltStrength().get().floatValue();
        event.setPitch(event.getPitch() + PUSH.pitch(now) * share);
        event.setRoll(event.getRoll() + PUSH.roll(now) * share);
    }
}
