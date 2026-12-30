package dev.doomforge.sorcery;

import dev.doomforge.saga.ThrownAct;
import dev.doomforge.sorcery.core.BoltMath;
import dev.doomforge.sorcery.core.Box;
import dev.doomforge.sorcery.core.Vec;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import java.util.Comparator;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
import net.neoforged.neoforge.event.EventHooks;

/**
 * Something that flies straight, goes through every living thing in its way striking each one once, and ends at
 * the first wall or when it has gone its range. An aegis or a barrier may turn it back. Never saved.
 */
public abstract class PiercingShot extends Projectile {
    private double range;
    private double remainingRange;
    private int remainingLife;
    /** Whom it already struck. */
    private final IntSet struck = new IntOpenHashSet();
    /** Where the next sweep starts: the caster's eyes at first, so that nobody at arm's length is skipped. */
    private Vec3 sweptTo;
    protected final ThrownAct act = new ThrownAct();

    protected PiercingShot(EntityType<? extends PiercingShot> type, Level level) {
        super(type, level);
    }

    /**
     * Before it is added to the level.
     *
     * @param swept     where its first sweep starts
     * @param origin    where it is seen to start
     * @param direction a unit vector
     */
    protected final void aim(Vec3 swept, Vec3 origin, Vec3 direction, double speed, double range) {
        this.range = range;
        remainingRange = range;
        remainingLife = BoltMath.lifetimeTicks(range, speed);
        sweptTo = swept;
        setPos(origin);
        setDeltaMovement(direction.scale(speed));
    }

    /** Whether it touches this body on its way from one point to the other. */
    protected abstract boolean touches(Box body, Vec from, Vec to);

    /** Blocks around its path in which there may be somebody it touches. */
    protected abstract double girth();

    /** At a wall or after its whole range, on the server only. It must discard itself. {@link #stop} asks for it. */
    protected abstract void end();

    /** Client only: what it leaves behind during this tick. */
    protected abstract void trail(Vec3 motion);

    /** At the start of each tick, on both sides. */
    protected void grow() {
    }

    /** Whether it has its whole range again once turned back. If not, it only goes what it had left. */
    protected boolean returnsInFull() {
        return false;
    }

    /** Whether walls may give way to it. */
    protected boolean breaksWalls() {
        return false;
    }

    /** Makes its way, if it {@link #breaksWalls}. Server only. */
    protected void carve(ServerLevel level, Vec3 from, Vec3 to) {
    }

    @Override
    public void tick() {
        super.tick();
        grow();
        Vec3 from = position();
        Vec3 motion = getDeltaMovement();
        Vec3 to = from.add(motion);
        if (level() instanceof ServerLevel server) {
            if (breaksWalls()) {
                carve(server, from, to);
            }
            BlockHitResult wall = clip(from, to);
            boolean blocked = wall.getType() != HitResult.Type.MISS;
            if (sweep(sweptTo == null ? from : sweptTo, blocked ? wall.getLocation() : to)) {
                return; // Turned back, and goes on from there next tick, or stopped for good.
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
                end();
                return;
            }
        } else {
            BlockHitResult wall = clip(from, to);
            // The client waits at the wall for the server's word. Not when the shot may go through it.
            if (wall.getType() != HitResult.Type.MISS && !breaksWalls()) {
                to = wall.getLocation();
            }
            trail(to.subtract(from));
        }
        setPos(to);
    }

    private BlockHitResult clip(Vec3 from, Vec3 to) {
        return level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
    }

    /**
     * Hits, nearest first, everything the shot touches on its way. True if something turned it
     * away, and then it already is where that happened, or put an end to it.
     */
    private boolean sweep(Vec3 from, Vec3 to) {
        Vec start = vec(from);
        Vec end = vec(to);
        List<Entity> targets = level().getEntities(this, new AABB(from, to).inflate(girth()), this::canHitEntity);
        targets.sort(Comparator.comparingDouble(e -> from.distanceToSqr(e.position())));
        for (Entity target : targets) {
            AABB box = target.getBoundingBox();
            Box body = new Box(new Vec(box.minX, box.minY, box.minZ), new Vec(box.maxX, box.maxY, box.maxZ));
            if (struck.contains(idOf(target)) || !touches(body, start, end)) {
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
            struck.add(idOf(target));
            hitTargetOrDeflectSelf(hit);
            if (isRemoved()) {
                return true;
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
        if (returnsInFull()) {
            remainingRange = range;
            remainingLife = BoltMath.lifetimeTicks(range, getDeltaMovement().length());
        }
        setPos(at);
        sweptTo = at;
        hasImpulse = true;
    }

    static Vec3 nearestOnPath(Vec3 from, Vec3 to, Vec3 point) {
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
    protected final void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        stop();
    }

    /** Puts an end to it here. The client waits for the server's word. */
    final void stop() {
        if (!level().isClientSide) {
            end();
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        act.over(level());
    }

    private static Vec vec(Vec3 v) {
        return new Vec(v.x, v.y, v.z);
    }
}
