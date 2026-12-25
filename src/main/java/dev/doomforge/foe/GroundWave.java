package dev.doomforge.foe;

import dev.doomforge.foe.core.WaveRing;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * The shock that runs along the ground from a heavy blow, for mobs, bosses and players alike. It is jumped over.
 * It hurts nobody by itself: whoever starts it says what happens to each one it touches.
 */
public final class GroundWave {
    /** Points of dust per block of front, and at most in all. */
    private static final double DUST = 1.6;
    private static final int MOST_DUST = 72;
    private static final List<GroundWave> RUNNING = new ArrayList<>();

    private final ServerLevel level;
    @Nullable
    private final Entity owner;
    private final Vec3 centre;
    /** Just over the floor there, or in the middle of the owner if that is inside a block. */
    private final Vec3 source;
    private final WaveRing ring;
    private final ParticleOptions crest;
    private final Consumer<LivingEntity> touch;
    private final Set<Entity> touched = new HashSet<>();
    private int tick;

    private GroundWave(ServerLevel level, @Nullable Entity owner, Vec3 centre, WaveRing ring, ParticleOptions crest,
            Consumer<LivingEntity> touch) {
        this.level = level;
        this.owner = owner;
        this.centre = centre;
        Vec3 over = centre.add(0, 0.5, 0);
        source = owner == null || level.noCollision(new AABB(over, over).inflate(0.05)) ? over : owner.getBoundingBox().getCenter();
        this.ring = ring;
        this.crest = crest;
        this.touch = touch;
    }

    /**
     * @param centre on the floor
     * @param touch  called once for each living thing it reaches, never for {@code owner}, who may be null
     */
    public static void start(ServerLevel level, @Nullable Entity owner, Vec3 centre, WaveRing ring, Consumer<LivingEntity> touch) {
        start(level, owner, centre, ring, FoeParticles.WAVE_CREST.get(), touch);
    }

    /** @param crest what its front is made of: something that lives for few ticks, or the ring is not read */
    public static void start(ServerLevel level, @Nullable Entity owner, Vec3 centre, WaveRing ring, ParticleOptions crest,
            Consumer<LivingEntity> touch) {
        RUNNING.add(new GroundWave(level, owner, centre, ring, crest, touch));
        level.playSound(null, centre.x, centre.y, centre.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE,
                0.5F, 1.4F);
    }

    static void onLevelTick(LevelTickEvent.Post event) {
        if (RUNNING.isEmpty() || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        // A touch may start another wave: those begin on the next tick.
        for (GroundWave wave : List.copyOf(RUNNING)) {
            if (wave.level == level && !wave.advance()) {
                RUNNING.remove(wave);
            }
        }
    }

    static void onServerStopped(ServerStoppedEvent event) {
        RUNNING.clear();
    }

    private boolean advance() {
        if (ring.over(++tick)) {
            return false;
        }
        double radius = ring.radius(tick);
        for (LivingEntity one : level.getEntitiesOfClass(LivingEntity.class,
                new AABB(centre, centre).inflate(radius + 2, 3, radius + 2), e -> e != owner && e.isAlive() && !e.isSpectator())) {
            double distance = Math.hypot(one.getX() - centre.x, one.getZ() - centre.z);
            if (!touched.contains(one)
                    && ring.touches(tick, distance, one.getBbWidth() * 0.5, one.getY() - centre.y)
                    && reaches(one)) {
                touched.add(one);
                touch.accept(one);
            }
        }
        dust(radius);
        return true;
    }

    /** Nothing solid between the blow and them. Whoever only stands behind something low is reached over it. */
    private boolean reaches(LivingEntity one) {
        return clear(one, one.getBoundingBox().getCenter()) || clear(one, one.getEyePosition());
    }

    private boolean clear(LivingEntity one, Vec3 to) {
        return level.clip(new ClipContext(source, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, one))
                .getType() == HitResult.Type.MISS;
    }

    private void dust(double radius) {
        int points = (int) Math.min(MOST_DUST, Math.max(8, 2 * Math.PI * radius * DUST));
        double turn = level.random.nextDouble();
        for (int i = 0; i < points; i++) {
            double angle = 2 * Math.PI * (i + turn) / points;
            double x = centre.x + Math.cos(angle) * radius;
            double z = centre.z + Math.sin(angle) * radius;
            BlockPos floor = floor(x, z);
            if (floor == null) {
                continue;
            }
            level.sendParticles(crest, x, floor.getY() + 1.0, z, 1, 0, 0, 0, 0);
            if (i % 3 == 0) {
                BlockState state = level.getBlockState(floor);
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), x, floor.getY() + 1.05, z, 1,
                        0.08, 0.05, 0.08, 0.05);
            }
        }
    }

    /** The block it runs over there: one step up or down from the centre at most. */
    @Nullable
    private BlockPos floor(double x, double z) {
        for (int up = 0; up >= -2; up--) {
            BlockPos pos = BlockPos.containing(x, centre.y + up, z);
            if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
                return pos;
            }
        }
        return null;
    }
}
