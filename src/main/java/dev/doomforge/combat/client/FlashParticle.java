package dev.doomforge.combat.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.doomforge.combat.SteelOption;
import javax.annotation.Nullable;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** A burst that shines by itself: it opens at once and shrinks away. */
public final class FlashParticle extends TextureSheetParticle {
    private final float size;
    private float near = 1.0F;
    /** Whoever held the steel that it came from, or null if it stays where it is. */
    @Nullable
    private Entity holder;
    private SteelOption steel;

    private FlashParticle(ClientLevel level, double x, double y, double z, float size, int lifetime) {
        super(level, x, y, z);
        this.size = size;
        this.lifetime = lifetime;
        this.roll = random.nextFloat() * Mth.HALF_PI;
        this.oRoll = roll;
        this.hasPhysics = false;
    }

    void follow(Entity holder, SteelOption steel) {
        this.holder = holder;
        this.steel = steel;
    }

    private void goAlong(float partialTick) {
        if (holder != null && !holder.isRemoved()) {
            Vec3 at = SteelLight.on(holder, steel, partialTick);
            setPos(at.x, at.y, at.z);
            xo = x;
            yo = y;
            zo = z;
        }
    }

    @Override
    public void tick() {
        if (age++ >= lifetime) {
            remove();
        }
        goAlong(1.0F);
    }

    @Override
    public float getQuadSize(float partialTick) {
        float life = Mth.clamp((age + partialTick) / lifetime, 0.0F, 1.0F);
        return size * near * (life < 0.25F ? 0.6F + 1.6F * life : 1.0F - 0.9F * (life - 0.25F) / 0.75F);
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTick) {
        goAlong(partialTick);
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
