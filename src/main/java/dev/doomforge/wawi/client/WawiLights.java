package dev.doomforge.wawi.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.doomforge.DoomForge;
import dev.doomforge.anim.client.AnimClock;
import dev.doomforge.anim.client.PlayerAnimations;
import dev.doomforge.anim.core.ClipPlayback;
import dev.doomforge.sorcery.client.EnergyShapes;
import dev.doomforge.sorcery.client.WorldEffects;
import dev.doomforge.wawi.WawiClips;
import dev.doomforge.wawi.core.BladeReach;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** The lights of the wawi branch that are left in the world: the cut that flies and the sparks of two blades that cross. */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
final class WawiLights {
    static final int VIOLET = 0x9F78FF;
    static final int LILAC = 0xC4A8FF;
    static final int WHITE = 0xF6F1FF;

    private static final float CUT_HALF_WIDTH = 0.95F;
    private static final float CUT_FADES_IN = 1.5F;
    private static final int SPARK_TICKS = 9;
    private static final int SPARKS = 18;
    private static final double GRAVITY = 0.035;
    /** The tick of the steel cross in which it lands, and how much later its two blades meet. */
    private static final float CROSSING = 5;
    private static final double LATER = 0.4;
    private static final float MIDDLE_OF_BLADE = 0.62F;
    /** The size of a player as Minecraft draws it, in blocks to a pixel of the model. */
    private static final double PIXEL = 0.9375 / 16;
    private static final double GROUND = 24.016;

    private record Cut(Vec3 from, Vec3 way, double range, double speed, long start) {}

    private record Crossing(Vec3 at, Vec3 way, double start) {}

    private static final List<Cut> CUTS = new ArrayList<>();
    private static final List<Crossing> CROSSINGS = new ArrayList<>();

    private WawiLights() {
    }

    static void cut(Vec3 from, Vec3 way, double range, double speed) {
        CUTS.add(new Cut(from, way.normalize(), range, speed, AnimClock.ticks()));
    }

    static void crossing(Vec3 at, Vec3 way) {
        CROSSINGS.add(new Crossing(at, way.normalize(), AnimClock.ticks() + LATER));
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        long now = AnimClock.ticks();
        CUTS.removeIf(c -> (now - c.start) * c.speed >= c.range);
        CROSSINGS.removeIf(c -> now - c.start >= SPARK_TICKS);
        for (AbstractClientPlayer player : mc.level.players()) {
            PlayerAnimations.get(player.getId()).filter(p -> p.id().equals(WawiClips.STEEL_CROSS)).map(PlayerAnimations.Playing::clip)
                    .filter(clip -> clip.drawnTick(now) >= CROSSING && clip.drawnTick(now - 1) < CROSSING)
                    .ifPresent(clip -> crossing(crossingPoint(player, clip, now), Vec3.directionFromRotation(0, player.getYRot())));
        }
    }

    /** Between the two blades, or where this player's own eyes see them. */
    private static Vec3 crossingPoint(AbstractClientPlayer player, ClipPlayback clip, double now) {
        Minecraft mc = Minecraft.getInstance();
        if (player == mc.player && mc.options.getCameraType().isFirstPerson()) {
            return player.getEyePosition().add(player.getLookAngle().scale(1.1)).add(player.getUpVector(1).scale(-0.12));
        }
        double[] right = BladeReach.at(clip, false, now + LATER, 1, MIDDLE_OF_BLADE);
        double[] left = BladeReach.at(clip, true, now + LATER, 1, MIDDLE_OF_BLADE);
        double side = (right[0] + left[0]) / 2 * (player.getMainArm() == HumanoidArm.LEFT ? -1 : 1);
        double up = GROUND - (right[1] + left[1]) / 2;
        double ahead = -(right[2] + left[2]) / 2;
        return player.position().add(new Vec3(side, up, ahead).scale(PIXEL * player.getScale()).yRot(-player.yBodyRot * Mth.DEG_TO_RAD));
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        CUTS.clear();
        CROSSINGS.clear();
    }

