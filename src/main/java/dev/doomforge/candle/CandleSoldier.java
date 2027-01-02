package dev.doomforge.candle;

import dev.doomforge.candle.core.Soldier;
import dev.doomforge.config.CandleConfig;
import dev.doomforge.foe.Alertness;
import dev.doomforge.foe.HasSenses;
import dev.doomforge.foe.MakesBlows;
import dev.doomforge.rival.core.PoseTrack;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

/** People who follow the candle: what the three share. Their weapons are part of their bodies. */
public abstract class CandleSoldier extends Monster implements MakesBlows, HasSenses {
    /** Whoever uses the Ember calls the ones that are so near. */
    private static final double EMBER_SEEN_FROM = 24;
    private static final double EMBER_SUSPICION = 60;

    /** What the client remembers of how it was moving. Nothing uses it on a server. */
    public final PoseTrack body = new PoseTrack();
    private final Soldier soldier;
    private boolean inCamp;

    protected CandleSoldier(EntityType<? extends CandleSoldier> type, Level level, Soldier soldier) {
        super(type, level);
        this.soldier = soldier;
        xpReward = soldier.experience();
    }

    static AttributeSupplier.Builder attributes(Soldier who) {
        return createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, who.health())
                .add(Attributes.ARMOR, who.armor())
                .add(Attributes.ATTACK_DAMAGE, who.damage())
                .add(Attributes.MOVEMENT_SPEED, who.speed())
                .add(Attributes.FOLLOW_RANGE, 28);
    }

    /** The Ember shines: every one of them that is near suspects that there is somebody there, and goes to look. */
    public static void emberUsed(ServerPlayer player) {
        for (CandleSoldier one : player.level().getEntitiesOfClass(CandleSoldier.class, player.getBoundingBox().inflate(EMBER_SEEN_FROM),
                one -> one.isAlive() && one.distanceTo(player) <= EMBER_SEEN_FROM)) {
            Alertness.suspect(one, player, EMBER_SUSPICION);
        }
    }

    public final Soldier soldier() {
        return soldier;
    }

    /**
     * It holds a place from now on, and has its own round there. Its camp remembers it, and gives it another body whenever
     * somebody is near: this one is not saved with the land.
     */
    public final void join(Goal round) {
        inCamp = true;
        setPersistenceRequired();
        goalSelector.removeAllGoals(goal -> goal instanceof RandomStrollGoal || goal instanceof RandomLookAroundGoal);
        goalSelector.addGoal(5, round);
    }

    @Override
    public final boolean inCamp() {
        return inCamp;
    }

    @Override
    public boolean shouldBeSaved() {
        return !inCamp && super.shouldBeSaved();
    }

    /** Nor with the boat that somebody has put it in. */
    @Override
    public boolean saveAsPassenger(CompoundTag tag) {
        return !inCamp && super.saveAsPassenger(tag);
    }

    /** What comes out on the other side is another body, of which no camp knows. */
    @Override
    public boolean canUsePortal(boolean withPassengers) {
        return !inCamp && super.canUsePortal(withPassengers);
    }

    /** What they all do when there is nobody to fight. */
    protected final void livesQuietly() {
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, CandleSoldier.class));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
            @Nullable SpawnGroupData group) {
        SpawnGroupData out = super.finalizeSpawn(level, difficulty, reason, group);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(CandleConfig.health(soldier));
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(CandleConfig.damage(soldier));
        setHealth(getMaxHealth());
        return out;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            Vec3 ahead = Vec3.directionFromRotation(0, yBodyRot);
            double x = getX() - xo;
            double z = getZ() - zo;
            body.motion.tick(x * ahead.x + z * ahead.z, x * ahead.z - z * ahead.x, getY() - yo, onGround(), false);
        }
    }

    /** They walk in the light as they do in the dark. */
    @Override
    public float getWalkTargetValue(BlockPos pos, LevelReader level) {
        return 0;
    }

    /** Its flame goes out with it. */
    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (dead && level() instanceof ServerLevel level) {
            say(SoundEvents.CANDLE_EXTINGUISH, 1.6f, 0.8f);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY(1.1), getZ(), 5, 0.06, 0.1, 0.06, 0.01);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.CANDLE_AMBIENT;
    }

    protected final void say(SoundEvent sound, float volume, float pitch) {
        level().playSound(null, this, sound, getSoundSource(), volume, pitch + (random.nextFloat() - 0.5f) * 0.1f);
    }
}
