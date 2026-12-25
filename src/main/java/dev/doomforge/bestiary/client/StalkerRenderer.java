package dev.doomforge.bestiary.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.doomforge.bestiary.Stalker;
import javax.annotation.Nullable;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

/** Shows as much of the body as its veil lets through. The eyes are in the layer that shines, so they always show. */
final class StalkerRenderer extends CreatureRenderer<Stalker, StalkerModel> {
    /** Fainter than this Minecraft draws nothing. */
    private static final float LEAST = 0.1f;

    StalkerRenderer(EntityRendererProvider.Context context) {
        super(context, new StalkerModel(context.bakeLayer(BestiaryClient.STALKER)), "stalker", 0.5f);
    }

    @Override
    public void render(Stalker entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        model.seen = entity.seen(partialTick);
        super.render(entity, yaw, partialTick, pose, buffers, light);
    }

    @Nullable
    @Override
    protected RenderType getRenderType(Stalker entity, boolean visible, boolean translucent, boolean glowing) {
        if (visible && model.seen < LEAST) {
            return null;
        }
        return visible && model.seen >= 1 ? RenderType.entityCutoutNoCull(getTextureLocation(entity))
                : super.getRenderType(entity, visible, translucent, glowing);
    }

    @Override
    protected float getShadowRadius(Stalker entity) {
        return super.getShadowRadius(entity) * entity.seen(1);
    }
}
