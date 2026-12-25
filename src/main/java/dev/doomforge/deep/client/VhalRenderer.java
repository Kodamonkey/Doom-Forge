package dev.doomforge.deep.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.doomforge.DoomForge;
import dev.doomforge.deep.Vhal;
import dev.doomforge.deep.core.VhalBlows;
import dev.doomforge.deep.core.VhalPhase;
import dev.doomforge.deep.core.VhalPoser;
import dev.doomforge.deep.core.VhalStages.Stage;
import dev.doomforge.foe.FoeMove;
import javax.annotation.Nullable;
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

/** He, the fire inside him, and the ash he turns to. */
final class VhalRenderer extends MobRenderer<Vhal, VhalModel<Vhal>> {
    static final ResourceLocation BODY = texture("vhal");
    private static final ResourceLocation ASH = texture("ash");
    private static final ResourceLocation[] GLOW = {texture("glow_1"), texture("glow_2"), texture("glow_3")};

    VhalRenderer(EntityRendererProvider.Context context) {
        super(context, new VhalModel<>(context.bakeLayer(DeepClient.BODY)), 1.2F);
        addLayer(new Fire(this));
    }

    static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "textures/entity/vhal/" + name + ".png");
    }

    @Override
    public ResourceLocation getTextureLocation(Vhal vhal) {
        return BODY;
    }

    @Override
    public void render(Vhal vhal, float yaw, float partialTick, PoseStack poses, MultiBufferSource buffers, int light) {
        float ash = vhal.ash(partialTick);
        // What is left of him is what the first pass writes: see the ender dragon.
        model.tint = ash > 0 ? FastColor.ARGB32.color(Mth.floor(ash * 255), 255, 255, 255) : -1;
        super.render(vhal, yaw, partialTick, poses, buffers, light);
        model.tint = -1;
        FoeMove move = FoeMove.of(vhal);
        if (move != null && move.id().equals(VhalBlows.JUDGEMENT)) {
            JudgementLook.draw(vhal, move, partialTick, poses, buffers);
        }
    }

    @Nullable
    @Override
    protected RenderType getRenderType(Vhal vhal, boolean visible, boolean ghostly, boolean glowing) {
        return visible && model.tint != -1 ? RenderType.dragonExplosionAlpha(ASH) : super.getRenderType(vhal, visible, ghostly, glowing);
    }

    /** The furnace he carries lights him: he is never lost against the dark of the hall. */
    @Override
    protected int getBlockLightLevel(Vhal vhal, BlockPos pos) {
        return Math.max(13, super.getBlockLightLevel(vhal, pos));
    }

    /** Never turned over by a joke of a name. */
    @Override
    protected float getFlipDegrees(Vhal vhal) {
        return 0;
    }

    private static final class Fire extends RenderLayer<Vhal, VhalModel<Vhal>> {
        Fire(RenderLayerParent<Vhal, VhalModel<Vhal>> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack poses, MultiBufferSource buffers, int light, Vhal vhal, float walk, float pace,
                float partialTick, float age, float headYaw, float headPitch) {
            VhalModel<Vhal> model = getParentModel();
            float ash = vhal.ash(partialTick);
            if (ash > 0) {
                model.tint = -1;
                VertexConsumer rest = buffers.getBuffer(RenderType.entityDecal(BODY));
                model.renderToBuffer(poses, rest, light, OverlayTexture.NO_OVERLAY, -1);
                return;
            }
            if (vhal.isInvisible()) {
                return;
            }
            Stage stage = vhal.stage();
            VhalPhase phase = vhal.phase();
            float t = vhal.inStage(partialTick);
            float strength = 0.86F + 0.14F * Mth.sin(age * 0.16F);
            if (stage == Stage.ASLEEP) {
                strength *= 0.7F;
            } else if (stage == Stage.FALLING) {
                strength *= Mth.clamp(1.2F - t / 90, 0.15F, 1);
            }
            boolean grown = stage == Stage.CHANGING && t >= (phase == VhalPhase.HAMMER
                    ? VhalPoser.STRIKES_ANVIL[VhalPoser.STRIKES_ANVIL.length - 1] : VhalPoser.BLADE_OUT);
            int which = Math.min(GLOW.length - 1, phase.ordinal() + (grown ? 1 : 0));
            int c = Mth.floor(255 * strength);
            model.renderToBuffer(poses, buffers.getBuffer(RenderType.eyes(GLOW[which])), LightTexture.FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY, FastColor.ARGB32.color(255, c, c, c));
        }
    }
}
