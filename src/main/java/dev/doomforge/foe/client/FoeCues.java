package dev.doomforge.foe.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.doomforge.DoomForge;
import dev.doomforge.foe.FoeMove;
import dev.doomforge.foe.core.BlowPower;
import dev.doomforge.foe.core.StrikePhase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Vector3f;

/** The lights that say what kind of blow is coming, and the stars of whoever is staggered. They always face the camera. */
final class FoeCues {
    private static final ResourceLocation STRONG = texture("strong");
    private static final ResourceLocation UNSTOPPABLE = texture("unstoppable");
    private static final ResourceLocation MAGIC = texture("magic");
    private static final ResourceLocation GLINT = texture("glint");
    private static final ResourceLocation DAZED = texture("dazed");
    /** Blocks towards the camera, so that the body does not hide them. */
    private static final float IN_FRONT = 0.45f;
    private static final int STARS = 3;

    private FoeCues() {
    }

    static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "textures/foe/" + name + ".png");
    }

    static void draw(LivingEntity entity, FoeMove move, Object model, float partialTick, PoseStack pose,
            MultiBufferSource buffers) {
        float t = move.elapsed(entity, partialTick);
        if (move.staggered()) {
            stars(entity, move, model, partialTick, pose, buffers);
        } else if (move.phase(entity, partialTick) != StrikePhase.WINDUP) {
            return;
        } else if (move.id().equals(FoeMove.BOW)) {
            draw(entity, spot(entity, model, 0.05f, entity.getEyeHeight() - 0.15f, 0.75f), GLINT,
                    0.9f * pop(t, 3), t * 18, partialTick, pose, buffers);
        } else if (move.power() == BlowPower.MAGIC) {
            float grown = Mth.clamp(t / move.windup() * 1.6f, 0, 1);
            draw(entity, spot(entity, model, 0.45f, entity.getBbHeight() * 0.95f, 0.2f), MAGIC,
                    (0.3f + 0.35f * grown) * size(entity) * Math.min(1, t / 2), t * 6, partialTick, pose, buffers);
        } else if (move.power() != BlowPower.NORMAL) {
            boolean strong = move.power() == BlowPower.STRONG;
            draw(entity, spot(entity, model, 0.25f, entity.getBbHeight() + 0.25f, 0), strong ? STRONG : UNSTOPPABLE,
                    (strong ? 1.15f : 1.05f) * size(entity) * pop(t, 6), strong ? 0 : t * 5, partialTick, pose, buffers);
        }
    }

    static float size(LivingEntity entity) {
        return Mth.clamp(0.55f + entity.getBbHeight() * 0.25f, 0.7f, 2);
    }

    /** Bursts, and then stays small, beating, until the blow lands. */
    private static float pop(float t, float fading) {
        float burst = Mth.clamp(t / 1.5f, 0, 1) * (1.3f - 0.75f * Mth.clamp((t - 2) / fading, 0, 1));
        return burst * (1 + 0.12f * Mth.sin(t * 1.4f));
    }

    private static Vector3f spot(LivingEntity entity, Object model, float right, float up, float ahead) {
        Vector3f own = model instanceof PosesBlows poses ? poses.cueSpot(entity) : null;
        return own != null ? own : new Vector3f(right * Math.max(1, entity.getBbWidth()), up,
                ahead * Math.max(1, entity.getBbWidth()));
    }

    private static void stars(LivingEntity entity, FoeMove move, Object model, float partialTick, PoseStack pose,
            MultiBufferSource buffers) {
        float shown = move.slumped(entity, partialTick);
        float radius = 0.2f + entity.getBbWidth() * 0.35f;
        Vector3f own = model instanceof PosesBlows poses ? poses.starSpot(entity) : null;
        Vector3f round = own != null ? own : new Vector3f(0, entity.getBbHeight() * 0.92f + 0.15f, 0.15f);
        for (int i = 0; i < STARS; i++) {
            float a = (entity.tickCount + partialTick) * 0.22f + i * Mth.TWO_PI / STARS;
            draw(entity, new Vector3f(Mth.cos(a) * radius, 0, Mth.sin(a) * radius).add(round), DAZED, 0.26f * shown, a * 40,
                    partialTick, pose, buffers);
        }
    }

    private static void draw(LivingEntity entity, Vector3f at, ResourceLocation texture, float size, float turn,
            float partialTick, PoseStack pose, MultiBufferSource buffers) {
        draw(entity, at, texture, 0, 1, size, turn, partialTick, pose, buffers);
    }

    /**
     * @param at    to the right of the body, up and ahead
     * @param left  of the texture, from 0 to 1, like {@code right}
     */
    static void draw(LivingEntity entity, Vector3f at, ResourceLocation texture, float left, float right, float size, float turn,
            float partialTick, PoseStack pose, MultiBufferSource buffers) {
        if (size <= 0.01f) {
            return;
        }
        float yaw = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot) * Mth.DEG_TO_RAD;
        float sin = Mth.sin(yaw);
        float cos = Mth.cos(yaw);
        pose.pushPose();
        pose.translate(-sin * at.z - cos * at.x, at.y, cos * at.z - sin * at.x);
        pose.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
        pose.translate(0, 0, IN_FRONT);
        pose.mulPose(Axis.ZP.rotationDegrees(turn));
        pose.scale(size, size, size);
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucentEmissive(texture));
        PoseStack.Pose last = pose.last();
        corner(out, last, -0.5f, -0.5f, left, 1);
        corner(out, last, 0.5f, -0.5f, right, 1);
        corner(out, last, 0.5f, 0.5f, right, 0);
        corner(out, last, -0.5f, 0.5f, left, 0);
        pose.popPose();
    }

    private static void corner(VertexConsumer out, PoseStack.Pose pose, float x, float y, float u, float v) {
        out.addVertex(pose, x, y, 0).setColor(255, 255, 255, 255).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
    }
}
