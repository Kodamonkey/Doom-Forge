package dev.doomforge.progress.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

/** A spark: thrown, slowed by the air and then lifted by its own heat until it goes out. */
final class EmberParticle extends TextureSheetParticle {
    private static final int FULL_LIGHT = 0xF000F0;
    private final SpriteSet sprites;

    private EmberParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites) {
        super(level, x, y, z);
        this.sprites = sprites;
        xd = vx;
        yd = vy;
        zd = vz;
        friction = 0.93F;
        gravity = -0.03F;
        hasPhysics = false;
        lifetime = 18 + random.nextInt(22);
        quadSize = 0.045F + random.nextFloat() * 0.05F;
        setSpriteFromAge(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        xd += (random.nextFloat() - 0.5F) * 0.008F;
        zd += (random.nextFloat() - 0.5F) * 0.008F;
        setSpriteFromAge(sprites);
    }

    @Override
    protected int getLightColor(float partialTick) {
        return FULL_LIGHT;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
    }

    record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                double vx, double vy, double vz) {
            return new EmberParticle(level, x, y, z, vx, vy, vz, sprites);
        }
    }
}
