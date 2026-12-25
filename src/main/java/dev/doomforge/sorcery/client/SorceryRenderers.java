package dev.doomforge.sorcery.client;

import dev.doomforge.DoomForge;
import dev.doomforge.sorcery.SorceryEntities;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Renderers of the sorcery entities. The bolt has no model: its particles are the whole look. */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class SorceryRenderers {
    private SorceryRenderers() {
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(SorceryEntities.ARCANE_BOLT.get(), NoopRenderer::new);
        event.registerEntityRenderer(SorceryEntities.CONVERGENCE_SPHERE.get(), ConvergenceSphereRenderer::new);
        event.registerEntityRenderer(SorceryEntities.ARCANE_CUT.get(), ArcaneCutRenderer::new);
    }

    @SubscribeEvent
    public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model skin : event.getSkins()) {
            PlayerRenderer renderer = event.getSkin(skin);
            if (renderer != null) {
                renderer.addLayer(new ConvergenceHandLayer(renderer));
                renderer.addLayer(new EdgeGlow.InHand(renderer));
            }
        }
    }
}
