package dev.doomforge.folk.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.doomforge.DoomForge;
import dev.doomforge.folk.FolkEntities;
import dev.doomforge.folk.Neighbour;
import dev.doomforge.folk.core.Who;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** How each neighbour looks. */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class FolkClient {
    private record Look(ModelLayerLocation layer, Supplier<LayerDefinition> shape, Function<ModelPart, FolkModel> model) {
        static Look of(Who who, Supplier<LayerDefinition> shape, Function<ModelPart, FolkModel> model) {
            return new Look(new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, who.id()), "main"), shape, model);
        }
    }

    private static final Map<Who, Look> LOOKS = new EnumMap<>(Map.of(
            Who.ZARZA, Look.of(Who.ZARZA, ZarzaShape::create, ZarzaModel::new),
            Who.YESCA, Look.of(Who.YESCA, YescaShape::create, YescaModel::new)));

    private FolkClient() {
    }

    @SubscribeEvent
    public static void onLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        LOOKS.values().forEach(look -> event.registerLayerDefinition(look.layer, look.shape));
    }

    @SubscribeEvent
    public static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
        LOOKS.forEach((who, look) -> event.registerEntityRenderer(FolkEntities.TYPES.get(who).get(), context -> new Renderer(context, who, look)));
    }

    private static final class Renderer extends MobRenderer<Neighbour, FolkModel> {
        /** How near the eyes may come to somebody, in blocks: as far as a face that leans forward or an arm that waves. */
        private static final double EYES = 0.45;
        private final ResourceLocation skin;

        private Renderer(EntityRendererProvider.Context context, Who who, Look look) {
            super(context, look.model.apply(context.bakeLayer(look.layer)), 0.45F);
            skin = texture(who.id());
            RenderType lit = RenderType.eyes(texture(who.id() + "_glow"));
            // What burns: a lantern, a hot iron, the tips of some hair.
            addLayer(new RenderLayer<>(this) {
                @Override
                public void render(PoseStack pose, MultiBufferSource buffers, int light, Neighbour entity, float limbSwing, float amount,
                        float partialTick, float age, float yaw, float pitch) {
                    if (!entity.isInvisible()) {
                        getParentModel().renderToBuffer(pose, buffers.getBuffer(lit), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
                    }
                }
            });
        }

        private static ResourceLocation texture(String name) {
            return ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "textures/entity/folk/" + name + ".png");
        }

        /** People are walked through: whoever does it would see nothing but the inside of a head. Where it is drawn, not where it is. */
        @Override
        public boolean shouldRender(Neighbour entity, Frustum camera, double x, double y, double z) {
            Vec3 behind = entity.getPosition(Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false)).subtract(entity.position());
            return !entity.getBoundingBox().move(behind).inflate(EYES).contains(x, y, z) && super.shouldRender(entity, camera, x, y, z);
        }

        @Override
        public ResourceLocation getTextureLocation(Neighbour entity) {
            return skin;
        }
    }
}
