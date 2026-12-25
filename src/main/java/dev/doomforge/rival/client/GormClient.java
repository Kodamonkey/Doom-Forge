package dev.doomforge.rival.client;

import dev.doomforge.DoomForge;
import dev.doomforge.rival.GormEntities;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** The body of the Anvilbreaker. */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class GormClient {
    static final ModelLayerLocation BODY =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "gorm"), "main");

    private GormClient() {
    }

    @SubscribeEvent
    public static void onLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(BODY, GormShape::create);
    }

    @SubscribeEvent
    public static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(GormEntities.GORM.get(), GormRenderer::new);
    }
}
