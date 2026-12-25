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

/** A burst that shines by itself: it opens at once and shrinks away. */
public final class FlashParticle extends TextureSheetParticle {
    private final float size;
    private float near = 1.0F;

    private FlashParticle(ClientLevel level, double x, double y, double z, float size, int lifetime) {
        super(level, x, y, z);
        this.size = size;
        this.lifetime = lifetime;
        this.roll = random.nextFloat() * Mth.HALF_PI;
        this.oRoll = roll;
        this.hasPhysics = false;
    }

    @Override
    public void tick() {
        if (age++ >= lifetime) {
            remove();
        }
    }

    @Override
    public float getQuadSize(float partialTick) {
        float life = Mth.clamp((age + partialTick) / lifetime, 0.0F, 1.0F);
        return size * near * (life < 0.25F ? 0.6F + 1.6F * life : 1.0F - 0.9F * (life - 0.25F) / 0.75F);
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTick) {
        setAlpha(Mth.clamp(1.4F * (1.0F - (age + partialTick) / lifetime), 0.0F, 1.0F));
        // Close to the eyes, as one's own parry is, it is smaller: the next blow has to be seen coming.
        near = Mth.clamp((float) camera.getPosition().distanceTo(getPos()) / 2.5F, 0.5F, 1.0F);
        super.render(buffer, camera, partialTick);
    }

    @Override
    protected int getLightColor(float partialTick) {
        return 0xF000F0;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    /** Makes flashes of one size, in blocks from the centre to the edge. */
    public record Provider(SpriteSet sprites, float size, int lifetime) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                double xSpeed, double ySpeed, double zSpeed) {
            FlashParticle flash = new FlashParticle(level, x, y, z, size, lifetime);
            flash.pickSprite(sprites);
            return flash;
        }
    }
}
