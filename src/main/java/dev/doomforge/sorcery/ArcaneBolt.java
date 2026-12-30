package dev.doomforge.sorcery;

import dev.doomforge.combat.server.Blows;
import dev.doomforge.foe.core.BlowKind;
import dev.doomforge.foe.core.BlowResult;
import dev.doomforge.ruin.Fires;
import dev.doomforge.saga.ThrownAct;
import dev.doomforge.saga.core.Act;
import dev.doomforge.sorcery.core.BoltMath;
import dev.doomforge.sorcery.core.Vec;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
import net.neoforged.neoforge.event.EventHooks;

/**
 * The arcane bolt: a straight projectile with no gravity and no drag. It hits the first living thing
 * or block on its path, never breaks blocks, and vanishes after its range (or, whatever its speed, after
 * the time that range needs plus a second). Damage and discarding
 * happen on the server only; the client draws the trail. It has no model: its renderer draws nothing.
 *
 * <p>The tick follows {@code ThrowableProjectile}: the motion is read after the impact event, so a
 * listener that cancels the impact and changes the velocity (the aegis, Task 6) deflects it at once.
 */
public class ArcaneBolt extends Projectile {
    private static final String DAMAGE_KEY = "Damage";
    private static final String RANGE_KEY = "RemainingRange";
    private static final String LIFE_KEY = "RemainingLife";
    private static final String CHARGED_KEY = "Charged";
    private static final Vec3 UP = new Vec3(0, 1, 0);
    /** Dust points per tick, spread along the tick's path so a fast bolt leaves no gaps. */
    private static final int TRAIL_POINTS = 4;

    private float damage;
    /** Thrown with a full charge: whoever guards against it feels it more. Server only. */
    private boolean charged;
    private final ThrownAct act = new ThrownAct();
    /** Blocks left to fly; server only (the client never discards the bolt on its own). */
    private double remainingRange;
    /**
     * Ticks left before the bolt is discarded whatever its range says; server only, saved with it. A
     * slow bolt spends its range slowly, so this keeps it from lingering (and piling up in saves).
     */
    private int remainingLife;

    public ArcaneBolt(EntityType<? extends ArcaneBolt> type, Level level) {
        super(type, level);
    }

    /** A bolt ready to add to the level. {@code origin} is its starting point, {@code velocity} in blocks per tick. */
    public static ArcaneBolt create(Level level, LivingEntity owner, Vec origin, Vec velocity, float damage,
            double range) {
        ArcaneBolt bolt = new ArcaneBolt(SorceryEntities.ARCANE_BOLT.get(), level);
        bolt.setOwner(owner);
        bolt.act.begins(owner, Act.Kind.BOLT);
        bolt.setPos(origin.x(), origin.y(), origin.z());
        bolt.setDeltaMovement(velocity.x(), velocity.y(), velocity.z());
        bolt.damage = sanitizeDamage(damage);
        bolt.remainingRange = sanitizeRange(range);
        bolt.remainingLife = BoltMath.lifetimeTicks(bolt.remainingRange, velocity.length());
        return bolt;
    }

    public void setCharged(boolean charged) {
        this.charged = charged;
    }

