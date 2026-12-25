package dev.doomforge.bestiary;

import dev.doomforge.bestiary.core.Creature;
import dev.doomforge.bestiary.core.Tether;
import dev.doomforge.bestiary.core.Volley;
import dev.doomforge.foe.Stagger;
import dev.doomforge.foe.Strikes;
import dev.doomforge.foe.core.Attack;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.BlowPower;
import dev.doomforge.foe.core.BlowShape;
import dev.doomforge.foe.core.Lunge;
import dev.doomforge.foe.core.StrikePhase;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

/**
 * Floats out of reach, protects another creature with a thread of light and shoots three slow orbs. Shooting tires
 * it: then it sinks to the ground.
 */
public class LanternWraith extends MurkCreature {
    public static final Attack ORBS = Attack.of(new Blow("wraith_orbs", 16, Volley.TICKS, Volley.TIRED, 0,
            BlowShape.none(), 0, Lunge.NONE, BlowPower.MAGIC, false, false, false, Blow.OWN_DAMAGE, 1));
    private static final double ORB_SPEED = 0.36;
    private static final int LOOKS_EVERY = 10;
    /** Of the effect; renewed well before it ends. */
    private static final int THREAD_TICKS = 25;
    /** Resistance takes 20 % for each level: the second one is {@link Tether#SHARE}. */
    private static final int THREAD_LEVEL = 1;
    private static final EntityDataAccessor<Integer> ALLY =
            SynchedEntityData.defineId(LanternWraith.class, EntityDataSerializers.INT);

    public LanternWraith(EntityType<? extends LanternWraith> type, Level level) {
        super(type, level, Creature.LANTERN_WRAITH);
        moveControl = new HoverControl(this);
        setNoGravity(true);
    }

    static AttributeSupplier.Builder attributes() {
        return attributes(Creature.LANTERN_WRAITH).add(Attributes.FLYING_SPEED, Creature.LANTERN_WRAITH.speed());
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
        navigation.setCanOpenDoors(false);
        navigation.setCanFloat(true);
        return navigation;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(2, new WraithGoal(this));
        goalSelector.addGoal(6, new WaterAvoidingRandomFlyingGoal(this, 0.5));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, MurkCreature.class));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ALLY, Tether.NOBODY);
    }

    /** Whom its thread protects now, or null. Both sides. */
    @Nullable
    public LivingEntity ally() {
        int id = entityData.get(ALLY);
        return id != Tether.NOBODY && level().getEntity(id) instanceof LivingEntity ally && ally.isAlive() ? ally : null;
    }

    /** It has no strength left to float. */
    boolean tired() {
        return Stagger.active(this) || Strikes.of(this).phase() == StrikePhase.RECOVERY;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (tickCount % LOOKS_EVERY == getId() % LOOKS_EVERY) {
            tie(getTarget() == null || Stagger.active(this) ? Tether.NOBODY : Tether.choose(entityData.get(ALLY), allies()));
        }
    }

    private List<Tether.Ally> allies() {
        List<Tether.Ally> out = new ArrayList<>();
        List<Mob> near = level().getEntitiesOfClass(Mob.class, getBoundingBox().inflate(Tether.SNAPS),
                m -> m != this && m instanceof Enemy && m.isAlive());
        for (Mob one : near) {
            if (one instanceof LanternWraith || one.getType().is(Tags.EntityTypes.BOSSES) || !hasLineOfSight(one)) {
                continue;
            }
            boolean tied = false;
            for (Mob other : near) {
                tied |= other instanceof LanternWraith wraith && wraith.entityData.get(ALLY) == one.getId();
            }
            out.add(new Tether.Ally(one.getId(), distanceTo(one), one.getMaxHealth() + one.getArmorValue(),
                    one.getTarget() == getTarget(), tied));
        }
        return out;
    }

    private void tie(int id) {
        int before = entityData.get(ALLY);
        if (before != id) {
            untie();
            entityData.set(ALLY, id);
            if (id != Tether.NOBODY) {
                say(SoundEvents.AMETHYST_BLOCK_CHIME, 1.4f, 0.7f);
            }
        }
        LivingEntity ally = ally();
        if (ally != null) {
            ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, THREAD_TICKS, THREAD_LEVEL, true, false, false), this);
        }
    }

    private void untie() {
        LivingEntity ally = ally();
        entityData.set(ALLY, Tether.NOBODY);
        MobEffectInstance thread = ally == null ? null : ally.getEffect(MobEffects.DAMAGE_RESISTANCE);
        if (thread != null && thread.isAmbient() && thread.getAmplifier() == THREAD_LEVEL
                && thread.getDuration() <= THREAD_TICKS) {
            ally.removeEffect(MobEffects.DAMAGE_RESISTANCE);
        }
    }

    @Override
    public int onStagger(int ticks) {
        untie();
        return ticks;
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide) {
            untie();
        }
        super.remove(reason);
    }

    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide) {
            untie();
        }
        super.die(source);
    }

    @Override
    public void onBlowTick(Blow blow, int elapsed) {
        LivingEntity target = Strikes.of(this).target();
        if (target != null && Volley.shoots(elapsed - blow.windup())) {
            Vec3 from = lantern();
            Vec3 to = target.position().add(0, target.getBbHeight() * 0.6, 0).subtract(from);
            level().addFreshEntity(LanternOrb.create(this, from, to.normalize().scale(ORB_SPEED)));
            say(SoundEvents.ILLUSIONER_CAST_SPELL, 0.9f, 1.4f);
        }
    }

    /** Where its light hangs. */
    public Vec3 lantern() {
        return position().add(new Vec3(-0.35, 1.45, 0.95).yRot(-yBodyRot * ((float) Math.PI / 180)));
    }

    /** It is moved only by {@link HoverControl} and by what pushes it. */
    @Override
    public void travel(Vec3 input) {
        if (isControlledByLocalInstance()) {
            if (isDeadOrDying()) {
                push(0, -0.05, 0);
            }
            move(MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(isInWater() ? 0.7 : 0.88));
        }
        calculateEntityAnimation(false);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide && isAlive() && random.nextInt(4) == 0) {
            Vec3 at = lantern();
            level().addParticle(ParticleTypes.SMALL_FLAME, at.x + (random.nextFloat() - 0.5) * 0.3, at.y - 0.1,
                    at.z + (random.nextFloat() - 0.5) * 0.3, 0, 0.01, 0);
        }
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    @Nullable
    @Override
    public SoundEvent blowSound(Blow blow) {
        return SoundEvents.BEACON_POWER_SELECT;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.VEX_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.VEX_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.VEX_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.55f;
    }

    /** Nobody bumps into a robe that floats by. */
    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void push(Entity other) {
    }
}
