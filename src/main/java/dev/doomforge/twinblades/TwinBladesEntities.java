package dev.doomforge.twinblades;

import dev.doomforge.DoomForge;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Entity types of the twin blades branch. */
public final class TwinBladesEntities {
    public static final DeferredRegister<EntityType<?>> REGISTRY = DeferredRegister.create(Registries.ENTITY_TYPE, DoomForge.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<WindCut>> WIND_CUT = REGISTRY.register("wind_cut",
            () -> EntityType.Builder.<WindCut>of(WindCut::new, MobCategory.MISC)
                    .sized(0.5F, 0.3F)
                    .noSave()
                    .noSummon()
                    .fireImmune()
                    .clientTrackingRange(8)
                    .updateInterval(10)
                    .build("wind_cut"));

    private TwinBladesEntities() {
    }
}
