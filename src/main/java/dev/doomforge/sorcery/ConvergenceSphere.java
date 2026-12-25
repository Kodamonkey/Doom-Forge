package dev.doomforge.sorcery;

import dev.doomforge.combat.server.Blows;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.foe.ReactsToBlows;
import dev.doomforge.foe.core.BlowKind;
import dev.doomforge.foe.core.BlowResult;
import dev.doomforge.sorcery.core.BoltMath;
import dev.doomforge.sorcery.core.Box;
import dev.doomforge.sorcery.core.ConvergenceMath;
import dev.doomforge.sorcery.core.ConvergenceTuning;
import dev.doomforge.sorcery.core.Vec;
import dev.doomforge.sorcery.net.SpellBurstPayload;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.entity.PartEntity;
import net.neoforged.neoforge.event.EventHooks;

/**
 * Convergence in flight: a sphere that grows, goes through every living thing in its way, hurting each
 * one once, and ends at the first wall. Straight, with no gravity and no drag, like {@link ArcaneBolt}.
 * It is measured from its centre, which is also its position. Never saved: it lives a couple of seconds.
 */
public class ConvergenceSphere extends Projectile {
    /** Ticks without sparks: born in the hand, they would cover the caster's view. */
    private static final int TRAIL_AFTER = 3;
    private static final EntityDataAccessor<Float> POWER =
            SynchedEntityData.defineId(ConvergenceSphere.class, EntityDataSerializers.FLOAT);
    private static final double MAX_VIEW_DISTANCE = 160;
    /** No dust closer than this to a player: so near they are big squares that hide the view. */
    private static final double CLEAR_OF_EYES = 2.5;
    /** Strength of the shove, on Minecraft's knockback scale, for the weakest and the strongest sphere. */
    private static final double MIN_SHOVE = 1.0;
    private static final double MAX_SHOVE = 1.8;

    private float radius = ConvergenceMath.START_RADIUS;
    private float damage;
    private double remainingRange;
    private int remainingLife;
    /** Whom it already hurt. */
    private final IntSet struck = new IntOpenHashSet();
    /** Where the next sweep starts: the caster's eyes at first, so that nobody at arm's length is skipped. */
    private Vec3 sweptTo;

    public ConvergenceSphere(EntityType<? extends ConvergenceSphere> type, Level level) {
        super(type, level);
    }

    /**
     * A sphere ready to add to the level.
     *
     * @param eye       the caster's eyes, where its first sweep starts
     * @param origin    the caster's hand, where it is seen to start
     * @param direction a unit vector
     */
    public static ConvergenceSphere create(Level level, LivingEntity owner, Vec3 eye, Vec3 origin, Vec3 direction,
            float power, float damage, ConvergenceTuning t) {
        ConvergenceSphere sphere = new ConvergenceSphere(SorceryEntities.CONVERGENCE_SPHERE.get(), level);
        sphere.setOwner(owner);
        sphere.entityData.set(POWER, power);
        sphere.damage = damage;
        sphere.remainingRange = t.range();
        sphere.remainingLife = BoltMath.lifetimeTicks(t.range(), t.speed());
        sphere.sweptTo = eye;
        sphere.setPos(origin);
        sphere.setDeltaMovement(direction.scale(t.speed()));
        return sphere;
    }

    /** 0 to 1: how long it was charged. */
    public float power() {
        return entityData.get(POWER);
    }

    public float radius(float partialTick) {
        return ConvergenceMath.radius(tickCount + partialTick, power());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(POWER, 0F);
    }

    /** Around the centre, as big as it looks. Also called by the superclass before {@link #radius} exists. */
    @Override
    protected AABB makeBoundingBox() {
        double size = 2.0 * radius;
        return AABB.ofSize(position(), size, size, size);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < MAX_VIEW_DISTANCE * MAX_VIEW_DISTANCE;
    }

