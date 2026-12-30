package dev.doomforge.sorcery.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.doomforge.DoomForge;
import dev.doomforge.sorcery.SorceryParticles;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.DustParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

/**
 * Dust of the aegis' arc. It hangs one block in front of whoever holds it, so a dash goes through it. Up against the
 * eyes each speck would cover half the view: there it is not drawn, nor once they have left the place it was made for.
 */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
final class AegisMote extends DustParticle {
    /** Blocks from the camera. A little less than the arc's own distance from the eyes. */
    private static final double CLEAR_OF_EYES = 0.85;
    private static final double CLEAR_ON_THE_MOVE = 1.8;
    private static final double MOVED = 0.6;

    /** Where the eyes were when it was first seen. */
    private Vec3 seenFrom;

    private AegisMote(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
        super(level, x, y, z, 0, 0, 0, SorceryParticles.ARCANE_DUST_SMALL, sprites);
    }

    @SubscribeEvent
    public static void onRegisterParticles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(SorceryParticles.AEGIS_MOTE.get(), sprites ->
                (type, level, x, y, z, dx, dy, dz) -> new AegisMote(level, x, y, z, sprites));
        event.registerSpriteSet(SorceryParticles.AEGIS_GLYPH.get(), sprites ->
                (type, level, x, y, z, dx, dy, dz) -> new AegisGlyph(level, x, y, z, dx, dy, dz, sprites));
        event.registerSpriteSet(SorceryParticles.AEGIS_SPARK.get(), sprites ->
                (type, level, x, y, z, dx, dy, dz) -> new AegisSpark(level, x, y, z, sprites));
        event.registerSpriteSet(SorceryParticles.BOLT_MOTE.get(), sprites ->
                (type, level, x, y, z, dx, dy, dz) -> new BoltMote(level, x, y, z, sprites));
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTicks) {
        Vec3 eyes = camera.getPosition();
        if (seenFrom == null) {
            seenFrom = eyes;
        }
        double clear = eyes.distanceToSqr(seenFrom) > MOVED * MOVED ? CLEAR_ON_THE_MOVE : CLEAR_OF_EYES;
        if (eyes.distanceToSqr(x, y, z) > clear * clear) {
            super.render(buffer, camera, partialTicks);
        }
    }
}
