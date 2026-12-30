package dev.doomforge.ruin;

import dev.doomforge.config.SagaConfig;
import dev.doomforge.config.StealthConfig;
import dev.doomforge.foe.core.Stealth;
import dev.doomforge.murk.core.Puff;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** The fires of the mod before a breath or a spell. The flame takes fright and goes out for a while; the ember wakes. */
public final class Fires {
    /** Lit in the worlds that were saved without it. */
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    /** Somebody put it there by hand: nothing puts it out. */
    public static final BooleanProperty PLACED = BooleanProperty.create("placed");
    /** Until a flame comes back. */
    public static final int OUT_TICKS = 60 * 20;

    /** A block with {@link #LIT} and {@link #PLACED} that hands its tick over to {@link #comesBack}. */
    public interface Flame {
    }

    /** A block with a fire that no breath puts out. */
    public interface DeepEmber {
        void stirred(ServerLevel level, BlockPos pos, BlockState state);
    }

    private Fires() {
    }

    /** From this mouth, along this look. */
    public static void blown(ServerPlayer player, Vec3 mouth, Vec3 look) {
        forEach(player, mouth, Puff.REACH, true, at -> Puff.reaches(look.x, look.y, look.z, at.x, at.y, at.z));
    }

    /** A repulsion of this player. */
    public static void repelled(ServerPlayer player, double radius) {
        if (fearMagic()) {
            Vec3 eyes = player.getEyePosition();
            Vec3 feet = player.position().subtract(eyes);
            forEach(player, eyes, radius + player.getEyeHeight(), false, at -> at.distanceTo(feet) <= radius);
        }
    }

    /** Something this player threw has hit this block. */
    public static void struck(ServerPlayer player, BlockPos pos) {
        if (fearMagic()) {
            putOut(player.serverLevel(), pos, player.serverLevel().getBlockState(pos));
        }
    }

    /** As long as neither the saga nor the shadow is on, spells do to them what they always did: nothing. */
    private static boolean fearMagic() {
        return SagaConfig.enabled() || StealthConfig.world() != Stealth.OFF;
    }

    /** @param reaches whether it gets to this place, as seen from {@code from} */
    private static void forEach(ServerPlayer player, Vec3 from, double far, boolean wakes, Predicate<Vec3> reaches) {
        ServerLevel level = player.serverLevel();
        BlockPos centre = BlockPos.containing(from);
        int blocks = (int) Math.ceil(far);
        for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-blocks, -blocks, -blocks), centre.offset(blocks, blocks, blocks))) {
            if (!level.isLoaded(pos)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            boolean ember = wakes && state.getBlock() instanceof DeepEmber;
            if (!ember && !(state.getBlock() instanceof Flame) || !reaches.test(Vec3.atCenterOf(pos).subtract(from))
                    || !open(level, player, from, pos)) {
                continue;
            }
            if (ember) {
                ((DeepEmber) state.getBlock()).stirred(level, pos.immutable(), state);
            } else {
                putOut(level, pos.immutable(), state);
            }
        }
    }

    private static boolean open(ServerLevel level, ServerPlayer player, Vec3 from, BlockPos pos) {
        BlockHitResult hit = level.clip(new ClipContext(from, Vec3.atCenterOf(pos), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(pos);
    }

    private static void putOut(ServerLevel level, BlockPos pos, BlockState state) {
        if (!(state.getBlock() instanceof Flame) || !state.getValue(LIT) || state.getValue(PLACED)) {
            return;
        }
        level.setBlockAndUpdate(pos, state.setValue(LIT, false));
        level.scheduleTick(pos, state.getBlock(), OUT_TICKS);
        level.playSound(null, pos, SoundEvents.CANDLE_EXTINGUISH, SoundSource.BLOCKS, 1.6F, 0.6F);
        level.sendParticles(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 14, 0.18, 0.12, 0.18, 0.02);
    }

    /** What a {@link Flame} does in its tick. */
    public static void comesBack(BlockState state, ServerLevel level, BlockPos pos) {
        if (!state.getValue(LIT)) {
            level.setBlockAndUpdate(pos, state.setValue(LIT, true));
            level.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.4F, 1.5F);
        }
    }
}
