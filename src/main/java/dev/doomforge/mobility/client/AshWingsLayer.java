package dev.doomforge.mobility.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.doomforge.anim.client.AnimatedPlayerModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;

/** The ash wings on the back of any player who glides, seen from outside. */
final class AshWingsLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private final AshWings wings = new AshWings();

    AshWingsLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack poses, MultiBufferSource buffers, int light, AbstractClientPlayer player,
            float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float headYaw, float headPitch) {
        float open = GlideLook.open(player, partialTick);
        if (open <= 0 || player.isInvisible()) {
            return;
        }
        poses.pushPose();
        if (getParentModel() instanceof AnimatedPlayerModel model) {
            model.followTorso(poses);
        }
        wings.draw(poses, buffers, light, open, GlideLook.beat(player, partialTick));
        poses.popPose();
    }
}
