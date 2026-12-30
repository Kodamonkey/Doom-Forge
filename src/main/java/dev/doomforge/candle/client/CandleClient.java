package dev.doomforge.candle.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.doomforge.DoomForge;
import dev.doomforge.candle.CandleEntities;
import dev.doomforge.candle.CandleSoldier;
import dev.doomforge.candle.core.Soldier;
import java.util.function.Supplier;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** How the soldiers of the candle look. */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class CandleClient {
    private CandleClient() {
    }

    @SubscribeEvent
    public static void onLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        for (Soldier who : Soldier.values()) {
            event.registerLayerDefinition(layer(who), shape(who));
        }
    }

    @SubscribeEvent
    public static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
        add(event, CandleEntities.CANDLE.get(), Soldier.CANDLE);
        add(event, CandleEntities.ARCHER.get(), Soldier.ARCHER);
        add(event, CandleEntities.SERGEANT.get(), Soldier.SERGEANT);
        event.registerEntityRenderer(CandleEntities.STUB.get(), ThrownItemRenderer::new);
    }

    private static void add(EntityRenderersEvent.RegisterRenderers event, EntityType<? extends CandleSoldier> type, Soldier who) {
        event.registerEntityRenderer(type, context -> new Renderer(context, who));
    }

    private static ModelLayerLocation layer(Soldier who) {
        return new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, who.id()), "main");
    }

    private static Supplier<LayerDefinition> shape(Soldier who) {
        return switch (who) {
            case CANDLE -> CandleShape::create;
            case ARCHER -> CandleArcherShape::create;
            case SERGEANT -> CandleSergeantShape::create;
        };
    }

    private static final class Renderer extends MobRenderer<CandleSoldier, CandleModel> {
        private final ResourceLocation skin;

        private Renderer(EntityRendererProvider.Context context, Soldier who) {
            super(context, new CandleModel(context.bakeLayer(layer(who))), who == Soldier.SERGEANT ? 0.55F : 0.45F);
            skin = texture(who.id());
            RenderType lit = RenderType.eyes(texture(who.id() + "_glow"));
            addLayer(new RenderLayer<>(this) {
                @Override
                public void render(PoseStack pose, MultiBufferSource buffers, int light, CandleSoldier entity, float limbSwing, float amount,
                        float partialTick, float age, float yaw, float pitch) {
                    if (!entity.isInvisible()) {
                        getParentModel().renderToBuffer(pose, buffers.getBuffer(lit), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
                    }
                }
            });
        }

        private static ResourceLocation texture(String name) {
            return ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "textures/entity/candle/" + name + ".png");
        }

        @Override
        public ResourceLocation getTextureLocation(CandleSoldier entity) {
            return skin;
        }
    }
}
