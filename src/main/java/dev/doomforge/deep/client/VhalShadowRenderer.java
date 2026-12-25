package dev.doomforge.deep.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.doomforge.deep.VhalShadow;
import javax.annotation.Nullable;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

/** The Echo of a cut: his shape in violet light, clearer as the blow comes. */
final class VhalShadowRenderer extends MobRenderer<VhalShadow, VhalModel<VhalShadow>> {
    private static final ResourceLocation SHADE = VhalRenderer.texture("shadow");
    private static final float CLEAR_AFTER = 16;

    VhalShadowRenderer(EntityRendererProvider.Context context) {
        super(context, new VhalModel<>(context.bakeLayer(DeepClient.BODY)), 0);
    }

    @Override
    public ResourceLocation getTextureLocation(VhalShadow shadow) {
        return SHADE;
    }

    @Override
    public void render(VhalShadow shadow, float yaw, float partialTick, PoseStack poses, MultiBufferSource buffers, int light) {
        float t = shadow.tickCount + partialTick;
        float seen = Mth.clamp(0.3F + 0.5F * t / CLEAR_AFTER, 0, 0.8F) * (0.92F + 0.08F * Mth.sin(t * 1.3F));
        model.tint = FastColor.ARGB32.color(Mth.floor(seen * 255), 255, 255, 255);
        super.render(shadow, yaw, partialTick, poses, buffers, LightTexture.FULL_BRIGHT);
    }

    @Nullable
    @Override
    protected RenderType getRenderType(VhalShadow shadow, boolean visible, boolean ghostly, boolean glowing) {
        return RenderType.entityTranslucentEmissive(SHADE);
    }
}
