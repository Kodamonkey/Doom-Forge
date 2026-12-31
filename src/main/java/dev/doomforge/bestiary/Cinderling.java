package dev.doomforge.bestiary;

import dev.doomforge.DoomForge;
import dev.doomforge.bestiary.core.CinderFuse;
import dev.doomforge.bestiary.core.Creature;
import dev.doomforge.bestiary.core.MurkBlows;
import dev.doomforge.foe.DiesQuietly;
import dev.doomforge.foe.StrikeGoal;
import dev.doomforge.foe.WaitTurnGoal;
import dev.doomforge.foe.core.Attack;
import dev.doomforge.foe.core.Blow;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Hunts in packs and jumps at its prey. Once dead it turns red hot and bursts, its own kind included. */
public class Cinderling extends MurkCreature implements DiesQuietly {
    public static final Attack LEAP = MurkBlows.CINDERLING.rows().getFirst().attack();
    public static final ResourceKey<DamageType> BURST = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "cinder_burst"));
    private static final double PACK = 16;
    private static final int RING_POINTS = 14;
    private static final String OWED_KEY = "OwesLoot";
    private static final String QUIET_KEY = "DiesQuietly";

    /** What it dropped is not given until it bursts. */
    private boolean owesLoot;
    @Nullable
    private DamageSource killedBy;
    /** It does not burst. */
    private boolean quiet;

    public Cinderling(EntityType<? extends Cinderling> type, Level level) {
        super(type, level, Creature.CINDERLING);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new WaitTurnGoal(this));
        goalSelector.addGoal(2, new StrikeGoal(this, 1, MurkBlows.CINDERLING));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.6));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, Cinderling.class).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /** What one sees, the pack knows. */
    @Override
    public void setTarget(@Nullable LivingEntity target) {
        boolean finds = target != null && getTarget() == null;
        super.setTarget(target);
        if (finds && getTarget() == target && level() instanceof ServerLevel level) {
            say(SoundEvents.WOLF_GROWL, 0.9f, 1.5f);
            for (Cinderling other : level.getEntitiesOfClass(Cinderling.class, getBoundingBox().inflate(PACK, 6, PACK),
                    c -> c != this && c.isAlive() && c.getTarget() == null)) {
                other.setTarget(target);
            }
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide) {
            return;
        }
        if (deathTime > 0 && !quietly()) {
            level().addParticle(ParticleTypes.SMOKE, getRandomX(0.5), getRandomY(), getRandomZ(0.5), 0, 0.04, 0);
            if (deathTime % 2 == 0) {
                level().addParticle(ParticleTypes.SMALL_FLAME, getRandomX(0.6), getRandomY(), getRandomZ(0.6), 0, 0.05, 0);
            }
        } else if (deathTime == 0 && random.nextInt(9) == 0) {
            level().addParticle(random.nextInt(4) == 0 ? ParticleTypes.SMALL_FLAME : ParticleTypes.SMOKE,
                    getRandomX(0.4), getY(0.8), getRandomZ(0.4), 0, 0.02, 0);
        }
    }

    @Override
    public void dieQuietly(boolean quietly) {
        quiet = quietly;
    }

    /** On either side: whoever dies so makes no sound, and that is what the client is told. */
    public boolean quietly() {
        return quiet || level().isClientSide && isSilent();
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!quietly() && isDeadOrDying() && !level().isClientSide) {
            say(SoundEvents.CREEPER_PRIMED, 0.8f, 1.7f);
        }
    }

    @Override
    protected void dropAllDeathLoot(ServerLevel level, DamageSource source) {
        if (quiet) {
            super.dropAllDeathLoot(level, source);
            return;
        }
        owesLoot = true;
        killedBy = source;
    }

    @Override
    protected void tickDeath() {
        if (quietly()) {
            super.tickDeath();
            return;
        }
        deathTime++;
        if (!(level() instanceof ServerLevel level) || isRemoved()) {
            return;
        }
        if (CinderFuse.bursts(deathTime)) {
            burst(level);
            remove(RemovalReason.KILLED);
        } else if (deathTime % 3 == 1) {
            edge(level);
        }
    }

    /** How far the burst will reach, drawn on the ground. */
    private void edge(ServerLevel level) {
        for (int i = 0; i < RING_POINTS; i++) {
            double angle = 2 * Math.PI * (i + deathTime * 0.13) / RING_POINTS;
            level.sendParticles(ParticleTypes.SMALL_FLAME, getX() + Math.cos(angle) * CinderFuse.RADIUS, getY() + 0.1,
                    getZ() + Math.sin(angle) * CinderFuse.RADIUS, 1, 0, 0, 0, 0);
        }
    }

    private void burst(ServerLevel level) {
        Vec3 middle = position().add(0, 0.4, 0);
        level.sendParticles(ParticleTypes.EXPLOSION, middle.x, middle.y, middle.z, 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.FLAME, middle.x, middle.y, middle.z, 26, 0.35, 0.25, 0.35, 0.09);
        level.sendParticles(ParticleTypes.LAVA, middle.x, middle.y, middle.z, 6, 0.3, 0.2, 0.3, 0);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, middle.x, middle.y, middle.z, 8, 0.5, 0.3, 0.5, 0.02);
        level.playSound(null, middle.x, middle.y, middle.z, SoundEvents.GENERIC_EXPLODE.value(), getSoundSource(), 0.8f, 1.6f);
        level.playSound(null, middle.x, middle.y, middle.z, SoundEvents.FIRECHARGE_USE, getSoundSource(), 0.8f, 0.8f);
        LivingEntity killer = getKillCredit();
        double wide = CinderFuse.RADIUS + 1;
        for (LivingEntity one : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(wide),
                e -> e != this && e.isAlive() && !e.isSpectator())) {
            if (CinderFuse.catches(Math.hypot(one.getX() - getX(), one.getZ() - getZ()), one.getBbWidth() / 2,
                    one.getY() - getY(), one.getBbHeight()) && open(level, middle, one)) {
                // Whoever made it burst among the others gets the credit. It has no body behind it: its own is gone.
                Entity by = one instanceof Player || killer == null ? this : killer;
                one.hurt(new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                        .getHolderOrThrow(BURST), null, by, middle), CinderFuse.DAMAGE);
            }
        }
        if (owesLoot) {
            owesLoot = false;
            super.dropAllDeathLoot(level, killedBy != null ? killedBy : damageSources().generic());
        }
    }

    private boolean open(ServerLevel level, Vec3 from, LivingEntity to) {
        return level.clip(new ClipContext(from, to.getBoundingBox().getCenter(), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean(OWED_KEY, owesLoot);
        tag.putBoolean(QUIET_KEY, quiet);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        owesLoot = tag.getBoolean(OWED_KEY);
        quiet = tag.getBoolean(QUIET_KEY);
    }

    @Nullable
    @Override
    public SoundEvent blowSound(Blow blow) {
        return SoundEvents.FOX_SCREECH;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return getTarget() != null ? SoundEvents.WOLF_GROWL : SoundEvents.FIRE_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.FOX_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.FOX_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.BASALT_STEP, 0.12f, 1.5f);
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.75f;
    }
}
