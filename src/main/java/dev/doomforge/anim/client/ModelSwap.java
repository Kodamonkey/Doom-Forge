package dev.doomforge.anim.client;

import dev.doomforge.DoomForge;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Gives both player renderers the animated model. Runs on every resource reload, which rebuilds them. */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class ModelSwap {
    private ModelSwap() {
    }

    @SubscribeEvent
    public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        swap(event, PlayerSkin.Model.WIDE, false);
        swap(event, PlayerSkin.Model.SLIM, true);
    }

    private static void swap(EntityRenderersEvent.AddLayers event, PlayerSkin.Model skin, boolean slim) {
        PlayerRenderer renderer = event.getSkin(skin);
        if (renderer != null) {
            renderer.model = new AnimatedPlayerModel(
                    event.getContext().bakeLayer(slim ? ModelLayers.PLAYER_SLIM : ModelLayers.PLAYER), slim);
        }
    }
}
