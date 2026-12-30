package dev.doomforge.sorcery.client;

import dev.doomforge.sorcery.SorceryParticles;
import dev.doomforge.sorcery.core.SpeckSize;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.DustParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.util.Mth;

/** Dust of the trail of somebody else's bolt, which goes on up to the eyes of whoever it strikes and through them. */
final class BoltMote extends DustParticle {
    BoltMote(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
        super(level, x, y, z, 0, 0, 0, SorceryParticles.ARCANE_DUST_SMALL, sprites);
    }

    @Override
    public float getQuadSize(float partialTicks) {
        return NearEyes.cap(super.getQuadSize(partialTicks), Mth.lerp(partialTicks, xo, x), Mth.lerp(partialTicks, yo, y),
                Mth.lerp(partialTicks, zo, z), SpeckSize.WIDEST);
    }
}
