package dev.doomforge.combat.client;

import dev.doomforge.combat.SteelOption;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Makes the flash and the sparks of steel on steel where whoever holds the blade is drawn, and the flash stays with them. */
final class SteelLight implements ParticleProvider<SteelOption> {
    /** On whoever held the steel, wherever they are and look by now. */
    static Vec3 on(Entity holder, SteelOption steel, float partialTick) {
        return holder.getPosition(partialTick).add(new Vec3(steel.at()).yRot(-holder.getViewYRot(partialTick) * Mth.DEG_TO_RAD));
    }

    @Override
    public Particle createParticle(SteelOption steel, ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed) {
        Entity holder = level.getEntity(steel.holder());
        Vec3 at = holder == null ? new Vec3(x, y, z) : on(holder, steel, 1);
        ParticleEngine particles = Minecraft.getInstance().particleEngine;
        SteelOption.Kind kind = steel.kind();
        RandomSource random = level.random;
        for (int i = 0; i < kind.count(); i++) {
            particles.createParticle(kind.sparks(), at.x + random.nextGaussian() * kind.spread(), at.y + random.nextGaussian() * kind.spread(),
                    at.z + random.nextGaussian() * kind.spread(), random.nextGaussian() * kind.speed(), random.nextGaussian() * kind.speed(),
                    random.nextGaussian() * kind.speed());
        }
        SimpleParticleType flash = kind.flash();
        if (flash != null && particles.createParticle(flash, at.x, at.y, at.z, 0, 0, 0) instanceof FlashParticle light && holder != null) {
            light.follow(holder, steel);
        }
        return null;
    }
}
