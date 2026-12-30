package dev.doomforge.candle;

import dev.doomforge.config.CandleConfig;
import dev.doomforge.candle.core.Soldier;
import dev.doomforge.foe.Alertness;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.Vec3;

/** Who comes when a sergeant rings. */
@FunctionalInterface
public interface BellAnswer {
    /** @param many how many it asks for */
    void rung(CandleSergeant by, ServerPlayer against, int many);

    /**
     * Until there is a camp to send them, they come out of the dark: as many common ones, on the ground around the sergeant and,
     * if there is such a place, where the player is not looking.
     */
    BellAnswer OUT_OF_THE_DARK = (by, against, many) -> {
        if (!CandleConfig.enabled(Soldier.CANDLE) || !(by.level() instanceof ServerLevel level)) {
            return;
        }
        for (int i = 0; i < many; i++) {
            BlockPos at = Places.near(by, against);
            Mob one = CandleEntities.CANDLE.get().create(level);
            if (one == null) {
                return;
            }
            one.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, by.getRandom().nextFloat() * 360, 0);
            one.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.REINFORCEMENT, null);
            level.addFreshEntity(one);
            one.setTarget(against);
            Alertness.reveal(one, against);
            level.sendParticles(ParticleTypes.SMALL_FLAME, one.getX(), one.getY(1.1), one.getZ(), 12, 0.2, 0.3, 0.2, 0.02);
            level.playSound(null, one, SoundEvents.FLINTANDSTEEL_USE, one.getSoundSource(), 1, 0.8f);
        }
    };

    /** Where one of them may stand. */
    final class Places {
        private static final int TRIES = 40;
        private static final double NEAREST = 6;
        private static final double FARTHEST = 13;
        private static final int UP_OR_DOWN = 3;

        private Places() {
        }

        private static BlockPos near(CandleSergeant by, ServerPlayer against) {
            BlockPos seen = null;
            for (int i = 0; i < TRIES; i++) {
                double angle = by.getRandom().nextDouble() * Math.PI * 2;
                double far = NEAREST + by.getRandom().nextDouble() * (FARTHEST - NEAREST);
                BlockPos at = floor(by, BlockPos.containing(by.getX() + Math.cos(angle) * far, by.getY(), by.getZ() + Math.sin(angle) * far));
                if (at == null || at.distSqr(against.blockPosition()) < NEAREST * NEAREST) {
                    continue;
                }
                Vec3 way = Vec3.atBottomCenterOf(at).subtract(against.position());
                if (against.getViewVector(1).dot(way.normalize()) < 0.3) {
                    return at;
                }
                seen = seen == null ? at : seen;
            }
            return seen == null ? by.blockPosition() : seen;
        }

        private static BlockPos floor(CandleSergeant by, BlockPos from) {
            EntityType<?> who = CandleEntities.CANDLE.get();
            for (int dy = UP_OR_DOWN; dy >= -UP_OR_DOWN; dy--) {
                BlockPos at = from.above(dy);
                if (WalkNodeEvaluator.getPathTypeStatic(by, at) == PathType.WALKABLE
                        && by.level().noCollision(who.getSpawnAABB(at.getX() + 0.5, at.getY(), at.getZ() + 0.5))) {
                    return at;
                }
            }
            return null;
        }
    }
}
