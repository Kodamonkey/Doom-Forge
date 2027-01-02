package dev.doomforge.lesson;

import dev.doomforge.DoomForge;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** No egg nor {@code /summon} makes one, and none is saved: a lesson has it while it lasts. */
public final class LessonEntities {
    static final DeferredRegister<EntityType<?>> REGISTRY = DeferredRegister.create(Registries.ENTITY_TYPE, DoomForge.MOD_ID);
    public static final DeferredHolder<EntityType<?>, EntityType<Mould>> MOULD = REGISTRY.register("mould",
            () -> EntityType.Builder.<Mould>of(Mould::new, MobCategory.MISC).sized(0.6F, 1.9F).eyeHeight(1.65F)
                    .clientTrackingRange(4).noSave().noSummon().build("mould"));

    private LessonEntities() {
    }

    static void onAttributes(EntityAttributeCreationEvent event) {
        event.put(MOULD.get(), Mould.attributes().build());
    }
}
