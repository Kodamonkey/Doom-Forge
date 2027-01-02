package dev.doomforge.lesson.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.doomforge.DoomForge;
import dev.doomforge.lesson.LessonEntities;
import dev.doomforge.lesson.Mould;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** How the Mould looks. */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class LessonClient {
    /** From wall to wall of its room. */
    private static final double ROOM = 24;
    private static final ModelLayerLocation MOULD =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "mould"), "main");

    private LessonClient() {
    }

    @SubscribeEvent
    public static void onLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(MOULD, MouldShape::create);
    }

    @SubscribeEvent
    public static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(LessonEntities.MOULD.get(), Renderer::new);
    }

    static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "textures/entity/lesson/" + name + ".png");
    }

    /** The one that this player learns from. */
    static Optional<Mould> mould(LocalPlayer player) {
        List<Mould> all = player.level().getEntitiesOfClass(Mould.class, player.getBoundingBox().inflate(ROOM));
        return all.isEmpty() ? Optional.empty() : Optional.of(all.getFirst());
    }

    private static final class Renderer extends MobRenderer<Mould, MouldModel> {
        private static final ResourceLocation SKIN = texture("mould");
        private static final RenderType LIT = RenderType.eyes(texture("mould_glow"));

        private Renderer(EntityRendererProvider.Context context) {
            super(context, new MouldModel(context.bakeLayer(MOULD)), 0.45F);
            addLayer(new RenderLayer<>(this) {
                @Override
                public void render(PoseStack pose, MultiBufferSource buffers, int light, Mould entity, float limbSwing, float amount,
                        float partialTick, float age, float yaw, float pitch) {
                    if (!entity.isInvisible()) {
                        getParentModel().renderToBuffer(pose, buffers.getBuffer(LIT), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
                    }
                }
            });
        }

        @Override
        public ResourceLocation getTextureLocation(Mould entity) {
            return SKIN;
        }
    }
}
