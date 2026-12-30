package dev.doomforge.candle;

import dev.doomforge.DoomForge;
import dev.doomforge.candle.core.Soldier;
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
public final class CandleEntities {
    static final DeferredRegister<EntityType<?>> REGISTRY = DeferredRegister.create(Registries.ENTITY_TYPE, DoomForge.MOD_ID);

    public static final Supplier<EntityType<Candle>> CANDLE = soldier(Soldier.CANDLE,
            EntityType.Builder.of(Candle::new, MobCategory.MONSTER).sized(0.6F, 1.9F).eyeHeight(1.62F));
    public static final Supplier<EntityType<CandleArcher>> ARCHER = soldier(Soldier.ARCHER,
            EntityType.Builder.of(CandleArcher::new, MobCategory.MONSTER).sized(0.6F, 2.05F).eyeHeight(1.8F));
    public static final Supplier<EntityType<CandleSergeant>> SERGEANT = soldier(Soldier.SERGEANT,
            EntityType.Builder.of(CandleSergeant::new, MobCategory.MONSTER).sized(0.75F, 2.1F).eyeHeight(1.8F));
    public static final Supplier<EntityType<CandleStub>> STUB = REGISTRY.register("candle_stub",
            () -> EntityType.Builder.<CandleStub>of(CandleStub::new, MobCategory.MISC).sized(0.25F, 0.25F)
                    .clientTrackingRange(4).updateInterval(10).build("candle_stub"));

    private CandleEntities() {
    }

    private static <T extends CandleSoldier> Supplier<EntityType<T>> soldier(Soldier who, EntityType.Builder<T> builder) {
        return REGISTRY.register(who.id(), () -> builder.clientTrackingRange(8).build(who.id()));
    }

    static void attributes(EntityAttributeCreationEvent event) {
        event.put(CANDLE.get(), CandleSoldier.attributes(Soldier.CANDLE).build());
        event.put(ARCHER.get(), CandleSoldier.attributes(Soldier.ARCHER).build());
        event.put(SERGEANT.get(), CandleSergeant.attributes().build());
    }

    /** For spawners: they walk by day and by night. */
    static void placements(RegisterSpawnPlacementsEvent event) {
        place(event, CANDLE.get());
        place(event, ARCHER.get());
        place(event, SERGEANT.get());
    }

    private static <T extends Monster> void place(RegisterSpawnPlacementsEvent event, EntityType<T> type) {
        event.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Monster::checkAnyLightMonsterSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }
}
