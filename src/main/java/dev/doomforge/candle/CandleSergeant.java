package dev.doomforge.candle;

import dev.doomforge.candle.core.CandleBlows;
import dev.doomforge.candle.core.SergeantMind;
import dev.doomforge.candle.core.Soldier;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.core.WeaponKind;
import dev.doomforge.config.CandleConfig;
import dev.doomforge.foe.FaceOffGoal;
import dev.doomforge.foe.FacesOff;
import dev.doomforge.foe.Opponents;
import dev.doomforge.foe.ReactsToBlows;
import dev.doomforge.foe.Stagger;
import dev.doomforge.foe.StrikeGoal;
import dev.doomforge.foe.Strikes;
import dev.doomforge.foe.Turns;
import dev.doomforge.foe.WaitTurnGoal;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.BlowKind;
import dev.doomforge.foe.core.BlowResult;
import dev.doomforge.foe.core.FaceOff;
import dev.doomforge.foe.core.StrikePhase;
import dev.doomforge.rival.Rival;
import dev.doomforge.rival.core.Posture;
import dev.doomforge.rival.core.PostureTuning;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.level.Level;

/** It commands: a staff that asks for two answers, a thrust, one call for help, and an arrow for whoever climbs. */
public class CandleSergeant extends CandleSoldier implements FacesOff, ReactsToBlows {
    private static final PostureTuning POSTURE = PostureTuning.defaults().withMax(Soldier.POSTURE);
    private static final int COMMANDS_FROM = 24;
    private static final String RUNG_KEY = "BellRung";
    private static final EntityDataAccessor<Float> LEFT = SynchedEntityData.defineId(CandleSergeant.class, EntityDataSerializers.FLOAT);
    private static BellAnswer answer = BellAnswer.OUT_OF_THE_DARK;

    private final SergeantMind mind = new SergeantMind();
    private final Posture posture = new Posture(POSTURE);
    private FaceOffGoal faceOff;
    private long foughtSince = -1;
    @Nullable
    private String doing;

    public CandleSergeant(EntityType<? extends CandleSergeant> type, Level level) {
        super(type, level, Soldier.SERGEANT);
    }

    static AttributeSupplier.Builder attributes() {
        return attributes(Soldier.SERGEANT).add(Attributes.KNOCKBACK_RESISTANCE, 0.4);
    }

    /** Who comes from now on when any of them rings. For whoever builds their camps. */
    public static void answerBells(BellAnswer with) {
        answer = with;
    }

