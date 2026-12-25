package dev.doomforge.rival;

import dev.doomforge.config.RivalConfig;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.foe.Strikes;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.BlowKind;
import dev.doomforge.progress.core.EmberSource;
import dev.doomforge.rival.core.Answer;
import dev.doomforge.rival.core.ArcanistBlows;
import dev.doomforge.rival.core.ArcanistMind;
import dev.doomforge.rival.core.ArcanistTuning;
import dev.doomforge.rival.core.Mind;
import dev.doomforge.rival.core.RivalBody;
import dev.doomforge.rival.core.Stance;
import dev.doomforge.sorcery.ArcaneBolt;
import dev.doomforge.sorcery.core.SorceryTuning;
import dev.doomforge.sorcery.core.Vec;
import dev.doomforge.sorcery.server.SpellEffects;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A sorcerer of dark robe, hood and green eyes who casts the player's own spells (fights design, 10.4). */
public class RenegadeArcanist extends Rival {
    /** Blocks that its bolts fly. */
    private static final double RANGE = 40;
    private static final int ARC_EVERY = 3;

    public RenegadeArcanist(EntityType<? extends RenegadeArcanist> type, Level level) {
        super(type, level);
    }

    /** Its numbers. Another arcanist answers with its own. */
    protected ArcanistTuning tuning() {
        return RivalConfig.arcanist();
    }

    @Override
    protected final RivalBody body() {
        return tuning().body();
    }

    @Override
    protected Mind createMind(long now) {
        return new ArcanistMind(tuning(), random::nextFloat, now);
    }

    @Override
    protected boolean seeksRevenge() {
        return RivalConfig.arcanistReturns();
    }

    @Override
    public EmberSource prize() {
        return EmberSource.ARCANIST;
    }

    /** Its bolts go wherever it sees. */
    @Override
    protected boolean canReach(LivingEntity target) {
        return distance(this, target) <= tuning().bolts().far() + 6 && getSensing().hasLineOfSight(target)
                || super.canReach(target);
    }

    /** The player's own numbers with its own speed and strength. */
    private SorceryTuning magic() {
        ArcanistTuning t = tuning();
        return ServerConfig.sorcery().withBolt(t.bolts().speed(), RANGE, t.bolts().chargedDamage())
                .withRepulsion(t.repulsion().radius(), t.repulsion().push(), t.repulsion().lift(), t.repulsion().damage());
    }

    @Override
    public void onBlowStart(Blow blow) {
        if (blow.id().equals(ArcanistBlows.CHARGED)) {
            RivalSounds.play(this, SoundEvents.EVOKER_PREPARE_SUMMON, 0.9F, 0.7F);
        }
    }

    @Override
    public void onBlowImpact(Blow blow, boolean hurt) {
        LivingEntity target = Strikes.of(this).target();
        switch (blow.id()) {
            case ArcanistBlows.BOLT -> fire(target, tuning().bolts().damage(), 0);
            case ArcanistBlows.CHARGED -> fire(target, tuning().bolts().chargedDamage(), 0);
            case ArcanistBlows.REPULSION -> repulse();
            default -> { }
        }
    }

    /**
     * A bolt to where they are now, not to where they are going to be.
     *
     * @param turn degrees to one side of them, for whoever casts several at once
     */
    protected final void fire(@Nullable LivingEntity target, float damage, float turn) {
        if (target == null) {
            return;
        }
        Vec3 aim = target.position().add(0, target.getBbHeight() * 0.6, 0).subtract(getEyePosition().add(0, -0.15, 0));
        aim = aim.yRot(-turn * Mth.DEG_TO_RAD);
        remember(SpellEffects.fireBolt(this, new Vec(aim.x, aim.y, aim.z), damage, magic()));
    }

    protected final void repulse() {
        SpellEffects.repulse(this, facing(), magic());
        if (mind() instanceof ArcanistMind arcanist) {
            arcanist.pushed(level().getGameTime());
        }
    }

    private Vec facing() {
        Vec3 ahead = Vec3.directionFromRotation(0, getYRot());
        return new Vec(ahead.x, ahead.y, ahead.z);
    }

    @Override
    protected void onStance(Stance stance) {
        if (stance == Stance.AEGIS) {
            SpellEffects.raiseAegis(this, facing(), magic());
        } else if (stance == Stance.STEP || stance == Stance.RETREAT) {
            RivalSounds.dodge(this);
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (stance() == Stance.AEGIS && tickCount % ARC_EVERY == 0 && level() instanceof ServerLevel level) {
            SpellEffects.aegisArc(level, this, facing(), magic().aegisConeDegrees());
        }
    }

    @Override
    protected void onStopped(BlowKind kind, Answer answer, @Nullable Entity by) {
        Vec3 at = position().add(0, 1.3, 0).add(Vec3.directionFromRotation(0, getYRot()).scale(0.8));
        SpellEffects.aegisBlockSignal(this, at);
    }

    /** Sent back it would kill whoever launched it. */
    @Override
    public boolean undoes(BlowKind kind) {
        return kind == BlowKind.CONVERGENCE;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return drawn() ? null : SoundEvents.ILLUSIONER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ILLUSIONER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ILLUSIONER_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 0.7F + random.nextFloat() * 0.1F;
    }
}