    @SubscribeEvent
    public static void onStage(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || mc.level == null
                || CUTS.isEmpty() && CROSSINGS.isEmpty()) {
            return;
        }
        double now = AnimClock.ticks() + (double) event.getPartialTick().getGameTimeDeltaPartialTick(false);
        PoseStack poses = event.getPoseStack();
        Vec3 camera = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        poses.pushPose();
        poses.translate(-camera.x, -camera.y, -camera.z);
        for (Cut c : CUTS) {
            float age = (float) (now - c.start);
            double flown = age * c.speed;
            float left = (float) ((c.range - flown) / c.speed);
            if (left > 0) {
                Vec3 at = c.from.add(c.way.scale(flown));
                poses.pushPose();
                poses.translate(at.x, at.y, at.z);
                AirCutLook.draw(poses, buffers, c.way, CUT_HALF_WIDTH, (float) flown,
                        Mth.clamp(0.35F + age / CUT_FADES_IN, 0, 1) * Mth.clamp(left / 2.5F, 0, 1));
                poses.popPose();
            }
        }
        for (Crossing c : CROSSINGS) {
            if (now < c.start) {
                continue;
            }
            poses.pushPose();
            poses.translate(c.at.x, c.at.y, c.at.z);
            sparks(poses, buffers, c, (float) (now - c.start));
            poses.popPose();
        }
        poses.popPose();
        buffers.endBatch();
    }

    /** A star with the two lines of the blades, gone in three ticks, and bits of light that fly out and fall. */
    private static void sparks(PoseStack poses, MultiBufferSource buffers, Crossing c, float age) {
        float flash = Mth.clamp(1 - age / 3, 0, 1);
        if (flash > 0) {
            EnergyShapes.halo(poses, buffers, VIOLET, 0.55F, 0.6F * flash * flash);
            poses.pushPose();
            WorldEffects.face(poses, c.way);
            double reach = 0.35 + 0.45 * (1 - flash * flash);
            for (int i = 0; i < 4; i++) {
                double angle = Math.toRadians(38 + (i % 2) * 104 + (i / 2) * 180);
                Vec3 end = new Vec3(Math.cos(angle), Math.sin(angle), 0).scale(reach);
                EnergyShapes.tail(poses, buffers, EnergyShapes.GLOW, VIOLET, end, 0.075F * flash, flash);
                EnergyShapes.tail(poses, buffers, EnergyShapes.BODY, WHITE, end.scale(0.8), 0.028F * flash, flash);
            }
            poses.popPose();
        }
        RandomSource random = RandomSource.create((long) c.start * 7919);
        for (int i = 0; i < SPARKS; i++) {
            Vec3 speed = new Vec3(random.nextGaussian(), random.nextGaussian() * 0.8 + 0.5, random.nextGaussian()).normalize()
                    .add(c.way.scale(0.5)).scale(0.1 + 0.13 * random.nextDouble());
            float lasts = SPARK_TICKS * (0.5F + 0.5F * random.nextFloat());
            float left = 1 - age / lasts;
            if (left <= 0) {
                continue;
            }
            // The air stops them.
            double gone = (1 - Math.pow(0.86, age)) / 0.14;
            Vec3 at = speed.scale(gone).add(0, -GRAVITY * age * age / 2, 0);
            Vec3 going = speed.scale(Math.pow(0.86, age)).add(0, -GRAVITY * age, 0);
            poses.pushPose();
            poses.translate(at.x, at.y, at.z);
            Vec3 tail = going.scale(-Math.min(1.3, age + 0.2));
            EnergyShapes.tail(poses, buffers, EnergyShapes.GLOW, VIOLET, tail, 0.03F, left);
            EnergyShapes.tail(poses, buffers, EnergyShapes.BODY, WHITE, tail.scale(0.7), 0.013F, left);
            poses.popPose();
        }
    }
}
