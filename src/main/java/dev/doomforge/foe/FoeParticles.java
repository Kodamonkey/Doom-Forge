package dev.doomforge.foe;

import dev.doomforge.DoomForge;
import java.util.function.Supplier;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Drawn by {@code tools/art/foe.py}. */
public final class FoeParticles {
    static final DeferredRegister<ParticleType<?>> REGISTRY =
            DeferredRegister.create(Registries.PARTICLE_TYPE, DoomForge.MOD_ID);

    /** The front of a {@link GroundWave}: gone in a moment, so that the ring is where it is seen. */
    public static final Supplier<SimpleParticleType> WAVE_CREST = REGISTRY.register("wave_crest", () -> new SimpleParticleType(true));

    private FoeParticles() {
    }
}
