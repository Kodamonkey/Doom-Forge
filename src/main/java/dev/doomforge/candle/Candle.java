package dev.doomforge.candle;

import dev.doomforge.candle.core.CandleBlows;
import dev.doomforge.candle.core.Soldier;
import dev.doomforge.foe.FaceOffGoal;
import dev.doomforge.foe.FacesOff;
import dev.doomforge.foe.StrikeGoal;
import dev.doomforge.foe.Strikes;
import dev.doomforge.foe.WaitTurnGoal;
import dev.doomforge.foe.core.Blow;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.level.Level;

/** The common soldier: a slash and a high backhand. It throws the stub of a candle at whoever stands where it cannot get to. */
public class Candle extends CandleSoldier implements FacesOff {
    private FaceOffGoal faceOff;

    public Candle(EntityType<? extends Candle> type, Level level) {
        super(type, level, Soldier.CANDLE);
    }

    @Override
    protected void registerGoals() {
        faceOff = new FaceOffGoal(this);
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, faceOff);
        goalSelector.addGoal(2, new WaitTurnGoal(this));
        goalSelector.addGoal(3, new StrikeGoal(this, 1, CandleBlows.CANDLE));
        livesQuietly();
    }

    @Override
    public FaceOffGoal faceOff() {
        return faceOff;
    }

    @Override
    public Blow faceBlow() {
        return CandleBlows.CANDLE_DUEL;
    }

    @Override
    public String faceFeint() {
        return CandleBlows.CANDLE_FEINT;
    }

    /** One blow, and it falls. */
    @Override
    public void beaten(ServerPlayer by) {
        invulnerableTime = 0;
        hurt(damageSources().playerAttack(by), Float.MAX_VALUE);
    }

    @Override
    public void tick() {
        if (!level().isClientSide) {
            faceOff.watch();
        }
        super.tick();
    }

    @Override
    protected void actuallyHurt(DamageSource source, float amount) {
        super.actuallyHurt(source, amount);
        faceOff.onHurt();
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide) {
            faceOff.leave();
        }
        super.remove(reason);
    }

    @Override
    public void onBlowStart(Blow blow) {
        faceOff.onBlowStart(blow);
    }

    @Override
    public void onAnswered(ServerPlayer by, boolean stepped) {
        faceOff.onAnswered(by, stepped);
    }

    @Override
    public void onBlowImpact(Blow blow, boolean hurt) {
        faceOff.onBlowImpact();
        LivingEntity target = Strikes.of(this).target();
        if (blow.id().equals(CandleBlows.STUB) && target != null) {
            CandleStub.throwAt(this, target);
            say(SoundEvents.SNOWBALL_THROW, 0.8f, 0.7f);
        }
    }

    @Nullable
    @Override
    public SoundEvent blowSound(Blow blow) {
        return blow.id().equals(CandleBlows.STUB) ? SoundEvents.CANDLE_BREAK : SoundEvents.PILLAGER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.VINDICATOR_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.VINDICATOR_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 1.25f;
    }
}
