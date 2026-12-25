package dev.doomforge.bestiary.client;

import dev.doomforge.DoomForge;
import dev.doomforge.bestiary.BestiaryEntities;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** The bodies of the creatures and how they are drawn. */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class BestiaryClient {
    static final ModelLayerLocation CINDERLING = layer("cinderling");
    static final ModelLayerLocation STALKER = layer("stalker");
    static final ModelLayerLocation SLAG_SENTINEL = layer("slag_sentinel");
    static final ModelLayerLocation LANTERN_WRAITH = layer("lantern_wraith");

    private BestiaryClient() {
    }

    private static ModelLayerLocation layer(String name) {
        return new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, name), "main");
    }

    @SubscribeEvent
    public static void onLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(CINDERLING, CinderlingModel::create);
        event.registerLayerDefinition(STALKER, StalkerModel::create);
        event.registerLayerDefinition(SLAG_SENTINEL, SlagSentinelModel::create);
        event.registerLayerDefinition(LANTERN_WRAITH, LanternWraithModel::create);
    }

    @SubscribeEvent
    public static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(BestiaryEntities.CINDERLING.get(), CinderlingRenderer::new);
        event.registerEntityRenderer(BestiaryEntities.STALKER.get(), StalkerRenderer::new);
        event.registerEntityRenderer(BestiaryEntities.SLAG_SENTINEL.get(), c -> new CreatureRenderer<>(c,
                new SlagSentinelModel(c.bakeLayer(SLAG_SENTINEL)), "slag_sentinel", 0.9f));
        event.registerEntityRenderer(BestiaryEntities.LANTERN_WRAITH.get(), WraithRenderer::new);
        event.registerEntityRenderer(BestiaryEntities.LANTERN_ORB.get(), OrbRenderer::new);
    }
}
