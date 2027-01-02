package dev.doomforge.combat;

import dev.doomforge.DoomForge;
import java.util.function.Supplier;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredRegister;

/** What flies off when steel meets steel. Drawn by {@code tools/art/guard.py}. */
public final class CombatParticles {
    public static final DeferredRegister<ParticleType<?>> REGISTRY =
            DeferredRegister.create(Registries.PARTICLE_TYPE, DoomForge.MOD_ID);

    /** The white star of a parry. Nothing else is white but the sparks of a perfect one. */
    public static final Supplier<SimpleParticleType> PARRY_FLASH = flash("parry_flash");
    /** The guard gives way. */
    public static final Supplier<SimpleParticleType> BREAK_FLASH = flash("break_flash");
    /** Off a guard that holds. */
    public static final Supplier<SimpleParticleType> SPARK = flash("spark");
    /** Off a perfect parry, instead of the others. */
    public static final Supplier<SimpleParticleType> WHITE_SPARK = flash("white_spark");
    /** Along a blade whose streak is full. */
    public static final Supplier<SimpleParticleType> GLIMMER = flash("glimmer");
    /** Those of steel on steel, with the new core. It has no picture: whoever gets it makes the others. */
    public static final Supplier<ParticleType<SteelOption>> STEEL = REGISTRY.register("steel", SteelOption.Type::new);

    private CombatParticles() {
    }

    private static Supplier<SimpleParticleType> flash(String name) {
        // Shown at a distance and with few particles too: they say what has just happened.
        return REGISTRY.register(name, () -> new SimpleParticleType(true));
    }
}
