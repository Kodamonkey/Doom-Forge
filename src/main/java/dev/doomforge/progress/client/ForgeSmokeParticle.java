package dev.doomforge.progress.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;

/** One puff of the column over a cold forge: it climbs some fifty blocks, widening, and is lost in the sky. */
final class ForgeSmokeParticle extends TextureSheetParticle {
    private static final int FADE_TICKS = 90;
    private static final float ALPHA = 0.9F;
    /** Seen at night too. */
    private static final int LEAST_LIGHT = 6;
    private final double windX;
    private final double windZ;

    private ForgeSmokeParticle(ClientLevel level, double x, double y, double z, double rise) {
        super(level, x, y, z);
        xd = 0;
        yd = rise * (0.94 + random.nextDouble() * 0.12);
        zd = 0;
        // The same wind for every forge, so that the column leans as one.
        windX = 0.00016;
        windZ = 0.00009;
        hasPhysics = false;
        lifetime = 270 + random.nextInt(50);
        roll = random.nextInt(4) * Mth.HALF_PI;
        oRoll = roll;
        alpha = 0;
        shade();
    }

    @Override
    public void tick() {
        xo = x;
        yo = y;
        zo = z;
        if (age++ >= lifetime) {
            remove();
            return;
        }
        xd += windX + (random.nextFloat() - 0.5F) * 0.0012F;
        zd += windZ + (random.nextFloat() - 0.5F) * 0.0012F;
        setPos(x + xd, y + yd, z + zd);
        shade();
    }

    /** Warm where it leaves the coals and ashen further up. */
    private void shade() {
        float cooled = Math.min(1, age / 30F);
        setColor(Mth.lerp(cooled, 0.62F, 0.30F), Mth.lerp(cooled, 0.34F, 0.28F), Mth.lerp(cooled, 0.24F, 0.33F));
        alpha = ALPHA * Math.min(1, age / 5F) * Math.min(1, (lifetime - age) / (float) FADE_TICKS);
    }

    @Override
    public float getQuadSize(float partialTick) {
        float t = (age + partialTick) / lifetime;
        return 0.35F + 2.1F * (float) Math.sqrt(t);
    }

    @Override
    protected int getLightColor(float partialTick) {
        int light = super.getLightColor(partialTick);
        return LightTexture.pack(Math.max(LEAST_LIGHT, LightTexture.block(light)), LightTexture.sky(light));
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                double vx, double vy, double vz) {
            ForgeSmokeParticle puff = new ForgeSmokeParticle(level, x, y, z, vy);
            puff.pickSprite(sprites);
            return puff;
        }
    }
}
