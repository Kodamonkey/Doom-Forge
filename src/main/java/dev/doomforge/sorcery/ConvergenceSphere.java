package dev.doomforge.sorcery;

import dev.doomforge.combat.server.Blows;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.foe.ReactsToBlows;
import dev.doomforge.foe.Stagger;
import dev.doomforge.foe.core.BlowKind;
import dev.doomforge.foe.core.BlowResult;
import dev.doomforge.saga.core.Act;
import dev.doomforge.sorcery.core.Box;
import dev.doomforge.sorcery.core.ConvergenceMath;
import dev.doomforge.sorcery.core.ConvergenceTuning;
import dev.doomforge.sorcery.core.Vec;
import dev.doomforge.sorcery.net.SpellBurstPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.event.EventHooks;

/**
 * Convergence in flight: a sphere that grows, goes through every living thing in its way, hurting each
 * one once, and ends at the first wall. Straight, with no gravity and no drag, like {@link ArcaneBolt}.
 * It is measured from its centre, which is also its position. Never saved: it lives a couple of seconds.
 */
public class ConvergenceSphere extends PiercingShot {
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
        sphere.act.begins(owner, Act.Kind.CONVERGENCE);
        sphere.entityData.set(POWER, power);
        sphere.damage = damage;
        sphere.aim(eye, origin, direction, t.speed(), t.range());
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
    protected void grow() {
        radius = radius(0);
    }

    @Override
    protected double girth() {
        return radius;
    }

    @Override
    protected boolean touches(Box body, Vec from, Vec to) {
        return body.distance(from, to) <= radius;
    }

    @Override
    protected boolean breaksWalls() {
        return ServerConfig.sorcery().convergence().breaksBlocks();
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        Entity target = result.getEntity();
        if (getOwner() instanceof ServerPlayer caster
                && Blows.ask(caster, target, BlowKind.CONVERGENCE) != BlowResult.LANDS) {
            if (target instanceof ReactsToBlows rival) {
                float share = rival.letsThrough();
                if (share > 0 && target.hurt(SorceryDamage.convergence(level(), this, caster), damage * share)) {
                    act.reaches(caster, target);
                }
                if (rival.undoes(BlowKind.CONVERGENCE)) {
                    stop();
                }
            }
            return;
        }
        // Whoever is helpless stays there for the blow that comes behind.
        boolean stays = ServerConfig.newCore() && target instanceof LivingEntity living && Stagger.active(living);
        Vec3 motion = target.getDeltaMovement();
        if (!target.hurt(SorceryDamage.convergence(level(), this, getOwner()), damage)) {
            return; // Dodged, blocked or not to be hurt: it goes by without a trace.
        }
        act.reaches(getOwner(), target);
        Vec3 direction = getDeltaMovement().normalize();
        if (stays) {
            target.setDeltaMovement(motion); // Any damage pushes a little by itself.
            target.hurtMarked = true;
        } else if (target instanceof LivingEntity living) {
            living.knockback(MIN_SHOVE + (MAX_SHOVE - MIN_SHOVE) * power(), -direction.x, -direction.z);
            living.hurtMarked = true;
        }
        Vec3 at = target.getBoundingBox().getCenter();
        SpellBurstPayload.send(this, SpellBurstPayload.Kind.PIERCE, at, direction, radius);
        level().playSound(null, at.x, at.y, at.z, SorcerySounds.CONVERGENCE_PIERCE, getSoundSource(),
                SorcerySounds.CONVERGENCE_PIERCE_VOLUME, SorcerySounds.CONVERGENCE_PIERCE_PITCH);
    }

    /** It falls into itself and bursts, hurting nobody. */
    @Override
    protected void end() {
        SpellBurstPayload.send(this, SpellBurstPayload.Kind.COLLAPSE, position(), getDeltaMovement().normalize(), radius);
        level().playSound(null, getX(), getY(), getZ(), SorcerySounds.CONVERGENCE_COLLAPSE, getSoundSource(),
                SorcerySounds.CONVERGENCE_COLLAPSE_VOLUME, SorcerySounds.CONVERGENCE_COLLAPSE_PITCH);
        discard();
    }

    /** Removes the breakable blocks around this tick's path, as far as the owner could break them by hand. */
    @Override
    protected void carve(ServerLevel level, Vec3 from, Vec3 to) {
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
    @Override
    protected void trail(Vec3 motion) {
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
}
