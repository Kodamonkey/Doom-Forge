package dev.doomforge.deep;

import dev.doomforge.deep.core.HallPlan;
import dev.doomforge.deep.core.MarkShape;
import dev.doomforge.foe.Strikes;
import dev.doomforge.foe.core.Blow;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Something on the floor of a hall that everybody has to see: where a ball of slag comes down, a line of fire, a
 * third of the hall. It fills with light while it warns, and then it burns whoever stands on it. {@link Kind#LIGHT} and
 * {@link Kind#BLADE} do no harm. Never saved.
 */
public final class FloorMark extends Entity {
    public enum Kind {
        /** A ball of slag falls on it, and embers stay. */
        SLAG,
        /** The floor splits in a straight line. */
        FIRE,
        /** The channels of a third of the hall. */
        CHANNELS,
        /** The way back. */
        LIGHT,
        /** The blade that is being finished, over the anvil. */
        BLADE
    }

    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(FloorMark.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(FloorMark.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> WIDTH = SynchedEntityData.defineId(FloorMark.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> WARN = SynchedEntityData.defineId(FloorMark.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> BURN = SynchedEntityData.defineId(FloorMark.class, EntityDataSerializers.INT);
    /** From the mark to where the ball was thrown from. */
    private static final EntityDataAccessor<Vector3f> THROWN = SynchedEntityData.defineId(FloorMark.class, EntityDataSerializers.VECTOR3);
    /** For the blade: how finished it is. */
    private static final EntityDataAccessor<Float> DONE = SynchedEntityData.defineId(FloorMark.class, EntityDataSerializers.FLOAT);
    private static final int BITE_EVERY = 10;

    @Nullable
    private Mob owner;
    /** Null when it does no harm. */
    @Nullable
    private Blow first;
    private Blow then;

    public FloorMark(EntityType<? extends FloorMark> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    /**
     * @param owner whose blow it is: it goes with them
     * @param first what it does when it bursts
     * @param then  what it does to those who stay
     */
    public static FloorMark burning(Mob owner, Kind kind, MarkShape shape, Vec3 at, float yaw, int warn, int burn, Blow first, Blow then) {
        FloorMark mark = harmless(owner.level(), kind, at, warn, burn);
        mark.owner = owner;
        mark.first = first;
        mark.then = then;
        mark.setYRot(yaw);
        mark.yRotO = yaw;
        mark.entityData.set(SIZE, (float) shape.size());
        mark.entityData.set(WIDTH, (float) shape.width());
        return mark;
    }

    static FloorMark harmless(Level level, Kind kind, Vec3 at, int warn, int burn) {
        FloorMark mark = new FloorMark(DeepRegistry.FLOOR_MARK.get(), level);
        mark.setPos(at);
        mark.entityData.set(KIND, kind.ordinal());
        mark.entityData.set(WARN, warn);
        mark.entityData.set(BURN, burn);
        return mark;
    }

    public FloorMark thrownFrom(Vec3 hand) {
        entityData.set(THROWN, hand.subtract(position()).toVector3f());
        return this;
    }

    void setDone(float share) {
        entityData.set(DONE, share);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(KIND, 0).define(SIZE, 1F).define(WIDTH, 1F).define(WARN, 1).define(BURN, 0)
                .define(THROWN, new Vector3f()).define(DONE, 0F);
    }

    public Kind kind() {
        return Kind.values()[Mth.clamp(entityData.get(KIND), 0, Kind.values().length - 1)];
    }

    public MarkShape shape() {
        return switch (kind()) {
            case FIRE -> MarkShape.strip(entityData.get(SIZE), entityData.get(WIDTH));
            case CHANNELS -> MarkShape.third(Math.round(entityData.get(SIZE)));
            default -> MarkShape.disc(entityData.get(SIZE));
        };
    }

    public int warn() {
        return entityData.get(WARN);
    }

    public int burn() {
        return entityData.get(BURN);
    }

    public Vector3f thrown() {
        return entityData.get(THROWN);
    }

    public float done() {
        return entityData.get(DONE);
    }

    /** Whether it still has to do somebody harm for the first time, and in how many ticks: -1 if not. */
    int pending() {
        return first != null && tickCount < warn() ? warn() - tickCount : -1;
    }

    /** Whether a body there would be on it. */
    public boolean covers(Vec3 feet) {
        double dx = feet.x - getX();
        double dz = feet.z - getZ();
        double up = feet.y - getY();
        if (kind() == Kind.CHANNELS) {
            return shape().covers(dx, dz, up);
        }
        Vec3 ahead = Vec3.directionFromRotation(0, getYRot());
        return shape().covers(dx * ahead.x + dz * ahead.z, dx * ahead.z - dz * ahead.x, up);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level) || kind() == Kind.LIGHT || kind() == Kind.BLADE) {
            return;
        }
        int burning = tickCount - warn();
        if (owner == null || owner.isRemoved() || burning > burn()) {
            discard();
            return;
        }
        if (burning == 0) {
            burst(level);
        }
        if (burning >= 0 && burning % BITE_EVERY == 0) {
            bite(level, burning == 0 ? first : then);
        }
    }

    private void bite(ServerLevel level, Blow blow) {
        double reach = kind() == Kind.CHANNELS ? HallPlan.FLOOR + 1 : shape().size() + 1;
        for (Player player : level.getEntitiesOfClass(Player.class, new AABB(position(), position()).inflate(reach, 2, reach),
                p -> p.isAlive() && !p.isSpectator() && covers(p.position()))) {
            Strikes.harm(owner, blow, player);
        }
    }

    private void burst(ServerLevel level) {
        switch (kind()) {
            case SLAG -> {
                level.sendParticles(ParticleTypes.LAVA, getX(), getY() + 0.2, getZ(), 14, 0.6, 0.1, 0.6, 0);
                level.sendParticles(ParticleTypes.FLAME, getX(), getY() + 0.3, getZ(), 24, 0.5, 0.1, 0.5, 0.12);
                for (int i = 0; i < 8; i++) { // Round the edge: over the middle it would be in the eyes of whoever stands there.
                    double a = Math.PI * i / 4;
                    level.sendParticles(ParticleTypes.LARGE_SMOKE, getX() + Math.cos(a) * shape().size(), getY() + 0.4,
                            getZ() + Math.sin(a) * shape().size(), 1, 0.1, 0.1, 0.1, 0.02);
                }
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.DRAGON_FIREBALL_EXPLODE, SoundSource.HOSTILE, 1.1F, 0.8F);
            }
            case FIRE -> level.playSound(null, getX(), getY(), getZ(), SoundEvents.FIRECHARGE_USE, SoundSource.HOSTILE, 1.2F, 0.6F);
            case CHANNELS -> {
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.BLAZE_SHOOT, SoundSource.HOSTILE, 3, 0.45F);
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.LAVA_POP, SoundSource.HOSTILE, 3, 0.5F);
            }
            case LIGHT, BLADE -> { }
        }
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        double wide = kind() == Kind.CHANNELS ? HallPlan.FLOOR + 1 : Math.max(3, shape().size() + 1);
        return getBoundingBox().inflate(wide, kind() == Kind.SLAG || kind() == Kind.LIGHT ? 12 : 2, wide);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return true;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE;
    }

    @Override
    public boolean canChangeDimensions(Level from, Level to) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