    @Override
    protected void registerGoals() {
        faceOff = new FaceOffGoal(this);
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, faceOff);
        goalSelector.addGoal(2, new WaitTurnGoal(this));
        goalSelector.addGoal(3, new StrikeGoal(this, 1, CandleBlows.SERGEANT));
        livesQuietly();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(LEFT, 1f);
    }

    /** From 0 to 1. Both sides. */
    public float posture() {
        return entityData.get(LEFT);
    }

    /** It has rung before, in another body: it does not ring again. */
    public void hasNoBell() {
        mind.rang();
    }

    /** Its bell has been heard. */
    public boolean hasRung() {
        return mind.hasRung();
    }

    @Override
    public void tick() {
        if (!level().isClientSide) {
            faceOff.watch();
            commands();
            posture.tick(level().getGameTime());
            entityData.set(LEFT, posture.share());
        }
        super.tick();
    }

    /** Before its AI, that takes every moment in which it could do this for one more blow. */
    private void commands() {
        long now = level().getGameTime();
        if (!(getTarget() instanceof ServerPlayer player) || !player.isAlive()) {
            foughtSince = -1;
            return;
        }
        double distance = Math.hypot(player.getX() - getX(), player.getZ() - getZ());
        if (foughtSince < 0 && distance <= SergeantMind.FARTHEST) {
            foughtSince = now;
        }
        // Somebody who stands there with the guard up is asking for something else.
        if (foughtSince < 0 || faceOff.on() || faceOff.state() == FaceOff.State.LOOKING || !Strikes.of(this).ready() || !getSensing().hasLineOfSight(player)) {
            return;
        }
        if (CandleConfig.bell() && mind.rings(now - foughtSince, distance, getHealth() / getMaxHealth(), now)
                && Turns.clear(this, player, CandleBlows.BELL)) {
            Strikes.of(this).start(CandleBlows.BELL, player);
        } else if (mind.orders(Opponents.look(this, player).high(), now) && archer(player) != null) {
            mind.ordered(now);
            Strikes.of(this).start(CandleBlows.ORDER, player);
        }
    }

    /** One that is not shooting yet, or null. */
    @Nullable
    private CandleArcher archer(ServerPlayer player) {
        return level().getEntitiesOfClass(CandleArcher.class, getBoundingBox().inflate(COMMANDS_FROM),
                one -> one.isAlive() && one.getTarget() == player && !Strikes.of(one).busy()).stream().findFirst().orElse(null);
    }

    // Its blows.

    @Override
    public void onBlowStart(Blow blow) {
        doing = blow.id();
        if (!doing.equals(CandleBlows.RING)) {
            faceOff.onBlowStart(blow);
        }
    }

    @Override
    public void onBlowTick(Blow blow, int elapsed) {
        if (blow.id().equals(CandleBlows.RING) && elapsed < blow.windup() && elapsed % 10 == 0) {
            say(SoundEvents.BELL_BLOCK, 0.7f, 1.3f);
        } else if (blow.id().equals(CandleBlows.SENDS) && elapsed == blow.windup() && getTarget() instanceof ServerPlayer player) {
            say(SoundEvents.PILLAGER_CELEBRATE, 1.2f, 0.7f);
            CandleArcher archer = archer(player);
            if (archer != null) {
                archer.ordered();
            }
        }
    }

    @Override
    public void onBlowImpact(Blow blow, boolean hurt) {
        faceOff.onBlowImpact();
        if (blow.id().equals(CandleBlows.RING)) {
            mind.rang();
            say(SoundEvents.BELL_BLOCK, 3, 0.8f);
            say(SoundEvents.BELL_RESONATE, 2, 0.9f);
            if (getTarget() instanceof ServerPlayer player) {
                answer.rung(this, player, SergeantMind.CALLS);
            }
        }
    }

    @Override
    public void onBlowsOver(boolean cut) {
        if (cut && CandleBlows.RING.equals(doing) && !mind.hasRung()) {
            mind.bellCut(level().getGameTime());
            say(SoundEvents.BELL_BLOCK, 0.6f, 0.5f);
        }
        doing = null;
    }

    @Nullable
    @Override
    public SoundEvent blowSound(Blow blow) {
        return blow.id().equals(CandleBlows.RING) ? SoundEvents.CHAIN_PLACE : SoundEvents.EVOKER_AMBIENT;
    }

    // What it takes.

    @Override
    protected void actuallyHurt(DamageSource source, float amount) {
        super.actuallyHurt(source, amount);
        faceOff.onHurt();
        Strikes strikes = Strikes.of(this);
        if (CandleBlows.RING.equals(doing) && strikes.phase() == StrikePhase.WINDUP) {
            strikes.cut();
        }
    }

    /** It has no guard: everything reaches it, and wears it out. */
    @Override
    public BlowResult onBlow(ServerPlayer attacker, BlowKind kind, WeaponKind weapon, int hit) {
        wear(SergeantMind.toll(kind, Rival.toll(attacker, kind), POSTURE));
        return BlowResult.LANDS;
    }

    /** The one that ends a face-off is counted by {@link #beaten}. */
    @Override
    public void onParried(ServerPlayer by) {
        if (!faceOff.on()) {
            wear(POSTURE.parried() * CombatAttachments.data(by).guard.lastParry().posture());
        }
    }

    @Override
    public void onStepped(ServerPlayer by, float toll) {
        if (!faceOff.on()) {
            wear(toll);
        }
    }

    private void wear(float toll) {
        if (posture.lose(toll, level().getGameTime())) {
            Stagger.apply(this, POSTURE.brokenTicks());
            Stagger.open(this);
            say(SoundEvents.SHIELD_BREAK, 1.2f, 0.7f);
            say(SoundEvents.CANDLE_EXTINGUISH, 1.6f, 0.6f);
        }
        entityData.set(LEFT, posture.share());
    }

    // The face-off.

    @Override
    public FaceOffGoal faceOff() {
        return faceOff;
    }

    @Override
    public Blow faceBlow() {
        return CandleBlows.SERGEANT_DUEL;
    }

    @Override
    public String faceFeint() {
        return CandleBlows.SERGEANT_FEINT;
    }

    @Override
    public void beaten(ServerPlayer by) {
        wear(Soldier.POSTURE / 2);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide) {
            faceOff.leave();
        }
        super.remove(reason);
    }

    @Override
    public void onAnswered(ServerPlayer by, boolean stepped) {
        faceOff.onAnswered(by, stepped);
    }

    // The rest.

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean(RUNG_KEY, mind.hasRung());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.getBoolean(RUNG_KEY)) {
            mind.rang();
        }
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.EVOKER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.EVOKER_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.75f;
    }
}
