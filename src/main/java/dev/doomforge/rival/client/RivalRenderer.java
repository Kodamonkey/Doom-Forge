package dev.doomforge.rival.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.doomforge.DoomForge;
import dev.doomforge.rival.Rival;
import dev.doomforge.rival.core.Stance;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** Draws a rival with its skin, what shines of it, its white guard and the bar of its posture. */
public class RivalRenderer<T extends Rival, M extends RivalModel<T>> extends MobRenderer<T, M> {
    private static final ResourceLocation STAR = texture("shine_star");
    private static final ResourceLocation BAR = texture("posture_bar");
    /** Ticks in which the white light grows: when it is whole, it parries. */
    private static final float GROWS = 7;
    private static final float BAR_WIDE = 1.1F;
    private static final float BAR_HIGH = BAR_WIDE * 5 / 48;
    private static final double BAR_SEEN_FROM = 24;

    private final ResourceLocation skin;

    /** @param name of its skin, in {@code textures/rival}; with {@code _glow} after it, what shines */
    public RivalRenderer(EntityRendererProvider.Context context, M model, String name) {
        this(context, model, name, "shine_blade");
    }

    /** @param shine its blade all in white, on the same places of the texture */
    protected RivalRenderer(EntityRendererProvider.Context context, M model, String name, String shine) {
        super(context, model, 0.5F);
        skin = texture(name);
        addLayer(new Glow<>(this, RenderType.eyes(texture(name + "_glow")), RenderType.eyes(texture(shine))));
    }

    static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "textures/rival/" + name + ".png");
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return skin;
    }

    @Override
    public void render(T entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(entity, yaw, partialTick, pose, buffers, light);
        if (entity.isInvisible() || !entity.isAlive()) {
            return;
        }
        if (entity.stance() == Stance.SHINING && model.blade() != null) {
            shine(entity, partialTick, pose, buffers);
        }
        // Whoever fights it has it on the screen, where it never leaves the view: this one is for the others.
        if (entity.posture() < 0.995F && !RivalBar.shows(entity) && entityRenderDispatcher.distanceToSqr(entity) < BAR_SEEN_FROM * BAR_SEEN_FROM) {
            bar(entity, partialTick, pose, buffers);
        }
    }

    private static float shining(Rival entity, float partialTick) {
        return Mth.clamp((entity.stanceAge() + partialTick) / GROWS, 0, 1);
    }

    /** A white star that runs up the blade, and bursts when the guard begins to parry. */
    private void shine(T entity, float partialTick, PoseStack pose, MultiBufferSource buffers) {
        float t = entity.stanceAge() + partialTick;
        float grown = shining(entity, partialTick);
        float burst = Math.max(0, 1 - Math.abs(t - GROWS) / 2.5F);
        Vector3f at = model.locate(entity, KnightModel.SWORD, 0, 0, Mth.lerp(grown, -4, -model.bladeLength()));
        float turn = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot) * Mth.DEG_TO_RAD;
        float size = 0.35F + 0.55F * grown + 0.9F * burst + 0.06F * Mth.sin(t * 1.7F);
        pose.pushPose();
        pose.translate(-Mth.sin(turn) * at.z - Mth.cos(turn) * at.x, at.y, Mth.cos(turn) * at.z - Mth.sin(turn) * at.x);
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        pose.translate(0, 0, 0.3F);
        pose.mulPose(Axis.ZP.rotationDegrees(t * 4));
        quad(buffers.getBuffer(RenderType.entityTranslucentEmissive(STAR)), pose.last(), -size / 2, -size / 2, size / 2,
                size / 2, 0, 0, 1, 1, -1);
        pose.popPose();
    }

    /** Thin, and only while there is something to tell: it goes from amber to red, and beats once it is broken. */
    private void bar(T entity, float partialTick, PoseStack pose, MultiBufferSource buffers) {
        float left = entity.posture();
        boolean broken = entity.stance() == Stance.BROKEN;
        pose.pushPose();
        pose.translate(0, entity.getBbHeight() + 0.34F, 0);
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucentEmissive(BAR));
        float w = BAR_WIDE / 2;
        float h = BAR_HIGH / 2;
        quad(out, pose.last(), -w, -h, w, h, 0, 0, 1, 5 / 16F, -1);
        pose.translate(0, 0, 0.004F);
        float inside = w * 46 / 48;
        if (broken) {
            float beat = 0.55F + 0.45F * Mth.sin((entity.tickCount + partialTick) * 0.7F);
            quad(out, pose.last(), -inside, -h * 0.6F, inside, h * 0.6F, 1 / 48F, 11 / 16F, 47 / 48F, 14 / 16F,
                    FastColor.ARGB32.colorFromFloat(beat, 1, 1, 1));
        } else {
            // It empties towards the middle, as whoever watches the rival does.
            float half = inside * left;
            quad(out, pose.last(), -half, -h * 0.6F, half, h * 0.6F, 0.5F - left * 23 / 48F, 6 / 16F,
                    0.5F + left * 23 / 48F, 9 / 16F, left > 0.35F ? -1 : 0xFFFF7A5A);
        }
        pose.popPose();
    }

    private static void quad(VertexConsumer out, PoseStack.Pose pose, float x0, float y0, float x1, float y1, float u0,
            float v0, float u1, float v1, int color) {
        corner(out, pose, x0, y0, u0, v1, color);
        corner(out, pose, x1, y0, u1, v1, color);
        corner(out, pose, x1, y1, u1, v0, color);
        corner(out, pose, x0, y1, u0, v0, color);
    }

    private static void corner(VertexConsumer out, PoseStack.Pose pose, float x, float y, float u, float v, int color) {
        out.addVertex(pose, x, y, 0).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
    }

    /** Eyes and runes, in the dark too, and the blade while it is white. */
    private static final class Glow<T extends Rival, M extends RivalModel<T>> extends RenderLayer<T, M> {
        private final RenderType runes;
        private final RenderType white;

        private Glow(RenderLayerParent<T, M> of, RenderType runes, RenderType white) {
            super(of);
            this.runes = runes;
            this.white = white;
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity, float limbSwing, float amount,
                float partialTick, float age, float yaw, float pitch) {
            if (entity.isInvisible()) {
                return;
            }
            M model = getParentModel();
            // The runes go out with whoever wears them.
            float lit = model.dying > 0 ? 1 - model.dying : entity.deathTime > 0 ? Math.max(0, 1 - entity.deathTime / 12F)
                    : entity.stance() == Stance.BROKEN ? 0.45F : 0.92F + 0.08F * Mth.sin(age * 0.15F);
            model.renderToBuffer(pose, buffers.getBuffer(runes), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                    FastColor.ARGB32.colorFromFloat(1, lit, lit, lit));
            if (entity.stance() == Stance.SHINING && model.blade() != null) {
                float strength = shining(entity, partialTick) * 0.85F;
                pose.pushPose();
                model.follow(KnightModel.SWORD, pose);
                model.blade().render(pose, buffers.getBuffer(white), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                        FastColor.ARGB32.colorFromFloat(1, strength, strength, strength));
                pose.popPose();
            }
        }
    }
}
