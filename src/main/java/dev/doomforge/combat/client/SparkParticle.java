package dev.doomforge.combat.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;

/** A bit of hot metal: thrown out, it falls and goes out. */
public final class SparkParticle extends TextureSheetParticle {
    private final SpriteSet sprites;
    private float near = 1.0F;

    private SparkParticle(ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed,
            SpriteSet sprites) {
        super(level, x, y, z);
        this.sprites = sprites;
        xd = xSpeed;
        yd = ySpeed + 0.05;
        zd = zSpeed;
        lifetime = 6 + random.nextInt(6);
        gravity = 0.9F;
        friction = 0.9F;
        quadSize = 0.05F + random.nextFloat() * 0.04F;
        setSpriteFromAge(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        setSpriteFromAge(sprites);
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTick) {
        // One that flies past the eyes would cover the fight.
        near = Mth.clamp((float) camera.getPosition().distanceTo(getPos()) / 2.0F, 0.0F, 1.0F);
        super.render(buffer, camera, partialTick);
    }

    @Override
    public float getQuadSize(float partialTick) {
        return super.getQuadSize(partialTick) * near;
    }

    @Override
    protected int getLightColor(float partialTick) {
        return 0xF000F0;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
    }

    /** Makes sparks that fly at the speed they are given. */
    public record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                double xSpeed, double ySpeed, double zSpeed) {
            return new SparkParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, sprites);
        }
    }
}
