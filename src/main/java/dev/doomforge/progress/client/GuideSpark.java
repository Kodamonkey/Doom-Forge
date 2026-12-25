package dev.doomforge.progress.client;

import dev.doomforge.progress.ProgressRegistry;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/** The spark of the guide ember, flying from the hand towards the next goal. Only its owner sees it. */
final class GuideSpark {
    private static final int LIFE_TICKS = 64;
    private static final double SPEED = 0.7;
    private static final double RISE = 0.11;
    /** Ticks it is still up against the eyes, where its embers would be big white squares and its flames would cover the message. */
    private static final int IN_HAND = 4;
    private static final List<GuideSpark> FLYING = new ArrayList<>();

    private final Vec3 target;
    private Vec3 at;
    private int age;

    private GuideSpark(Vec3 at, Vec3 target) {
        this.at = at;
        this.target = target;
    }

    static void launch(LocalPlayer player, BlockPos target) {
        Vec3 hand = player.getEyePosition().add(player.getLookAngle().scale(0.7)).add(0, -0.25, 0);
        FLYING.add(new GuideSpark(hand, Vec3.atCenterOf(target)));
    }

    static void clear() {
        FLYING.clear();
    }

    static void tick(ClientLevel level) {
        FLYING.removeIf(spark -> !spark.fly(level));
    }

    /** False once it is over. */
    private boolean fly(ClientLevel level) {
        Vec3 way = new Vec3(target.x - at.x, 0, target.z - at.z);
        double left = way.length();
        if (++age > LIFE_TICKS || left < 1) {
            for (int i = 0; i < 24; i++) {
                spit(level, at, 0.16);
            }
            level.playLocalSound(at.x, at.y, at.z, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.6F, 1.8F, false);
            return false;
        }
        // Slow to leave, so that the eye catches it.
        double speed = SPEED * Math.min(1, 0.25 + age / 16.0);
        Vec3 step = way.scale(Math.min(speed, left) / left).add(0, age < 34 ? RISE : 0, 0);
        for (int i = 0; i < 3; i++) {
            Vec3 between = at.add(step.scale(i / 3.0));
            if (age > IN_HAND) {
                spit(level, between, 0.02);
                level.addAlwaysVisibleParticle(ParticleTypes.FLAME, true, between.x, between.y, between.z, 0, 0, 0);
            }
        }
        at = at.add(step);
        if (age % 8 == 1) {
            level.playLocalSound(at.x, at.y, at.z, SoundEvents.FIRE_AMBIENT, SoundSource.PLAYERS, 0.7F, 1.7F, false);
        }
        return true;
    }

    private static void spit(ClientLevel level, Vec3 from, double force) {
        RandomSource random = level.random;
        level.addAlwaysVisibleParticle(ProgressRegistry.EMBER.get(), true, from.x, from.y, from.z,
                (random.nextDouble() - 0.5) * 2 * force, (random.nextDouble() - 0.4) * 2 * force,
                (random.nextDouble() - 0.5) * 2 * force);
    }
}
