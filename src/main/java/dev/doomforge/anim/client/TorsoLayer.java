package dev.doomforge.anim.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;

/** Something worn on the back or the shoulders, which Minecraft draws in a fixed place: it goes with the torso. */
final class TorsoLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private final RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> worn;

    TorsoLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent,
            RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> worn) {
        super(parent);
        this.worn = worn;
    }

    @Override
    public void render(PoseStack poses, MultiBufferSource buffers, int light, AbstractClientPlayer player,
            float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw,
            float headPitch) {
        poses.pushPose();
        if (getParentModel() instanceof AnimatedPlayerModel model) {
            model.followTorso(poses);
        }
        worn.render(poses, buffers, light, player, limbSwing, limbSwingAmount, partialTick, ageInTicks, netHeadYaw,
                headPitch);
        poses.popPose();
    }
}
