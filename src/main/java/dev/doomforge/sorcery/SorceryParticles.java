package dev.doomforge.sorcery;

import dev.doomforge.DoomForge;
import java.util.function.Supplier;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.joml.Vector3f;

/** Dust of the spells, shared by both sides: arcane green, the essence bar colour 0x3DDC84, and violet. */
public final class SorceryParticles {
    public static final DeferredRegister<ParticleType<?>> REGISTRY =
            DeferredRegister.create(Registries.PARTICLE_TYPE, DoomForge.MOD_ID);

    /** {@link #ARCANE_DUST_SMALL} for the arc of the aegis: it is not seen from too near. */
    public static final Supplier<SimpleParticleType> AEGIS_MOTE =
            REGISTRY.register("aegis_mote", () -> new SimpleParticleType(false));
    /**
     * The glyphs and the sparks of the aegis: they never look wide, however near the eyes of anyone they appear. The
     * sparks are also what somebody sees of a bolt that strikes them in the face.
     */
    public static final Supplier<SimpleParticleType> AEGIS_GLYPH =
            REGISTRY.register("aegis_glyph", () -> new SimpleParticleType(false));
    public static final Supplier<SimpleParticleType> AEGIS_SPARK =
            REGISTRY.register("aegis_spark", () -> new SimpleParticleType(false));
    /** {@link #ARCANE_DUST_SMALL} for the trail of a bolt that may end in one's own face: up against the eyes it does not grow. */
    public static final Supplier<SimpleParticleType> BOLT_MOTE =
            REGISTRY.register("bolt_mote", () -> new SimpleParticleType(false));

    private static final Vector3f ARCANE_GREEN = new Vector3f(0x3D / 255F, 0xDC / 255F, 0x84 / 255F);

    /** Rings and impact bursts. */
    public static final DustParticleOptions ARCANE_DUST = new DustParticleOptions(ARCANE_GREEN, 1.5F);
    /** The bolt's trail and the charge circle in the hand. */
    public static final DustParticleOptions ARCANE_DUST_SMALL = new DustParticleOptions(ARCANE_GREEN, 0.6F);

    /** Torn off by Convergence. */
    public static final DustParticleOptions VIOLET_DUST =
            new DustParticleOptions(new Vector3f(0xA0 / 255F, 0x45 / 255F, 0xFF / 255F), 0.5F);

    private SorceryParticles() {
    }
}
