package dev.doomforge.sorcery.client;

import dev.doomforge.sorcery.SorceryParticles;
import dev.doomforge.sorcery.core.SpeckSize;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.DustParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.util.Mth;

/** Strong dust where the aegis stops something: up against the eyes it does not grow, and it is soon gone. */
final class AegisSpark extends DustParticle {
    private static final int SHORTEST = 10;
    private static final int LONGEST = 14;

    AegisSpark(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
        super(level, x, y, z, 0, 0, 0, SorceryParticles.ARCANE_DUST, sprites);
        setLifetime(Mth.nextInt(random, SHORTEST, LONGEST));
        setSpriteFromAge(sprites);
    }

    @Override
    public float getQuadSize(float partialTicks) {
        return NearEyes.cap(super.getQuadSize(partialTicks), Mth.lerp(partialTicks, xo, x), Mth.lerp(partialTicks, yo, y),
                Mth.lerp(partialTicks, zo, z), SpeckSize.WIDEST);
    }
}
