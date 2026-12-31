package dev.doomforge.bestiary.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.doomforge.bestiary.Cinderling;
import dev.doomforge.bestiary.core.CinderFuse;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** Dead, it goes from black to white hot before it bursts. */
final class CinderlingRenderer extends CreatureRenderer<Cinderling, CinderlingModel> {
    CinderlingRenderer(EntityRendererProvider.Context context) {
        super(context, new CinderlingModel(context.bakeLayer(BestiaryClient.CINDERLING)), "cinderling", 0.45f);
        addLayer(new Heat(this));
    }

    private static final class Heat extends RenderLayer<Cinderling, CinderlingModel> {
        private static final RenderType HOT = RenderType.entityTranslucentEmissive(texture("cinderling_hot"));

        Heat(RenderLayerParent<Cinderling, CinderlingModel> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, Cinderling entity, float swing,
                float amount, float partialTick, float age, float headYaw, float headPitch) {
            if (entity.deathTime > 0 && !entity.quietly()) {
                float heat = 0.25f + 0.75f * CinderFuse.heat(entity.deathTime + partialTick);
                getParentModel().root().render(pose, buffers.getBuffer(HOT), LightTexture.FULL_BRIGHT,
                        OverlayTexture.pack(OverlayTexture.u(Math.max(0, heat - 0.6f)), OverlayTexture.v(false)),
                        (int) (heat * 255) << 24 | 0xFFFFFF);
            }
        }
    }
}
