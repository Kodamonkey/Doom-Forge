package dev.doomforge.murk.client;

import dev.doomforge.DoomForge;
import dev.doomforge.murk.MurkBlocks;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

/** The specks of the fog. */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class MurkParticles {
    private MurkParticles() {
    }

    @SubscribeEvent
    public static void register(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(MurkBlocks.ASH.get(), sprites ->
                (type, level, x, y, z, dx, dy, dz) -> new Flake(level, x, y, z, dx, dy, dz, sprites, false));
        event.registerSpriteSet(MurkBlocks.GOLD.get(), sprites ->
                (type, level, x, y, z, dx, dy, dz) -> new Flake(level, x, y, z, dx, dy, dz, sprites, true));
        event.registerSpriteSet(MurkBlocks.WISP.get(), sprites ->
                (type, level, x, y, z, dx, dy, dz) -> new Wisp(level, x, y, z, dx, dy, dz, sprites));
    }

    /** Sways on its way: ash comes down, light goes up. */
    private static final class Flake extends TextureSheetParticle {
        private final boolean gold;
        private final float phase;
        private final float rise;

        Flake(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, SpriteSet sprites,
                boolean gold) {
            super(level, x, y, z);
            this.gold = gold;
            phase = random.nextFloat() * Mth.TWO_PI;
            rise = gold ? 0.008F + random.nextFloat() * 0.012F : -0.008F - random.nextFloat() * 0.018F;
            xd = dx;
            yd = dy;
            zd = dz;
            hasPhysics = false;
            lifetime = 70 + random.nextInt(70);
            quadSize = gold ? 0.03F + random.nextFloat() * 0.035F : 0.05F + random.nextFloat() * 0.06F;
            pickSprite(sprites);
            Vec3 tint = gold ? new Vec3(1, 0.85, 0.5) : ClientMurk.colourHere().scale(random.nextInt(3) == 0 ? 1.45 : 0.35 + random.nextFloat() * 0.35);
            setColor((float) Math.min(1, tint.x), (float) Math.min(1, tint.y), (float) Math.min(1, tint.z));
        }

        @Override
        public void tick() {
            super.tick();
            float t = age * 0.05F + phase;
            xd += (0.018 * Mth.sin(t) + 0.008 - xd) * 0.1;
            zd += (0.018 * Mth.cos(t * 0.8F) - zd) * 0.1;
            yd += (rise - yd) * 0.1;
        }

        /** It neither appears nor goes at once. A golden one glitters. */
        @Override
        public float getQuadSize(float partial) {
            float at = (age + partial) / lifetime;
            float whole = Mth.clamp(Math.min(at, 1 - at) * 6, 0, 1);
            return quadSize * whole * (gold ? 0.75F + 0.35F * Mth.sin((age + partial) * 0.35F + phase) : 1);
        }

        @Override
        protected int getLightColor(float partial) {
            return gold ? 0xF000F0 : super.getLightColor(partial);
        }

        @Override
        public ParticleRenderType getRenderType() {
            return gold ? ParticleRenderType.PARTICLE_SHEET_LIT : ParticleRenderType.PARTICLE_SHEET_OPAQUE;
        }
    }

    /** A puff of the fog itself: opens, thins out and is gone. */
    private static final class Wisp extends TextureSheetParticle {
        private final SpriteSet sprites;

        Wisp(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, SpriteSet sprites) {
            super(level, x, y, z);
            this.sprites = sprites;
            xd = dx;
            yd = dy;
            zd = dz;
            friction = 0.9F;
            gravity = -0.03F;
            hasPhysics = false;
            lifetime = 18 + random.nextInt(16);
            quadSize = 0.18F + random.nextFloat() * 0.16F;
            roll = oRoll = random.nextFloat() * Mth.TWO_PI;
            float shade = 0.75F + random.nextFloat() * 0.35F;
            setColor(0.48F * shade, 0.43F * shade, 0.55F * shade);
            setSpriteFromAge(sprites);
        }

        @Override
        public void tick() {
            super.tick();
            setSpriteFromAge(sprites);
            alpha = 0.85F * (1 - (float) age / lifetime);
        }

        @Override
        public float getQuadSize(float partial) {
            return quadSize * (0.6F + 1.1F * (age + partial) / lifetime);
        }

        @Override
        public ParticleRenderType getRenderType() {
            return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
        }
    }
}
