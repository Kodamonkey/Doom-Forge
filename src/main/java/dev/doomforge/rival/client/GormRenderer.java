package dev.doomforge.rival.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.doomforge.DoomForge;
import dev.doomforge.rival.Gorm;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

/** The crust, and the fire that never went out under it. */
final class GormRenderer extends MobRenderer<Gorm, GormModel> {
    private static final ResourceLocation BODY = texture("gorm");
    private static final RenderType SHUT = RenderType.eyes(texture("glow"));
    private static final RenderType LOOSE = RenderType.eyes(texture("glow_loose"));
    private static final RenderType OPEN = RenderType.eyes(texture("glow_open"));

    GormRenderer(EntityRendererProvider.Context context) {
        super(context, new GormModel(context.bakeLayer(GormClient.BODY)), 1.4F);
        addLayer(new Fire(this));
    }

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "textures/entity/gorm/" + name + ".png");
    }

    @Override
    public ResourceLocation getTextureLocation(Gorm gorm) {
        return BODY;
    }

    /** His own fire lights him: he is never lost against the dark of the hall. */
    @Override
    protected int getBlockLightLevel(Gorm gorm, BlockPos pos) {
        int own = gorm.deathTime > 0 ? Math.max(3, 15 - gorm.deathTime / 4) : gorm.act() == Gorm.Act.SEATED ? 9 : 13;
        return Math.max(own, super.getBlockLightLevel(gorm, pos));
    }

    /** He falls by himself: see the poser. */
    @Override
    protected float getFlipDegrees(Gorm gorm) {
        return 0;
    }

    private static final class Fire extends RenderLayer<Gorm, GormModel> {
        Fire(RenderLayerParent<Gorm, GormModel> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack poses, MultiBufferSource buffers, int light, Gorm gorm, float walk, float pace,
                float partialTick, float age, float headYaw, float headPitch) {
            if (gorm.isInvisible()) {
                return;
            }
            boolean open = gorm.open() || gorm.deathTime > 0;
            float strength = 0.82F + 0.12F * Mth.sin(age * 0.13F);
            if (gorm.deathTime > 0) {
                strength *= Mth.clamp(1.25F - (gorm.deathTime + partialTick) / 48, 0, 1);
            } else if (open) {
                strength = 0.88F + 0.12F * Mth.sin(age * 0.6F);
            } else if (gorm.act() == Gorm.Act.SEATED) {
                strength *= 0.45F;
            }
            int c = Mth.floor(255 * strength);
            if (c > 0) {
                getParentModel().renderToBuffer(poses, buffers.getBuffer(open ? OPEN : gorm.loose() ? LOOSE : SHUT),
                        LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, FastColor.ARGB32.color(255, c, c, c));
            }
        }
    }
}
