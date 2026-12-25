package dev.doomforge.sorcery;

import dev.doomforge.DoomForge;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Entity types of the sorcery module. */
public final class SorceryEntities {
    public static final DeferredRegister<EntityType<?>> REGISTRY =
            DeferredRegister.create(Registries.ENTITY_TYPE, DoomForge.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<ArcaneBolt>> ARCANE_BOLT = REGISTRY.register(
            "arcane_bolt",
            () -> EntityType.Builder.<ArcaneBolt>of(ArcaneBolt::new, MobCategory.MISC)
                    .sized(0.3F, 0.3F)
                    .clientTrackingRange(4)
                    .updateInterval(10)
                    .build("arcane_bolt"));

    public static final DeferredHolder<EntityType<?>, EntityType<ConvergenceSphere>> CONVERGENCE_SPHERE =
            REGISTRY.register("convergence_sphere",
                    () -> EntityType.Builder.<ConvergenceSphere>of(ConvergenceSphere::new, MobCategory.MISC)
                            .sized(0.8F, 0.8F)
                            .noSave()
                            .noSummon()
                            .fireImmune()
                            .clientTrackingRange(8)
                            .updateInterval(10)
                            .build("convergence_sphere"));

    public static final DeferredHolder<EntityType<?>, EntityType<ArcaneCut>> ARCANE_CUT = REGISTRY.register(
            "arcane_cut",
            () -> EntityType.Builder.<ArcaneCut>of(ArcaneCut::new, MobCategory.MISC)
                    .sized(0.5F, 0.3F)
                    .noSave()
                    .noSummon()
                    .fireImmune()
                    .clientTrackingRange(8)
                    .updateInterval(10)
                    .build("arcane_cut"));

    private SorceryEntities() {
    }
}
