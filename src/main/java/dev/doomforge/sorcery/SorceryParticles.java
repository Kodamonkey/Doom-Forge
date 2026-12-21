package dev.doomforge.sorcery;

import net.minecraft.core.particles.DustParticleOptions;
import org.joml.Vector3f;

/** Arcane green dust, the essence bar colour 0x3DDC84, shared by both sides. */
public final class SorceryParticles {
    private static final Vector3f ARCANE_GREEN = new Vector3f(0x3D / 255F, 0xDC / 255F, 0x84 / 255F);

    /** Rings and impact bursts. */
    public static final DustParticleOptions ARCANE_DUST = new DustParticleOptions(ARCANE_GREEN, 1.5F);
    /** The bolt's trail and the charge circle in the hand. */
    public static final DustParticleOptions ARCANE_DUST_SMALL = new DustParticleOptions(ARCANE_GREEN, 0.6F);

    private SorceryParticles() {
    }
}
