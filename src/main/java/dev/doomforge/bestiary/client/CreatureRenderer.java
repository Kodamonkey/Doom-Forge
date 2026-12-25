package dev.doomforge.bestiary.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.doomforge.DoomForge;
import dev.doomforge.bestiary.MurkCreature;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** One texture, and over it what shines by itself. Their models fall down on their own. */
class CreatureRenderer<T extends MurkCreature, M extends CreatureModel<T>> extends MobRenderer<T, M> {
    private final ResourceLocation texture;

    CreatureRenderer(EntityRendererProvider.Context context, M model, String name, float shadow) {
        super(context, model, shadow);
        texture = texture(name);
        addLayer(new Glow<>(this, texture(name + "_glow")));
    }

    static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "textures/entity/" + name + ".png");
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return texture;
    }

    @Override
    protected float getFlipDegrees(T entity) {
        return 0;
    }

    private static final class Glow<T extends MurkCreature, M extends CreatureModel<T>> extends RenderLayer<T, M> {
        private final RenderType type;

        Glow(RenderLayerParent<T, M> parent, ResourceLocation texture) {
            super(parent);
            type = RenderType.eyes(texture);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity, float swing, float amount,
                float partialTick, float age, float headYaw, float headPitch) {
            if (!entity.isInvisible()) {
                getParentModel().root().render(pose, buffers.getBuffer(type), LightTexture.FULL_BRIGHT,
                        OverlayTexture.NO_OVERLAY);
            }
        }
    }
}
