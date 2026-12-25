package dev.doomforge.mobility.client;

import dev.doomforge.DoomForge;
import dev.doomforge.config.ClientConfig;
import dev.doomforge.mobility.core.Shoulder;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Third person from behind the shoulder, so that the player's own body does not cover the fight. It only moves the
 * camera sideways before Minecraft moves it back; the looking direction is untouched. {@link AimReticle} shows where
 * that points.
 */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class ShoulderCamera {
    private static final double BACK = 4;

    private static double offset;
    private static double offsetBefore;
    /** The camera was in place in the last tick. */
    private static boolean settled;

    private ShoulderCamera() {
    }

    /** Whether the camera is the player's own, in third person and from behind. */
    static boolean active() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        return player != null && ClientConfig.shoulderCamera() && mc.getCameraEntity() == player
                && mc.options.getCameraType() == CameraType.THIRD_PERSON_BACK && !player.isSleeping();
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (!active()) {
            settled = false;
            return;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        double full = ClientConfig.shoulderOffset();
        Vec3 eyes = player.getEyePosition();
        Vec3 back = player.getViewVector(1).scale(-BACK);
        Vec3 aside = aside(player.getYRot(), full);
        double wanted = Shoulder.wanted(full, free(player, eyes, aside.scale(Math.abs(full) + 2 * Shoulder.MARGIN)),
                free(player, eyes.add(aside.scale(Math.abs(full))), back), free(player, eyes, back));
        offsetBefore = settled ? offset : wanted;
        offset = settled ? Shoulder.step(offset, wanted) : wanted;
        settled = true;
    }

    @SubscribeEvent
    public static void onCameraDistance(CalculateDetachedCameraDistanceEvent event) {
        if (!settled || event.isCameraFlipped() || !active()) {
            return;
        }
        Camera camera = event.getCamera();
        double now = Mth.lerp(camera.getPartialTickTime(), offsetBefore, offset) * event.getEntityScalingFactor();
        if (Math.abs(now) < 1.0E-3) {
            return;
        }
        // Again on every frame: the player turns between ticks, and a wall must not come in between.
        Vec3 aside = aside(camera.getYRot(), now).scale(Math.abs(now) + Shoulder.MARGIN);
        double moved = Shoulder.clamp(now, free(camera.getEntity(), camera.getPosition(), aside));
        camera.move(0, 0, (float) moved);
    }

    /** Unit vector to the right of who looks that way, or to the left for an offset below 0. */
    private static Vec3 aside(float yaw, double offset) {
        double sign = offset < 0 ? -1 : 1;
        return new Vec3(-Mth.cos(yaw * Mth.DEG_TO_RAD) * sign, 0, -Mth.sin(yaw * Mth.DEG_TO_RAD) * sign);
    }

    /** Blocks until something solid to the eye, or the whole way. */
    private static double free(Entity viewer, Vec3 from, Vec3 way) {
        return viewer.level().clip(new ClipContext(from, from.add(way), ClipContext.Block.VISUAL,
                ClipContext.Fluid.NONE, viewer)).getLocation().distanceTo(from);
    }
}
