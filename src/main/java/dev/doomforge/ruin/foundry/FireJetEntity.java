package dev.doomforge.ruin.foundry;

import dev.doomforge.DoomForge;
import dev.doomforge.config.FoundryConfig;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.ruin.foundry.core.JetCycle;
import dev.doomforge.ruin.foundry.core.JetCycle.Phase;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Burns what stands in front of its mouth, once a burst. A dash goes through the fire and the aegis stops it. */
public final class FireJetEntity extends BlockEntity {
    /** Tagged {@code minecraft:is_fire}: creatures of fire and the potion do not mind it. */
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "fire_jet"));
    /** Its fire is a little thinner than the blocks it goes through: a hit is always seen. */
    private static final double THIN = 0.15;
    private final Set<Integer> burnt = new HashSet<>();
    /** Blocks the fire of this burst goes before something stops it. */
    private int length;

    public FireJetEntity(BlockPos pos, BlockState state) {
        super(FoundryBlocks.FIRE_JET_ENTITY.get(), pos, state);
    }

    static void burn(Level level, BlockPos pos, BlockState state, FireJetEntity jet) {
        long time = level.getGameTime();
        int beat = state.getValue(FireJetBlock.BEAT);
        if (JetCycle.phase(time, beat) != Phase.BURST) {
            return;
        }
        if (JetCycle.starts(time, beat, Phase.BURST)) {
            jet.burnt.clear();
            jet.length = 0;
        }
        Direction to = state.getValue(FireJetBlock.FACING);
        if (jet.length == 0) {
            jet.length = reach(level, pos, to);
        }
        if (jet.length == 0) {
            return;
        }
        DamageSource source = new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(DAMAGE), Vec3.atCenterOf(pos));
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, fire(pos, to, jet.length))) {
            // Whoever dashes is not touched, and still may be if the dash ends inside.
            if (entity instanceof Player player && MobilityAttachments.state(player).invulnerableAt(time)
                    || jet.burnt.contains(entity.getId())) {
                continue;
            }
            jet.burnt.add(entity.getId());
            entity.hurt(source, FoundryConfig.jetDamage());
        }
    }

    /** What burns in front of a mouth that looks there. */
    static AABB fire(BlockPos pos, Direction to, int length) {
        AABB box = new AABB(pos.relative(to)).minmax(new AABB(pos.relative(to, length)));
        return to == Direction.UP ? box.inflate(1 - THIN, 0, 1 - THIN)
                : to.getAxis() == Direction.Axis.X ? box.inflate(0, 0, -THIN)
                : box.inflate(-THIN, 0, 0);
    }

    private static int reach(Level level, BlockPos pos, Direction to) {
        int most = JetCycle.length(to == Direction.UP);
        for (int i = 1; i <= most; i++) {
            BlockPos at = pos.relative(to, i);
            if (level.getBlockState(at).isCollisionShapeFullBlock(level, at)) {
                return i - 1;
            }
        }
        return most;
    }

    /** From 0 to 1, how hot its mouth looks. */
    public float heat(float partialTick) {
        return level == null ? 0
                : JetCycle.heat(level.getGameTime() + (double) partialTick, getBlockState().getValue(FireJetBlock.BEAT));
    }

    static void show(Level level, BlockPos pos, BlockState state, FireJetEntity jet) {
        long time = level.getGameTime();
        int beat = state.getValue(FireJetBlock.BEAT);
        Phase phase = JetCycle.phase(time, beat);
        if (phase == Phase.QUIET) {
            return;
        }
        Direction to = state.getValue(FireJetBlock.FACING);
        RandomSource random = level.random;
        double x = pos.getX() + 0.5 + to.getStepX() * 0.55;
        double y = pos.getY() + 0.5 + to.getStepY() * 0.55;
        double z = pos.getZ() + 0.5 + to.getStepZ() * 0.55;
        if (JetCycle.starts(time, beat, phase)) {
            jet.length = reach(level, pos, to);
            if (phase == Phase.WARNING) {
                level.playLocalSound(x, y, z, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.35F, 0.5F, false);
            } else {
                level.playLocalSound(x, y, z, SoundEvents.BLAZE_SHOOT, SoundSource.BLOCKS, 0.7F, 0.6F, false);
            }
        }
        if (phase == Phase.WARNING) {
            // Along all the ground that is about to burn, so that nobody has to look for the mouth.
            for (int i = 0; i < 3; i++) {
                double along = random.nextDouble() * Math.max(1, to == Direction.UP ? 1 : jet.length);
                double aside = to == Direction.UP ? 1.4 : 0.4;
                level.addParticle(random.nextInt(3) == 0 ? ParticleTypes.SMALL_FLAME : ParticleTypes.SMOKE,
                        x + to.getStepX() * along + (to.getStepX() == 0 ? spread(random, aside) : 0),
                        to == Direction.UP ? y : pos.getY() + 0.1,
                        z + to.getStepZ() * along + (to.getStepZ() == 0 ? spread(random, aside) : 0), 0, 0.03, 0);
            }
            return;
        }
        double wide = to == Direction.UP ? 1.1 : 0.3;
        int flames = to == Direction.UP ? 26 : jet.length * 2;
        for (int i = 0; i < flames; i++) {
            double along = random.nextDouble() * jet.length;
            double a = to.getStepX() == 0 ? spread(random, wide) : 0;
            double c = to.getStepZ() == 0 ? spread(random, wide) : 0;
            double up = to == Direction.UP ? 0 : random.nextDouble() * 1.5 - 0.4;
            level.addParticle(i % 9 == 0 ? ParticleTypes.LARGE_SMOKE : ParticleTypes.FLAME, true,
                    x + to.getStepX() * along + a, y + to.getStepY() * along + up, z + to.getStepZ() * along + c,
                    to.getStepX() * 0.12, to.getStepY() * 0.14 + 0.01, to.getStepZ() * 0.12);
        }
    }

    private static double spread(RandomSource random, double wide) {
        return (random.nextDouble() * 2 - 1) * wide;
    }
}