    /**
     * Where a bolt leaves the hand that casts it: 0.5 blocks ahead of the eyes along {@code forward}
     * (a unit vector), 0.15 to that hand's side and 0.15 down. Shared by the server's cast and the
     * client's charge circle.
     */
    public static Vec3 handPosition(LivingEntity caster, Vec3 forward) {
        Vec3 right = forward.cross(UP);
        if (right.lengthSqr() < 1.0E-6) {
            // Looking straight up or down: take the right side from the head's yaw.
            float yaw = caster.getYHeadRot() * Mth.DEG_TO_RAD;
            right = new Vec3(-Mth.cos(yaw), 0, -Mth.sin(yaw));
        } else {
            right = right.normalize();
        }
        double side = caster instanceof Player player && SpellClips.leftHand(player) ? -0.15 : 0.15;
        return caster.getEyePosition().add(forward.scale(0.5)).add(right.scale(side)).add(0, -0.15, 0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    public void tick() {
        super.tick();
        HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
        if (hit.getType() != HitResult.Type.MISS && !EventHooks.onProjectileImpact(this, hit)) {
            hitTargetOrDeflectSelf(hit);
        }
        if (isRemoved()) {
            return;
        }
        checkInsideBlocks();
        // Read after the impact event on purpose: a deflection changes the velocity this same tick.
        Vec3 motion = getDeltaMovement();
        if (level().isClientSide) {
            spawnTrail(motion);
        }
        setPos(getX() + motion.x, getY() + motion.y, getZ() + motion.z);
        if (!level().isClientSide) {
            remainingRange -= motion.length();
            remainingLife--;
            if (remainingRange <= 0 || remainingLife <= 0) {
                discard();
            }
        }
    }

    /**
     * Server only: hits {@code hit} now, through the same path as a hit found while flying (the impact
     * event, so the aegis can still deflect it, then damage or deflection). Used for a target so close
     * that the bolt's own first move would start inside it and miss.
     */
    public void strikeNow(EntityHitResult hit) {
        if (level().isClientSide || isRemoved()) {
            return;
        }
        if (!EventHooks.onProjectileImpact(this, hit)) {
            hitTargetOrDeflectSelf(hit);
        }
    }

    /** Whether this bolt may hit {@code target}; the same test its flight uses. */
    public boolean mayHit(Entity target) {
        return canHitEntity(target);
    }

    /**
     * Living things only, plus the parts of a multi-part living thing (the ender dragon's body is not
     * pickable; its parts are, and hurting a part hurts the dragon). The vanilla check keeps the bolt
     * off its owner (and the owner's mount) until it has left them, which covers a point-blank first
     * tick; {@code ownedBy} keeps it off its owner for good, even after a deflection hands it to
     * someone else and back.
     */
    @Override
    protected boolean canHitEntity(Entity target) {
        boolean living = target instanceof LivingEntity
                || target instanceof PartEntity<?> part && part.getParent() instanceof LivingEntity parent
                        && !ownedBy(parent);
        return living && super.canHitEntity(target) && !ownedBy(target) && !SorceryDamage.spares(getOwner(), target);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (level().isClientSide) {
            return;
        }
        Entity target = result.getEntity();
        if (getOwner() instanceof ServerPlayer caster ? Blows.ask(caster, target,
                charged ? BlowKind.CHARGED_BOLT : BlowKind.BOLT) == BlowResult.LANDS : !SorceryDamage.justStruck(getOwner(), target)) {
            if (target.hurt(SorceryDamage.bolt(level(), this, getOwner()), damage)) {
                act.reaches(getOwner(), target);
            }
        }
        Vec3 from = position();
        // From inside the box (a point-blank strike) clipping finds nothing: use where the hit was found.
        Vec3 at = target.getBoundingBox().inflate(0.3).clip(from, from.add(getDeltaMovement()))
                .orElse(result.getLocation());
        impact(at, target);
    }

    /** Vanilla block reactions still run (targets, bells); a bolt may not break blocks. */
    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (!level().isClientSide) {
            if (getOwner() instanceof ServerPlayer caster && caster.level() == level()) {
                Fires.struck(caster, result.getBlockPos());
            }
            impact(result.getLocation(), null);
        }
    }

    /**
     * Server only: a green burst and a sound where the bolt struck, then it is gone.
     *
     * @param struck whoever it struck, who may have it right before the eyes: theirs never looks wide, and does not hide the rest
     */
    private void impact(Vec3 at, @Nullable Entity struck) {
        if (level() instanceof ServerLevel server) {
            for (ServerPlayer player : server.players()) {
                server.sendParticles(player, player == struck ? SorceryParticles.AEGIS_SPARK.get() : SorceryParticles.ARCANE_DUST,
                        false, at.x, at.y, at.z, 12, 0.2, 0.2, 0.2, 0);
            }
            server.sendParticles(ParticleTypes.ENCHANT, at.x, at.y, at.z, 10, 0.1, 0.1, 0.1, 0.6);
            server.playSound(null, at.x, at.y, at.z, SorcerySounds.BOLT_IMPACT, getSoundSource(),
                    SorcerySounds.BOLT_IMPACT_VOLUME, SorcerySounds.BOLT_IMPACT_PITCH);
        }
        discard();
    }

    /** Client only: green dust along this tick's path and a few enchanting glyphs. */
    private void spawnTrail(Vec3 motion) {
        Level level = level();
        // One's own leaves from the hand and is seen from behind, as always. Sent back by an aegis it is somebody else's,
        // but only the server knows.
        ParticleOptions dust = getOwner() instanceof Player caster && caster.isLocalPlayer() && leaves(caster, motion)
                ? SorceryParticles.ARCANE_DUST_SMALL : SorceryParticles.BOLT_MOTE.get();
        for (int i = 0; i < TRAIL_POINTS; i++) {
            double f = (double) i / TRAIL_POINTS;
            level.addParticle(dust,
                    getX() + motion.x * f, getY() + motion.y * f, getZ() + motion.z * f, 0, 0, 0);
        }
        if (random.nextInt(2) == 0) {
            level.addParticle(ParticleTypes.ENCHANT, getX(), getY(), getZ(),
                    random.nextGaussian() * 0.3, random.nextGaussian() * 0.3, random.nextGaussian() * 0.3);
        }
    }

    private boolean leaves(Player caster, Vec3 motion) {
        Vec3 eyes = caster.getEyePosition();
        return BoltMath.leaves(new Vec(eyes.x, eyes.y, eyes.z), new Vec(getX(), getY(), getZ()), new Vec(motion.x, motion.y, motion.z));
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        act.over(level());
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat(DAMAGE_KEY, damage);
        tag.putBoolean(CHARGED_KEY, charged);
        tag.putDouble(RANGE_KEY, remainingRange);
        tag.putInt(LIFE_KEY, remainingLife);
    }

    /** Missing or bad values read as 0: a harmless bolt that vanishes on its next server tick. */
    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        damage = sanitizeDamage(tag.getFloat(DAMAGE_KEY));
        charged = tag.getBoolean(CHARGED_KEY);
        remainingRange = sanitizeRange(tag.getDouble(RANGE_KEY));
        remainingLife = tag.getInt(LIFE_KEY);
    }

    private static float sanitizeDamage(float value) {
        return Float.isFinite(value) ? Math.max(0F, value) : 0F;
    }

    private static double sanitizeRange(double value) {
        return Double.isFinite(value) ? Math.max(0.0, value) : 0.0;
    }
}
