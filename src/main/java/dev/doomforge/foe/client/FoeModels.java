package dev.doomforge.foe.client;

import dev.doomforge.DoomForge;
import java.util.function.Function;
import net.minecraft.client.model.BoggedModel;
import net.minecraft.client.model.DrownedModel;
import net.minecraft.client.model.EndermanModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HoglinModel;
import net.minecraft.client.model.IllagerModel;
import net.minecraft.client.model.PiglinModel;
import net.minecraft.client.model.RavagerModel;
import net.minecraft.client.model.SkeletonModel;
import net.minecraft.client.model.SpiderModel;
import net.minecraft.client.model.ZombieModel;
import net.minecraft.client.model.ZombieVillagerModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.DrownedOuterLayer;
import net.minecraft.client.renderer.entity.layers.SkeletonClothingLayer;
import net.minecraft.world.entity.EntityType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * Gives the monsters of Minecraft models that show their blows. Only where the model is exactly Minecraft's: one from
 * another mod is left alone, and its mob warns by leaning ({@link BodyLean}). Runs on every resource reload, which
 * rebuilds the renderers.
 */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class FoeModels {
    private FoeModels() {
    }

    @SubscribeEvent
    public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        swap(event, EntityType.ZOMBIE, ZombieModel.class, ModelLayers.ZOMBIE, BipedModels.OfZombie::new);
        swap(event, EntityType.HUSK, ZombieModel.class, ModelLayers.HUSK, BipedModels.OfZombie::new);
        swap(event, EntityType.ZOMBIE_VILLAGER, ZombieVillagerModel.class, ModelLayers.ZOMBIE_VILLAGER,
                BipedModels.OfZombieVillager::new);
        swap(event, EntityType.DROWNED, DrownedModel.class, ModelLayers.DROWNED, BipedModels.OfDrowned::new);
        swap(event, EntityType.SKELETON, SkeletonModel.class, ModelLayers.SKELETON, BipedModels.OfSkeleton::new);
        swap(event, EntityType.STRAY, SkeletonModel.class, ModelLayers.STRAY, BipedModels.OfSkeleton::new);
        swap(event, EntityType.WITHER_SKELETON, SkeletonModel.class, ModelLayers.WITHER_SKELETON,
                BipedModels.OfSkeleton::new);
        swap(event, EntityType.BOGGED, BoggedModel.class, ModelLayers.BOGGED, BipedModels.OfBogged::new);
        swap(event, EntityType.PIGLIN, PiglinModel.class, ModelLayers.PIGLIN, BipedModels.OfPiglin::new);
        swap(event, EntityType.PIGLIN_BRUTE, PiglinModel.class, ModelLayers.PIGLIN_BRUTE, BipedModels.OfPiglin::new);
        swap(event, EntityType.ZOMBIFIED_PIGLIN, PiglinModel.class, ModelLayers.ZOMBIFIED_PIGLIN,
                BipedModels.OfPiglin::new);
        swap(event, EntityType.ENDERMAN, EndermanModel.class, ModelLayers.ENDERMAN, BipedModels.OfEnderman::new);
        swap(event, EntityType.VINDICATOR, IllagerModel.class, ModelLayers.VINDICATOR, BipedModels.OfIllager::new);
        swap(event, EntityType.SPIDER, SpiderModel.class, ModelLayers.SPIDER, BeastModels.OfSpider::new);
        swap(event, EntityType.CAVE_SPIDER, SpiderModel.class, ModelLayers.CAVE_SPIDER, BeastModels.OfSpider::new);
        swap(event, EntityType.HOGLIN, HoglinModel.class, ModelLayers.HOGLIN, BeastModels.OfHoglin::new);
        swap(event, EntityType.ZOGLIN, HoglinModel.class, ModelLayers.ZOGLIN, BeastModels.OfHoglin::new);
        swap(event, EntityType.RAVAGER, RavagerModel.class, ModelLayers.RAVAGER, BeastModels.OfRavager::new);
    }

    /** The renderers of so many kinds of monster have no common type: the class of the model is what is checked. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void swap(EntityRenderersEvent.AddLayers event, EntityType<?> type, Class<?> plain,
            ModelLayerLocation layer, Function<ModelPart, EntityModel<?>> posed) {
        EntityRenderer<?> found = event.getRenderer((EntityType) type);
        if (!(found instanceof LivingEntityRenderer renderer) || renderer.model.getClass() != plain) {
            return;
        }
        EntityModel<?> model = posed.apply(event.getContext().bakeLayer(layer));
        if (model instanceof PiglinModel<?> piglin && renderer.model instanceof PiglinModel<?> before) {
            piglin.rightEar.visible = before.rightEar.visible; // The zombified one has lost it.
        }
        renderer.model = model;
        for (Object over : renderer.layers) {
            if (over instanceof DrownedOuterLayer outer && outer.model.getClass() == DrownedModel.class) {
                outer.model = new BipedModels.OfDrowned<>(event.getContext().bakeLayer(ModelLayers.DROWNED_OUTER_LAYER));
            } else if (over instanceof SkeletonClothingLayer clothes
                    && clothes.layerModel.getClass() == SkeletonModel.class) {
                clothes.layerModel = new BipedModels.OfSkeleton<>(event.getContext().bakeLayer(
                        type == EntityType.STRAY ? ModelLayers.STRAY_OUTER_LAYER : ModelLayers.BOGGED_OUTER_LAYER));
            }
        }
    }
}
