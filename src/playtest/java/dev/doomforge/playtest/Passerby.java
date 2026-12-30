package dev.doomforge.playtest;

import dev.doomforge.folk.FolkBody;
import java.util.function.Supplier;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/** A neighbour who is nobody: only the body that all of them share. */
final class Passerby extends FolkBody {
    private static final DeferredRegister<EntityType<?>> TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, "doomforge_playtest");
    static final Supplier<EntityType<Passerby>> TYPE = TYPES.register("passerby",
            () -> EntityType.Builder.<Passerby>of(Passerby::new, MobCategory.MISC).sized(0.6F, 1.8F).noSave().build("passerby"));
    private static final ResourceLocation SKIN = ResourceLocation.withDefaultNamespace("textures/entity/player/wide/sunny.png");

    private Passerby(EntityType<? extends FolkBody> type, Level level) {
        super(type, level);
    }

    static void register(IEventBus modBus) {
        TYPES.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent e) -> e.put(TYPE.get(), Mob.createMobAttributes().build()));
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerEntityRenderer(TYPE.get(), context ->
                new HumanoidMobRenderer<Passerby, HumanoidModel<Passerby>>(context,
                        new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), 0.5F) {
                    @Override
                    public ResourceLocation getTextureLocation(Passerby who) {
                        return SKIN;
                    }
                }));
    }
}
