package dev.doomforge.bestiary;

import dev.doomforge.bestiary.core.Creature;
import dev.doomforge.bestiary.core.SlagShield;
import dev.doomforge.combat.CombatParticles;
import dev.doomforge.combat.core.WeaponKind;
import dev.doomforge.foe.GroundWave;
import dev.doomforge.foe.ReactsToBlows;
import dev.doomforge.foe.Stagger;
import dev.doomforge.foe.StrikeGoal;
import dev.doomforge.foe.Strikes;
import dev.doomforge.foe.WaitTurnGoal;
import dev.doomforge.foe.core.Attack;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.BlowKind;
import dev.doomforge.foe.core.BlowResult;
import dev.doomforge.foe.core.BlowShape;
import dev.doomforge.foe.core.StrikePhase;
import dev.doomforge.foe.core.WaveRing;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Slow, behind a shield that turns back whatever comes from the front. It opens after its own blow, staggered, and
 * for good once somebody falls on the shield with a plunge.
 */
public class SlagSentinel extends MurkCreature implements ReactsToBlows {
    /** The rest is also how long it stays open. */
    public static final Attack HAMMER = Attack.of(
            Blow.of("slag_hammer", 18, 24, 2.9).shape(BlowShape.cone(2.9, 70)).advance(0.3).lock(5));
    private static final Blow WAVE = Blow.of("slag_wave", 1, 0, 4).defences(true, false).factor(0.45f);
    private static final WaveRing RING = new WaveRing(4, 0.4);
    /** Where the head of the hammer meets the ground, ahead of it. */
    private static final double HEAD = 1.75;
    private static final float TURN = 5;
    /** It does not begin a blow against whoever is further to its side than this. */
    private static final double AHEAD = 35;
    private static final int SHAKEN = 10;
    private static final String BROKEN_KEY = "ShieldBroken";
    private static final EntityDataAccessor<Boolean> BROKEN =
            SynchedEntityData.defineId(SlagSentinel.class, EntityDataSerializers.BOOLEAN);

    /** The tick on which a player's blow was let through: the damage that comes with it is not asked again. */
    private int letThrough = -1;

    public SlagSentinel(EntityType<? extends SlagSentinel> type, Level level) {
        super(type, level, Creature.SLAG_SENTINEL);
    }

