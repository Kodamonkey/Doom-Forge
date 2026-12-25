package dev.doomforge.ruin.foundry.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.doomforge.DoomForge;
import dev.doomforge.ruin.foundry.FireJetBlock;
import dev.doomforge.ruin.foundry.FireJetEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/** The mouth of a fire jet gets hotter and hotter before it blows. */
final class FireJetRenderer implements BlockEntityRenderer<FireJetEntity> {
    private static final RenderType GLOW = RenderType.eyes(
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "textures/block/fire_jet_glow.png"));
    private static final double OVER = 0.506;

    FireJetRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(FireJetEntity jet, float partialTick, PoseStack poses, MultiBufferSource buffers, int light, int overlay) {
        float heat = jet.heat(partialTick);
        if (heat <= 0.02F) {
            return;
        }
        Direction out = jet.getBlockState().getValue(FireJetBlock.FACING);
        Vec3 normal = Vec3.atLowerCornerOf(out.getNormal());
        Vec3 up = out.getAxis() == Direction.Axis.Y ? new Vec3(0, 0, -1) : new Vec3(0, 1, 0);
        Vec3 right = up.cross(normal);
        poses.pushPose();
        poses.translate(0.5, 0.5, 0.5);
        Face.draw(poses.last(), buffers.getBuffer(GLOW), normal.scale(OVER).subtract(right.scale(0.5)).subtract(up.scale(0.5)),
                right, up, out, 0, 0, 1, 1, Math.round(255 * heat), LightTexture.FULL_BRIGHT);
        poses.popPose();
    }
}
