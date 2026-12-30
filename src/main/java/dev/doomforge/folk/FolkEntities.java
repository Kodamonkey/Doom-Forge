package dev.doomforge.folk;

import dev.doomforge.DoomForge;
import dev.doomforge.folk.core.Who;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The body of each neighbour. No egg nor {@code /summon} makes one, and none is saved: there is one of each, and {@link Folk} has it. */
public final class FolkEntities {
    static final DeferredRegister<EntityType<?>> REGISTRY = DeferredRegister.create(Registries.ENTITY_TYPE, DoomForge.MOD_ID);
    public static final Map<Who, DeferredHolder<EntityType<?>, EntityType<Neighbour>>> TYPES;

    static {
        Map<Who, DeferredHolder<EntityType<?>, EntityType<Neighbour>>> types = new EnumMap<>(Who.class);
        for (Who who : Who.values()) {
            types.put(who, REGISTRY.register(who.id(), () -> EntityType.Builder
                    .<Neighbour>of((type, level) -> new Neighbour(type, level, who), MobCategory.MISC)
                    .sized(0.6F, 1.8F).eyeHeight(1.62F).clientTrackingRange(5).noSave().noSummon().build(who.id())));
        }
        TYPES = Collections.unmodifiableMap(types);
    }

    private FolkEntities() {
    }

    static void onAttributes(EntityAttributeCreationEvent event) {
        TYPES.values().forEach(type -> event.put(type.get(), Mob.createMobAttributes().build()));
    }
}
