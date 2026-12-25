package dev.doomforge.rival;

import dev.doomforge.rival.core.GormGround;
import dev.doomforge.ruin.foundry.Pillar;
import java.util.Arrays;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The pillars of his hall. He brings them down for good, and the hall puts them back, row by row and never through
 * anybody, once nobody is left to fight him.
 */
final class GormPillars {
    /** Rows from the floor that somebody running into it would find. */
    private static final int LOW = 3;
    private static final int ROW_EVERY = 3;
    /** From the blow until the pieces from the top reach the floor. */
    private static final int COMES_DOWN = 18;
    private static final int DONE = Pillar.HEIGHT;

    private final List<BlockPos> feet;
    /** For each one, the next row to put back; {@link #DONE} if none is missing or it is meant to be broken. */
    private final int[] rows;
    private Vec3 falling = Vec3.ZERO;
    private int fallen;
    private int age;

    GormPillars(List<BlockPos> feet) {
        this.feet = feet;
        rows = new int[feet.size()];
        Arrays.fill(rows, DONE);
    }

    private static boolean stands(ServerLevel level, BlockPos foot) {
        for (int row = 0; row < LOW; row++) {
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    BlockPos at = foot.offset(x, row, z);
                    if (level.getBlockState(at).is(Pillar.state(x, row, z).getBlock())) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /** How many he can still run into. */
    int left(ServerLevel level) {
        return (int) feet.stream().filter(foot -> stands(level, foot)).count();
    }

    /** The one this body touches, or null. */
    @Nullable
    BlockPos touched(ServerLevel level, Vec3 at, double half) {
        for (BlockPos foot : feet) {
            if (GormGround.touches(at.x - foot.getX() - 0.5, at.z - foot.getZ() - 0.5, half) && stands(level, foot)) {
                return foot;
            }
        }
        return null;
    }

    /** Down it comes. The pieces are only seen: they hurt nobody and leave nothing. */
    void bringDown(ServerLevel level, BlockPos foot, Vec3 push) {
        rows[feet.indexOf(foot)] = DONE;
        for (int row = 0; row < Pillar.HEIGHT; row++) {
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    BlockPos at = foot.offset(x, row, z);
                    BlockState state = level.getBlockState(at);
                    if (!state.is(Pillar.state(x, row, z).getBlock())) {
                        continue;
                    }
                    // Half of them fall; the rest is dust.
                    if ((x + row + z & 1) == 0) {
                        FallingBlockEntity piece = FallingBlockEntity.fall(level, at, state);
                        piece.disableDrop();
                        double high = row / (double) Pillar.HEIGHT;
                        piece.setDeltaMovement(push.x * (0.25 - 0.1 * high) + (x + level.random.nextGaussian() * 0.6) * 0.07, 0.12 * (1 - high),
                                push.z * (0.25 - 0.1 * high) + (z + level.random.nextGaussian() * 0.6) * 0.07);
                    } else {
                        level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), at.getX() + 0.5, at.getY() + 0.5,
                                at.getZ() + 0.5, 5, 0.3, 0.3, 0.3, 0.1);
                    }
                }
            }
        }
        falling = Vec3.atBottomCenterOf(foot).add(push.scale(1.2));
        fallen = COMES_DOWN;
        sound(level, foot, SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, 1.6F, 0.4F);
        sound(level, foot, SoundEvents.NETHERITE_BLOCK_BREAK, 3, 0.5F);
        sound(level, foot, SoundEvents.GENERIC_EXPLODE.value(), 1.4F, 0.6F);
    }

    private static void sound(ServerLevel level, BlockPos at, SoundEvent what, float volume, float pitch) {
        level.playSound(null, at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5, what, SoundSource.HOSTILE, volume, pitch);
    }

    /** From now on, whatever is missing comes back. */
    void putBack() {
        Arrays.fill(rows, 0);
    }

    /** Whether some are still on their way back. */
    boolean rising() {
        for (int row : rows) {
            if (row < DONE) {
                return true;
            }
        }
        return false;
    }

    void tick(ServerLevel level) {
        if (fallen > 0 && --fallen < 6) {
            land(level);
        }
        if (++age % ROW_EVERY != 0) {
            return;
        }
        for (int i = 0; i < rows.length; i++) {
            BlockPos foot = feet.get(i);
            if (rows[i] >= DONE || !level.isLoaded(foot)) {
                continue;
            }
            // What is whole already takes no time.
            while (rows[i] < DONE && whole(level, foot, rows[i])) {
                rows[i]++;
            }
            if (rows[i] < DONE && free(level, foot, rows[i])) {
                place(level, foot, rows[i]++);
            }
        }
    }

    /** The heap reaches the floor. */
    private void land(ServerLevel level) {
        BlockParticleOption dust = new BlockParticleOption(ParticleTypes.BLOCK, Pillar.state(1, 1, 1));
        level.sendParticles(dust, falling.x, falling.y + 0.3, falling.z, 40, 1.3, 0.2, 1.3, 0.2);
        level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, falling.x, falling.y + 0.3, falling.z, 4, 1.2, 0.1, 1.2, 0.02);
        if (fallen % 2 == 0) {
            sound(level, BlockPos.containing(falling), SoundEvents.DEEPSLATE_BREAK, 2, 0.5F + 0.05F * fallen);
        }
    }

    private static boolean whole(ServerLevel level, BlockPos foot, int row) {
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                if (!level.getBlockState(foot.offset(x, row, z)).equals(Pillar.state(x, row, z))) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Nobody stands there, so nobody is buried: whoever is on top of it is waited for. */
    private static boolean free(ServerLevel level, BlockPos foot, int row) {
        AABB there = new AABB(foot.getX() - 1, foot.getY() + row, foot.getZ() - 1, foot.getX() + 2, foot.getY() + row + 1,
                foot.getZ() + 2);
        return level.getEntitiesOfClass(LivingEntity.class, there.inflate(0.05), e -> e.isAlive() && !e.isSpectator()).isEmpty();
    }

    private static void place(ServerLevel level, BlockPos foot, int row) {
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                BlockPos at = foot.offset(x, row, z);
                BlockState now = level.getBlockState(at);
                BlockState state = Pillar.state(x, row, z);
                if (now.equals(state) || level.getBlockEntity(at) != null) {
                    continue;
                }
                if (!now.canBeReplaced()) {
                    level.destroyBlock(at, true); // Somebody built there: they get it back.
                }
                level.setBlock(at, state, Block.UPDATE_ALL);
            }
        }
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Pillar.state(0, row, 1)), foot.getX() + 0.5,
                foot.getY() + row + 0.5, foot.getZ() + 0.5, 12, 0.9, 0.3, 0.9, 0.05);
        sound(level, foot.above(row), SoundEvents.DEEPSLATE_BRICKS_PLACE, 1.2F, 0.5F + 0.03F * row);
    }
}