    static AttributeSupplier.Builder attributes() {
        return attributes(Creature.SLAG_SENTINEL).add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
                .add(Attributes.ATTACK_KNOCKBACK, 0.6).add(Attributes.STEP_HEIGHT, 1.05);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new WaitTurnGoal(this));
        goalSelector.addGoal(2, new StrikeGoal(this, 1, List.of(StrikeGoal.Option.of(HAMMER, 1, 30))) {
            @Override
            protected boolean allows(Option option, LivingEntity target) {
                return angleTo(target) <= AHEAD;
            }
        });
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, MurkCreature.class));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(BROKEN, false);
    }

    /** Its shield is gone. Both sides. */
    public boolean broken() {
        return entityData.get(BROKEN);
    }

    /** It cannot hold the shield up now. */
    public boolean open() {
        StrikePhase phase = Strikes.of(this).phase();
        return broken() || Stagger.active(this) || phase == StrikePhase.ACTIVE || phase == StrikePhase.RECOVERY;
    }

    private double angleTo(Entity other) {
        return SlagShield.angle(getYRot(), other.getX() - getX(), other.getZ() - getZ());
    }

    /** All that weight turns slowly: that is how one gets behind it. */
    @Override
    public void tick() {
        float before = getYRot();
        super.tick();
        if (!level().isClientSide && isAlive() && !isNoAi()) {
            float yaw = Mth.approachDegrees(before, getYRot(), TURN);
            setYRot(yaw);
            yBodyRot = yaw;
        }
        if (level().isClientSide && isAlive()) {
            smoke();
        }
    }

    @Override
    public float turnPerTick() {
        return TURN;
    }

    private void smoke() {
        if (random.nextInt(5) == 0) {
            Vec3 back = Vec3.directionFromRotation(0, yBodyRot).scale(-0.45);
            level().addParticle(ParticleTypes.SMOKE, getX() + back.x, getY() + 2.35, getZ() + back.z, 0, 0.04, 0);
        }
    }

    @Override
    public BlowResult onBlow(ServerPlayer attacker, BlowKind kind, WeaponKind weapon, int hit) {
        BlowResult result = SlagShield.answer(kind, angleTo(attacker), open());
        if (result != BlowResult.LANDS) {
            return result;
        }
        letThrough = tickCount;
        if (SlagShield.breaks(kind) && !broken()) {
            breakShield();
        } else if (kind == BlowKind.CRITICAL || kind == BlowKind.REPULSION) {
            Stagger.apply(this, SHAKEN);
        }
        return result;
    }

    private void breakShield() {
        entityData.set(BROKEN, true);
        Stagger.apply(this, SlagShield.BROKEN_STAGGER);
        say(SoundEvents.SHIELD_BREAK, 1.2f, 0.6f);
        say(SoundEvents.ANVIL_LAND, 0.7f, 0.6f);
        if (level() instanceof ServerLevel level) {
            Vec3 at = position().add(Vec3.directionFromRotation(0, getYRot()).scale(0.9)).add(0, 1.2, 0);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BLACKSTONE.defaultBlockState()),
                    at.x, at.y, at.z, 45, 0.4, 0.6, 0.4, 0.1);
            level.sendParticles(ParticleTypes.LAVA, at.x, at.y, at.z, 10, 0.4, 0.5, 0.4, 0);
        }
    }

    /** What is not a player's blow meets the shield too: arrows, and the blows of other creatures. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && letThrough != tickCount && meetsShield(source)) {
            say(SoundEvents.SHIELD_BLOCK, 0.9f, 0.6f);
            Vec3 at = position().add(Vec3.directionFromRotation(0, getYRot()).scale(1.1)).add(0, 1.3, 0);
            ((ServerLevel) level()).sendParticles(CombatParticles.SPARK.get(), at.x, at.y, at.z, 6, 0.1, 0.2, 0.1, 0.15);
            return false;
        }
        return super.hurt(source, amount);
    }

    private boolean meetsShield(DamageSource source) {
        Entity direct = source.getDirectEntity();
        return isAlive() && !open() && !source.is(DamageTypeTags.BYPASSES_SHIELD)
                && (direct instanceof Projectile || direct instanceof LivingEntity)
                && angleTo(direct) <= SlagShield.COVERS;
    }

    @Override
    public void onBlowImpact(Blow blow, boolean hurt) {
        if (!(level() instanceof ServerLevel level) || Stagger.active(this)) {
            return; // Turned back before it touched the ground.
        }
        Vec3 at = position().add(Vec3.directionFromRotation(0, getYRot()).scale(HEAD));
        say(SoundEvents.ANVIL_LAND, 0.6f, 0.5f);
        level.sendParticles(ParticleTypes.LAVA, at.x, at.y + 0.2, at.z, 5, 0.3, 0.1, 0.3, 0);
        LivingEntity target = getTarget();
        GroundWave.start(level, this, at, RING, one -> {
            if (one instanceof Player || one == target) {
                Strikes.harm(this, WAVE, one);
            }
        });
    }

    @Nullable
    @Override
    public SoundEvent blowSound(Blow blow) {
        return SoundEvents.PISTON_EXTEND;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean(BROKEN_KEY, broken());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(BROKEN, tag.getBoolean(BROKEN_KEY));
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.BLASTFURNACE_FIRE_CRACKLE;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.IRON_GOLEM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.IRON_GOLEM_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.IRON_GOLEM_STEP, 0.7f, 0.6f);
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.65f;
    }
}
