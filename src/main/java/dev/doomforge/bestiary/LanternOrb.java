package dev.doomforge.bestiary;

import dev.doomforge.combat.server.Blows;
import dev.doomforge.foe.Stagger;
import dev.doomforge.foe.Strikes;
import dev.doomforge.foe.core.BlowKind;
import dev.doomforge.foe.core.BlowResult;
import dev.doomforge.sorcery.SorceryDamage;
import dev.doomforge.sorcery.SorceryParticles;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

/**
 * A slow orb of the lantern wraith. It flies straight, and goes out with its wraith. The aegis sends it back to
 * whoever shot it, faster, and then it is the player's.
 */
public class LanternOrb extends Projectile {
    static final double RETURN_SPEED = 0.95;
    static final float RETURN_DAMAGE = 6;
    private static final int LIFE = 70;
    private static final String LIFE_KEY = "Life";
    private static final String RETURNED_KEY = "Returned";
    private static final EntityDataAccessor<Boolean> RETURNED =
            SynchedEntityData.defineId(LanternOrb.class, EntityDataSerializers.BOOLEAN);

    private int life = LIFE;
    /** Whoever shot it, before a deflection hands it to a player. */
    @Nullable
    private Entity shooter;

    public LanternOrb(EntityType<? extends LanternOrb> type, Level level) {
        super(type, level);
    }

    static LanternOrb create(LanternWraith wraith, Vec3 from, Vec3 velocity) {
        LanternOrb orb = new LanternOrb(BestiaryEntities.LANTERN_ORB.get(), wraith.level());
        orb.setOwner(wraith);
        orb.shooter = wraith;
        orb.setPos(from.x, from.y - orb.getBbHeight() / 2, from.z);
        orb.setDeltaMovement(velocity);
        return orb;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(RETURNED, false);
    }

    public boolean returned() {
        return entityData.get(RETURNED);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && (--life <= 0 || lost())) {
            fade();
            return;
        }
        HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
        if (hit.getType() != HitResult.Type.MISS && !EventHooks.onProjectileImpact(this, hit)) {
            hitTargetOrDeflectSelf(hit);
        }
        if (isRemoved()) {
            return;
        }
        Vec3 motion = getDeltaMovement(); // Read after the impact: the aegis may have changed it.
        setPos(getX() + motion.x, getY() + motion.y, getZ() + motion.z);
        if (level().isClientSide && tickCount % 2 == 0) {
            level().addParticle(returned() ? SorceryParticles.ARCANE_DUST_SMALL : ParticleTypes.SMALL_FLAME,
                    getX(), getY() + getBbHeight() / 2, getZ(), 0, 0, 0);
        }
    }

    /** Its wraith is dead or staggered. */
    private boolean lost() {
        return !returned() && (!(getOwner() instanceof LivingEntity owner) || !owner.isAlive() || Stagger.active(owner));
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        if (!(target instanceof LivingEntity) || target == getOwner() || !super.canHitEntity(target)) {
            return false;
        }
        return returned() ? !(target instanceof Player)
                : target instanceof Player || getOwner() instanceof Mob by && by.getTarget() == target;
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (level().isClientSide || !(result.getEntity() instanceof LivingEntity target)) {
            return;
        }
        if (getOwner() instanceof Mob by) {
            Strikes.harm(by, LanternWraith.ORBS.blows().getFirst(), target);
        } else if (!(getOwner() instanceof ServerPlayer player)
                || Blows.ask(player, target, BlowKind.BOLT) == BlowResult.LANDS) {
            target.hurt(SorceryDamage.bolt(level(), this, getOwner()), RETURN_DAMAGE);
        }
        fade();
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (!level().isClientSide) {
            fade();
        }
    }

    @Override
    protected void onDeflection(@Nullable Entity by, boolean byPlayer) {
        super.onDeflection(by, byPlayer);
        if (!(getOwner() instanceof Player)) {
            return;
        }
        entityData.set(RETURNED, true);
        life = LIFE;
        Vec3 to = shooter instanceof LivingEntity s && s.isAlive() && s instanceof Enemy
                ? s.getBoundingBox().getCenter().subtract(position()) : getDeltaMovement();
        if (to.lengthSqr() > 1.0E-6) {
            setDeltaMovement(to.normalize().scale(RETURN_SPEED));
        }
        hasImpulse = true;
    }

    private void fade() {
        if (level() instanceof ServerLevel level) {
            level.sendParticles(returned() ? SorceryParticles.ARCANE_DUST : ParticleTypes.SMALL_FLAME, getX(),
                    getY() + getBbHeight() / 2, getZ(), 10, 0.12, 0.12, 0.12, 0.04);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_BREAK, getSoundSource(), 0.8f, 1.5f);
        }
        discard();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt(LIFE_KEY, life);
        tag.putBoolean(RETURNED_KEY, returned());
    }

    /** Without a life of its own it goes out on its next tick. */
    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        life = Math.min(LIFE, tag.getInt(LIFE_KEY));
        entityData.set(RETURNED, tag.getBoolean(RETURNED_KEY));
    }
}
