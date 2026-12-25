package dev.doomforge.bestiary.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.doomforge.bestiary.LanternOrb;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** Golden while it is the wraith's, green once the aegis has sent it back. */
final class OrbRenderer extends EntityRenderer<LanternOrb> {
    private static final ResourceLocation OWN = CreatureRenderer.texture("wraith_orb");
    private static final ResourceLocation RETURNED = CreatureRenderer.texture("wraith_orb_returned");

    OrbRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(LanternOrb orb, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = orb.tickCount + partialTick;
        Vector3f at = pose.last().pose().transformPosition(new Vector3f(0, orb.getBbHeight() / 2, 0));
        float half = 0.42f * Math.min(1, (age + 1) / 4) + 0.03f * Mth.sin(age * 0.9f);
        Billboard.draw(buffers.getBuffer(RenderType.entityTranslucentEmissive(getTextureLocation(orb))), at,
                entityRenderDispatcher.cameraOrientation(), half, age * 0.22f, -1);
        super.render(orb, yaw, partialTick, pose, buffers, light);
    }

    @Override
    protected int getBlockLightLevel(LanternOrb orb, BlockPos pos) {
        return 15;
    }

    @Override
    public ResourceLocation getTextureLocation(LanternOrb orb) {
        return orb.returned() ? RETURNED : OWN;
    }
}
