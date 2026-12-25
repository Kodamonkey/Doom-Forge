package dev.doomforge.bestiary;

import dev.doomforge.DoomForge;
import dev.doomforge.bestiary.core.Creature;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Entity types of this part. */
public final class BestiaryEntities {
    static final DeferredRegister<EntityType<?>> REGISTRY = DeferredRegister.create(Registries.ENTITY_TYPE, DoomForge.MOD_ID);

    public static final Supplier<EntityType<Cinderling>> CINDERLING = creature(Creature.CINDERLING,
            EntityType.Builder.of(Cinderling::new, MobCategory.MONSTER).sized(0.8F, 0.95F).eyeHeight(0.7F).fireImmune());
    public static final Supplier<EntityType<Stalker>> STALKER = creature(Creature.STALKER,
            EntityType.Builder.of(Stalker::new, MobCategory.MONSTER).sized(0.7F, 1.95F).eyeHeight(1.7F));
    public static final Supplier<EntityType<SlagSentinel>> SLAG_SENTINEL = creature(Creature.SLAG_SENTINEL,
            EntityType.Builder.of(SlagSentinel::new, MobCategory.MONSTER).sized(1.4F, 2.4F).eyeHeight(2F).fireImmune());
    public static final Supplier<EntityType<LanternWraith>> LANTERN_WRAITH = creature(Creature.LANTERN_WRAITH,
            EntityType.Builder.of(LanternWraith::new, MobCategory.MONSTER).sized(0.8F, 1.95F).eyeHeight(1.6F));
    public static final Supplier<EntityType<LanternOrb>> LANTERN_ORB = REGISTRY.register("lantern_orb",
            () -> EntityType.Builder.<LanternOrb>of(LanternOrb::new, MobCategory.MISC).sized(0.45F, 0.45F)
                    .clientTrackingRange(4).updateInterval(2).build("lantern_orb"));

    private BestiaryEntities() {
    }

    private static <T extends MurkCreature> Supplier<EntityType<T>> creature(Creature creature, EntityType.Builder<T> builder) {
        return REGISTRY.register(creature.id(), () -> builder.clientTrackingRange(8).build(creature.id()));
    }

    static void attributes(EntityAttributeCreationEvent event) {
        event.put(CINDERLING.get(), MurkCreature.attributes(Creature.CINDERLING).build());
        event.put(STALKER.get(), Stalker.attributes().build());
        event.put(SLAG_SENTINEL.get(), SlagSentinel.attributes().build());
        event.put(LANTERN_WRAITH.get(), LanternWraith.attributes().build());
    }

    /** For spawners and for whoever adds them to a biome. The fog looks for a place by itself. */
    static void placements(RegisterSpawnPlacementsEvent event) {
        place(event, CINDERLING.get());
        place(event, STALKER.get());
        place(event, SLAG_SENTINEL.get());
        place(event, LANTERN_WRAITH.get());
    }

    private static <T extends Monster> void place(RegisterSpawnPlacementsEvent event, EntityType<T> type) {
        event.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Monster::checkAnyLightMonsterSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }
}
