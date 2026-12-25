package dev.doomforge.rival.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.doomforge.DoomForge;
import dev.doomforge.deep.client.FloorLight;
import dev.doomforge.rival.Ysra;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * Light with nobody to carry it: where Ysra is going to come out, and in her dark the runes of the pillars and the edge
 * of the floor. Drawn apart from her, for she may be behind whoever looks.
 */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class VeilLight {
    private static final int GREEN = 0x3DDC84;
    private static final int PALE = 0xB4FFD6;
    private static final int VIOLET = 0x8A6FC0;
    private static final double SEEN_FROM = 64;
    private static final int DASHES = 40;
    /** The rim takes this much of the floor. */
    private static final double EDGE = 1;
    /** Just out of the face of a pillar. */
    private static final float FACE = 0.508F;

    private VeilLight() {
    }

    @SubscribeEvent
    public static void onStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES || Blackout.all().isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float dark = Blackout.shown(partial);
        Vec3 camera = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer out = buffers.getBuffer(FloorLight.BRIGHT);
        PoseStack pose = event.getPoseStack();
        for (Ysra ysra : Blackout.all()) {
            if (ysra.position().distanceToSqr(camera) > SEEN_FROM * SEEN_FROM) {
                continue;
            }
            float time = ysra.tickCount + partial;
            Vec3 mark = ysra.mark();
            if (mark != null) {
                pose.pushPose();
                pose.translate(mark.x - camera.x, mark.y - camera.y, mark.z - camera.z);
                mark(out, pose.last(), ysra.stanceAge() + partial, time);
                pose.popPose();
            }
            if (dark > 0 && ysra.dark()) {
                floor(mc, ysra.floor(), out, pose, camera, dark, time);
            }
        }
        buffers.endBatch(FloorLight.BRIGHT);
    }

    /** A circle that closes on the place, and a thread of light where she is going to be. */
    private static void mark(VertexConsumer out, PoseStack.Pose at, float age, float time) {
        float t = Mth.clamp(age / 12, 0, 1);
        double ring = Mth.lerp(t, 2.0, 0.7);
        int bright = FloorLight.argb(PALE, 0.9F);
        FloorLight.ring(out, at, 0, 1.1, 0.03F, FloorLight.argb(GREEN, 0.5F * t), FloorLight.argb(GREEN, 0.05F));
        FloorLight.ring(out, at, ring - 0.09, ring + 0.09, 0.04F, bright, bright);
        for (int i = 0; i < 5; i++) {
            double a = i * 2 * Math.PI / 5 + time * 0.12;
            FloorLight.arc(out, at, a - 0.13, a + 0.13, ring - 0.32, ring + 0.32, 0.045F, bright, FloorLight.argb(GREEN, 0.2F), 2);
        }
        float high = 2.6F * t;
        float wide = 0.05F + 0.05F * t;
        upright(out, at, -wide, wide, 0, high, 0, 0, FloorLight.argb(PALE, 0.8F), FloorLight.argb(GREEN, 0));
        upright(out, at, 0, 0, 0, high, -wide, wide, FloorLight.argb(PALE, 0.8F), FloorLight.argb(GREEN, 0));
    }

    private static void floor(Minecraft mc, Ysra.Floor floor, VertexConsumer out, PoseStack pose, Vec3 camera, float dark, float time) {
        pose.pushPose();
        pose.translate(floor.middle().x - camera.x, floor.middle().y - camera.y, floor.middle().z - camera.z);
        double r = floor.radius() - EDGE;
        int edge = FloorLight.argb(VIOLET, 0.85F * dark);
        for (int i = 0; i < DASHES; i++) {
            double a = 2 * Math.PI * i / DASHES;
            FloorLight.arc(out, pose.last(), a, a + 0.09, r - 0.13, r, 0.05F, edge, edge, 1);
        }
        pose.popPose();
        for (BlockPos foot : floor.pillars()) {
            if (mc.level == null || mc.level.getBlockState(foot).getCollisionShape(mc.level, foot).isEmpty()) {
                continue; // Nobody left it standing.
            }
            pose.pushPose();
            pose.translate(foot.getX() + 0.5 - camera.x, foot.getY() - camera.y, foot.getZ() + 0.5 - camera.z);
            float lit = dark * (0.8F + 0.2F * Mth.sin(time * 0.08F + foot.getX()));
            FloorLight.ring(out, pose.last(), 0.6, 1.9, 0.03F, FloorLight.argb(GREEN, 0.3F * lit), FloorLight.argb(GREEN, 0));
            for (int side = 0; side < 4; side++) {
                rune(out, pose.last(), side, lit);
            }
            pose.popPose();
        }
    }

    /** A needle with its eye, standing on one face. */
    private static void rune(VertexConsumer out, PoseStack.Pose at, int side, float lit) {
        int body = FloorLight.argb(GREEN, 0.9F * lit);
        int tip = FloorLight.argb(PALE, lit);
        line(out, at, side, -0.05F, 0.05F, 0.3F, 2.1F, body, body);
        line(out, at, side, -0.17F, 0.17F, 2.1F, 2.2F, tip, tip);
        line(out, at, side, -0.17F, -0.08F, 2.2F, 2.7F, tip, tip);
        line(out, at, side, 0.08F, 0.17F, 2.2F, 2.7F, tip, tip);
        line(out, at, side, -0.17F, 0.17F, 2.7F, 2.8F, tip, tip);
        line(out, at, side, -0.26F, 0.26F, 1.2F, 1.28F, body, body);
        line(out, at, side, -0.18F, 0.18F, 0.85F, 0.92F, body, body);
    }

    private static void line(VertexConsumer out, PoseStack.Pose at, int side, float a, float b, float low, float high, int bottom, int top) {
        float f = side < 2 ? FACE : -FACE;
        if (side % 2 == 0) {
            upright(out, at, a, b, low, high, f, f, bottom, top);
        } else {
            upright(out, at, f, f, low, high, a, b, bottom, top);
        }
    }

    private static void upright(VertexConsumer out, PoseStack.Pose at, float x0, float x1, float low, float high,
            float z0, float z1, int bottom, int top) {
        out.addVertex(at, x0, low, z0).setColor(bottom);
        out.addVertex(at, x1, low, z1).setColor(bottom);
        out.addVertex(at, x1, high, z1).setColor(top);
        out.addVertex(at, x0, high, z0).setColor(top);
    }
}
