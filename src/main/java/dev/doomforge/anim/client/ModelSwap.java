package dev.doomforge.anim.client;

import dev.doomforge.DoomForge;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.entity.layers.CapeLayer;
import net.minecraft.client.renderer.entity.layers.ElytraLayer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.ParrotOnShoulderLayer;
import net.minecraft.client.resources.PlayerSkin;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * Gives both player renderers the animated model, and armor that bends with it. Runs on every resource
 * reload, which rebuilds them.
 */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class ModelSwap {
    private ModelSwap() {
    }

    @SubscribeEvent
    public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        swap(event, PlayerSkin.Model.WIDE, false, ModelLayers.PLAYER,
                ModelLayers.PLAYER_INNER_ARMOR, ModelLayers.PLAYER_OUTER_ARMOR);
        swap(event, PlayerSkin.Model.SLIM, true, ModelLayers.PLAYER_SLIM,
                ModelLayers.PLAYER_SLIM_INNER_ARMOR, ModelLayers.PLAYER_SLIM_OUTER_ARMOR);
    }

    private static void swap(EntityRenderersEvent.AddLayers event, PlayerSkin.Model skin, boolean slim,
            ModelLayerLocation body, ModelLayerLocation inner, ModelLayerLocation outer) {
        PlayerRenderer renderer = event.getSkin(skin);
        if (renderer == null) {
            return;
        }
        var context = event.getContext();
        renderer.model = new AnimatedPlayerModel(context.bakeLayer(body), slim);
        for (int i = 0; i < renderer.layers.size(); i++) {
            // Exactly Minecraft's layer: a subclass is another mod's and draws its own way.
            Class<?> kind = renderer.layers.get(i).getClass();
            if (kind == HumanoidArmorLayer.class) {
                renderer.layers.set(i, new HumanoidArmorLayer<>(renderer,
                        new JointedArmorModel(context.bakeLayer(inner), 0.5F),
                        new JointedArmorModel(context.bakeLayer(outer), 1.0F), context.getModelManager()));
            } else if (kind == CapeLayer.class || kind == ElytraLayer.class || kind == ParrotOnShoulderLayer.class) {
                renderer.layers.set(i, new TorsoLayer(renderer, renderer.layers.get(i)));
            }
        }
    }
}