    @Override
    public void tick() {
        super.tick();
        radius = radius(0);
        Vec3 from = position();
        Vec3 motion = getDeltaMovement();
        Vec3 to = from.add(motion);
        if (level() instanceof ServerLevel server) {
            if (ServerConfig.sorcery().convergence().breaksBlocks()) {
                carve(server, from, to);
            }
            BlockHitResult wall = clip(from, to);
            boolean blocked = wall.getType() != HitResult.Type.MISS;
            if (sweep(sweptTo == null ? from : sweptTo, blocked ? wall.getLocation() : to)) {
                return; // Turned back: it goes on from there next tick.
            }
            if (blocked && !EventHooks.onProjectileImpact(this, wall)) {
                setPos(wall.getLocation());
                hitTargetOrDeflectSelf(wall);
                return;
            }
            sweptTo = to;
            remainingRange -= motion.length();
            remainingLife--;
            if (remainingRange <= 0 || remainingLife <= 0) {
                setPos(to);
                collapse();
                return;
            }
        } else {
            BlockHitResult wall = clip(from, to);
            // The client waits at the wall for the server's word. Not when the sphere may go through it.
            if (wall.getType() != HitResult.Type.MISS && !ServerConfig.sorcery().convergence().breaksBlocks()) {
                to = wall.getLocation();
            }
            spawnTrail(to.subtract(from));
        }
        setPos(to);
    }

    private BlockHitResult clip(Vec3 from, Vec3 to) {
        return level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
    }

    /**
     * Hits, nearest first, everything the sphere touches on its way. True if something turned the sphere
     * away; then it already is where that happened.
     */
    private boolean sweep(Vec3 from, Vec3 to) {
        Vec start = vec(from);
        Vec end = vec(to);
        List<Entity> targets = level().getEntities(this, new AABB(from, to).inflate(radius), this::canHitEntity);
        targets.sort(Comparator.comparingDouble(e -> from.distanceToSqr(e.position())));
        for (Entity target : targets) {
            AABB box = target.getBoundingBox();
            Box body = new Box(new Vec(box.minX, box.minY, box.minZ), new Vec(box.maxX, box.maxY, box.maxZ));
            if (body.distance(start, end) > radius || struck.contains(idOf(target))) {
                continue;
            }
            Vec3 at = nearestOnPath(from, to, box.getCenter());
            // A wall next to the path covers whoever stands behind it.
            if (clip(at, box.getCenter()).getType() != HitResult.Type.MISS) {
                continue;
            }
            Vec3 motion = getDeltaMovement();
            EntityHitResult hit = new EntityHitResult(target, at);
            if (EventHooks.onProjectileImpact(this, hit)) {
                if (target instanceof Player holder && FarnessField.isUp(holder) && FarnessField.stops(holder, this)) {
                    continue; // Held, not sent back: whoever it struck already stays struck.
                }
                if (!getDeltaMovement().equals(motion)) {
                    turnBack(at);
                    return true;
                }
                continue;
            }
            hitTargetOrDeflectSelf(hit);
            if (isRemoved()) {
                return true; // Undone by whoever it struck.
            }
            if (!getDeltaMovement().equals(motion)) {
                turnBack(at);
                return true;
            }
        }
        return false;
    }

    /** An aegis sent it back: whoever it went through before may be hit again, now by its new owner. */
    private void turnBack(Vec3 at) {
        struck.clear();
        setPos(at);
        sweptTo = at;
        hasImpulse = true;
    }

    private static Vec3 nearestOnPath(Vec3 from, Vec3 to, Vec3 point) {
        Vec3 path = to.subtract(from);
        double length = path.lengthSqr();
        return length < 1.0E-9 ? from
                : from.add(path.scale(Math.clamp(point.subtract(from).dot(path) / length, 0.0, 1.0)));
    }

    /** The parts of a dragon count as one body. */
    private static int idOf(Entity target) {
        return target instanceof PartEntity<?> part ? part.getParent().getId() : target.getId();
    }

