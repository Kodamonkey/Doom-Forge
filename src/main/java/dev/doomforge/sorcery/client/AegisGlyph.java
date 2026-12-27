package dev.doomforge.sorcery.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.FlyTowardsPositionParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.util.Mth;

/** The glyph of an enchanting table for the aegis: up against the eyes it does not grow. */
final class AegisGlyph extends FlyTowardsPositionParticle {
    private static final float WIDEST = 0.05F;

    AegisGlyph(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, SpriteSet sprites) {
        super(level, x, y, z, dx, dy, dz);
        pickSprite(sprites);
    }

    @Override
    public float getQuadSize(float partialTicks) {
        return NearEyes.cap(super.getQuadSize(partialTicks), Mth.lerp(partialTicks, xo, x), Mth.lerp(partialTicks, yo, y),
                Mth.lerp(partialTicks, zo, z), WIDEST);
    }
}
