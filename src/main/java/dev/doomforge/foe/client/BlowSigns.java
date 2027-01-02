package dev.doomforge.foe.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.doomforge.foe.FoeMove;
import dev.doomforge.foe.core.BlowCue;
import dev.doomforge.foe.core.BlowShape;
import dev.doomforge.foe.core.StrikePhase;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/**
 * With the new core, the drawing of the blow that is coming ({@link BlowCue}): a thin line for a thrust, an arc at the
 * height at which a sweep goes by, a circle for what comes from all around. White if steel turns it back, red if not. It
 * says how the blow comes, not how far it reaches.
 */
final class BlowSigns {
    private static final int WHITE = 0xF4F1E6;
    private static final int RED = 0xFF4A38;
    private static final float THICK = 0.035f;
    private static final float ON_FLOOR = 0.06f;
    /** A low sweep. Further up and nearer to it than it goes: at the player's own feet it would be under their hearts. */
    private static final float SHINS = 0.35f;
    private static final float CHEST = 1.15f;
    private static final float LINE = 2.6f;
    /** Degrees to each side. */
    private static final int ARC = 65;
    private static final int STEP = 5;
    /** The last ticks of the warning, in which it lights up. */
    private static final float SOON = 5;

    private BlowSigns() {
    }

    static void draw(LivingEntity entity, FoeMove move, float partialTick, PoseStack pose, MultiBufferSource buffers) {
        if (move.phase(entity, partialTick) != StrikePhase.WINDUP) {
            return;
        }
        float t = move.elapsed(entity, partialTick);
        float soon = Mth.clamp((t - move.windup() + SOON) / SOON, 0, 1);
        int alpha = (int) (Mth.clamp(t / 3, 0, 1) * (110 + 120 * soon));
        int color = alpha << 24 | (move.power().steel() ? WHITE : RED);
        float out = 0.9f + entity.getBbWidth() / 2;
        switch (move.cue()) {
            case THRUST -> strip(entity, partialTick, pose, buffers, color, CHEST, out - 0.4f, LINE * Mth.clamp(t / 5, 0, 1));
            case SWEEP_LOW -> arc(entity, partialTick, pose, buffers, color, SHINS, out - 0.6f, ARC);
            case SWEEP_HIGH -> arc(entity, partialTick, pose, buffers, color, (float) BlowShape.HIGH_SWEEP, out, ARC);
            case RING -> arc(entity, partialTick, pose, buffers, color, ON_FLOOR, out + 0.5f, 180);
            case PLAIN, FEINT -> {
            }
        }
    }

    private static PoseStack.Pose ahead(LivingEntity entity, float partialTick, PoseStack pose) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot)));
        PoseStack.Pose last = pose.last();
        pose.popPose();
        return last;
    }

    /** Straight ahead, as a cross of two ribbons: one of them is seen from anywhere. */
    private static void strip(LivingEntity entity, float partialTick, PoseStack pose, MultiBufferSource buffers, int color, float height,
            float from, float length) {
        PoseStack.Pose at = ahead(entity, partialTick, pose);
        VertexConsumer out = buffers.getBuffer(RenderType.debugQuads());
        float to = from + length;
        quad(out, at, color, -THICK, height, from, THICK, height, from, THICK, height, to, -THICK, height, to);
        quad(out, at, color, 0, height - THICK, from, 0, height + THICK, from, 0, height + THICK, to, 0, height - THICK, to);
    }

    /** A flat band and an upright one, for the same reason. */
    private static void arc(LivingEntity entity, float partialTick, PoseStack pose, MultiBufferSource buffers, int color, float height,
            float radius, int side) {
        PoseStack.Pose at = ahead(entity, partialTick, pose);
        VertexConsumer out = buffers.getBuffer(RenderType.debugQuads());
        for (int a = -side; a < side; a += STEP) {
            float sinA = Mth.sin(a * Mth.DEG_TO_RAD);
            float cosA = Mth.cos(a * Mth.DEG_TO_RAD);
            float sinB = Mth.sin((a + STEP) * Mth.DEG_TO_RAD);
            float cosB = Mth.cos((a + STEP) * Mth.DEG_TO_RAD);
            float in = radius - THICK;
            float far = radius + THICK;
            quad(out, at, color, sinA * in, height, cosA * in, sinA * far, height, cosA * far, sinB * far, height, cosB * far,
                    sinB * in, height, cosB * in);
            quad(out, at, color, sinA * radius, height - THICK, cosA * radius, sinA * radius, height + THICK, cosA * radius,
                    sinB * radius, height + THICK, cosB * radius, sinB * radius, height - THICK, cosB * radius);
        }
    }

    private static void quad(VertexConsumer out, PoseStack.Pose at, int color, float... corners) {
        for (int i = 0; i < corners.length; i += 3) {
            out.addVertex(at, corners[i], corners[i + 1], corners[i + 2]).setColor(color);
        }
    }
}