    /** What the bolt may hit, except the owner's team and pets: it goes through crowds. */
    @Override
    protected boolean canHitEntity(Entity target) {
        Entity body = target instanceof PartEntity<?> part ? part.getParent() : target;
        if (!(body instanceof LivingEntity) || !super.canHitEntity(target) || ownedBy(body)) {
            return false;
        }
        Entity owner = getOwner();
        return owner == null || !owner.isAlliedTo(body)
                && !(body instanceof OwnableEntity pet && owner.getUUID().equals(pet.getOwnerUUID()));
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        Entity target = result.getEntity();
        struck.add(idOf(target));
        if (getOwner() instanceof ServerPlayer caster
                && Blows.ask(caster, target, BlowKind.CONVERGENCE) != BlowResult.LANDS) {
            if (target instanceof ReactsToBlows rival) {
                float share = rival.letsThrough();
                if (share > 0) {
                    target.hurt(SorceryDamage.convergence(level(), this, caster), damage * share);
                }
                if (rival.undoes(BlowKind.CONVERGENCE)) {
                    collapse();
                }
            }
            return;
        }
        if (!target.hurt(SorceryDamage.convergence(level(), this, getOwner()), damage)) {
            return; // Dodged, blocked or not to be hurt: it goes by without a trace.
        }
        Vec3 direction = getDeltaMovement().normalize();
        if (target instanceof LivingEntity living) {
            living.knockback(MIN_SHOVE + (MAX_SHOVE - MIN_SHOVE) * power(), -direction.x, -direction.z);
            living.hurtMarked = true;
        }
        Vec3 at = target.getBoundingBox().getCenter();
        SpellBurstPayload.send(this, SpellBurstPayload.Kind.PIERCE, at, direction, radius);
        level().playSound(null, at.x, at.y, at.z, SorcerySounds.CONVERGENCE_PIERCE, getSoundSource(),
                SorcerySounds.CONVERGENCE_PIERCE_VOLUME, SorcerySounds.CONVERGENCE_PIERCE_PITCH);
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        collapse();
    }

    /** It falls into itself and bursts, hurting nobody. The client waits for the server's word. */
    void collapse() {
        if (level().isClientSide) {
            return;
        }
        SpellBurstPayload.send(this, SpellBurstPayload.Kind.COLLAPSE, position(), getDeltaMovement().normalize(), radius);
        level().playSound(null, getX(), getY(), getZ(), SorcerySounds.CONVERGENCE_COLLAPSE, getSoundSource(),
                SorcerySounds.CONVERGENCE_COLLAPSE_VOLUME, SorcerySounds.CONVERGENCE_COLLAPSE_PITCH);
        discard();
    }

    /** Removes the breakable blocks around this tick's path, as far as the owner could break them by hand. */
    private void carve(ServerLevel level, Vec3 from, Vec3 to) {
        Entity owner = getOwner();
        if (!(owner instanceof ServerPlayer) && !EventHooks.canEntityGrief(level, owner)) {
            return;
        }
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(new AABB(from, to).inflate(radius).getMinPosition()),
                BlockPos.containing(new AABB(from, to).inflate(radius).getMaxPosition()))) {
            BlockState state = level.getBlockState(pos);
            Vec3 centre = Vec3.atCenterOf(pos);
            if (state.getCollisionShape(level, pos).isEmpty() || state.getDestroySpeed(level, pos) < 0
                    || centre.distanceTo(nearestOnPath(from, to, centre)) > radius) {
                continue;
            }
            if (!(owner instanceof ServerPlayer player) || level.mayInteract(player, pos) && !CommonHooks
                    .fireBlockBreak(level, player.gameMode.getGameModeForPlayer(), player, pos, state).isCanceled()) {
                level.destroyBlock(pos, false, owner);
            }
        }
    }

    /** Client only: dust torn off along the way, that stays behind. */
    private void spawnTrail(Vec3 motion) {
        // Held off by Farness there is no wake, only dust piling up before the holder's eyes.
        if (tickCount <= TRAIL_AFTER || FarnessField.isHeld(this)) {
            return;
        }
        for (int i = 0; i < 5; i++) {
            Vec3 off = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize()
                    .scale(radius * (0.7 + 0.5 * random.nextFloat()));
            Vec3 at = position().add(motion.scale(random.nextFloat())).add(off);
            if (level().hasNearbyAlivePlayer(at.x, at.y, at.z, CLEAR_OF_EYES)) {
                continue;
            }
            level().addParticle(SorceryParticles.VIOLET_DUST, at.x, at.y, at.z, 0, 0, 0);
        }
    }

    private static Vec vec(Vec3 v) {
        return new Vec(v.x, v.y, v.z);
    }
}
