package dev.doomforge.foe.client;

import dev.doomforge.DoomForge;
import dev.doomforge.foe.FoeParticles;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

/** A splinter of the ground that a wave lifts as it goes by. */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
final class CrestParticle extends TextureSheetParticle {
    private static final int TICKS = 3;
    private static final float SIZE = 0.42F;
    private final SpriteSet sprites;

    private CrestParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
        super(level, x, y + SIZE * 0.9, z);
        this.sprites = sprites;
        lifetime = TICKS;
        hasPhysics = false;
        quadSize = SIZE * (0.8F + random.nextFloat() * 0.4F);
        setSpriteFromAge(sprites);
    }

    @Override
    public void tick() {
        xo = x;
        yo = y;
        zo = z;
        if (++age >= lifetime) {
            remove();
        } else {
            setSpriteFromAge(sprites);
        }
    }

    @Override
    public int getLightColor(float partialTick) {
        return LightTexture.FULL_BRIGHT;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
    }

    @SubscribeEvent
    public static void onRegisterParticles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(FoeParticles.WAVE_CREST.get(), sprites ->
                (options, level, x, y, z, dx, dy, dz) -> new CrestParticle(level, x, y, z, sprites));
    }
}
