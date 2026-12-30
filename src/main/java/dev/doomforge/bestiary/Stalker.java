package dev.doomforge.bestiary;

import dev.doomforge.bestiary.core.Creature;
import dev.doomforge.bestiary.core.MurkBlows;
import dev.doomforge.bestiary.core.Stalk;
import dev.doomforge.bestiary.core.Veil;
import dev.doomforge.combat.core.WeaponKind;
import dev.doomforge.foe.FoeMove;
import dev.doomforge.foe.ReactsToBlows;
import dev.doomforge.foe.Stagger;
import dev.doomforge.foe.core.Attack;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.BlowKind;
import dev.doomforge.foe.core.BlowResult;
import dev.doomforge.foe.core.StrikePhase;
import dev.doomforge.murk.Murk;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Two pale eyes in the fog. It goes around its prey out of sight and strikes from behind; stared at, it leaves. A
 * parry tears its veil: it can be seen whole and is held for three seconds.
 */
public class Stalker extends MurkCreature implements ReactsToBlows {
    public static final Attack RAKE = MurkBlows.STALKER.rows().getFirst().attack();
    public static final int TORN = 60;
    private static final int SHAKEN = 10;

    final Stalk stalk = new Stalk();
    private float seen = 1;
    private float seenBefore = 1;

    public Stalker(EntityType<? extends Stalker> type, Level level) {
        super(type, level, Creature.STALKER);
    }

    static AttributeSupplier.Builder attributes() {
        return attributes(Creature.STALKER).add(Attributes.FOLLOW_RANGE, 32);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new StalkGoal(this));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.6));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, MurkCreature.class));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            float wanted = wanted();
            seenBefore = tickCount <= 1 ? wanted : seen;
            seen = tickCount <= 1 ? wanted : Veil.step(seen, wanted);
        }
    }

    private float wanted() {
        FoeMove move = FoeMove.of(this);
        boolean solid = deathTime > 0 || move != null && move.staggered();
        boolean striking = move != null && move.phase(this, 0) != StrikePhase.NONE;
        return Veil.wanted(Murk.at(level(), getX(), getY() + 1, getZ()), striking, hurtTime > 0, solid);
    }

    /** How much of it can be seen, from 0 to 1. Client side. */
    public float seen(float partialTick) {
        return Mth.lerp(partialTick, seenBefore, seen);
    }

    @Override
    public BlowResult onBlow(ServerPlayer attacker, BlowKind kind, WeaponKind weapon, int hit) {
        if (kind == BlowKind.CRITICAL || kind == BlowKind.REPULSION) {
            Stagger.apply(this, SHAKEN);
        }
        return BlowResult.LANDS;
    }

    @Override
    public void onParried(ServerPlayer by) {
        Stagger.apply(this, TORN);
        say(SoundEvents.PHANTOM_DEATH, 1, 0.7f);
    }

    @Override
    public void onBlowsOver(boolean cut) {
        stalk.struck();
    }

    /** Close to the ear of whoever is about to be struck. */
    void whisper() {
        say(SoundEvents.SOUL_ESCAPE.value(), 2.2f, 0.6f);
        say(SoundEvents.PHANTOM_AMBIENT, 0.5f, 0.5f);
    }

    @Nullable
    @Override
    public SoundEvent blowSound(Blow blow) {
        return SoundEvents.PHANTOM_SWOOP;
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.SOUL_ESCAPE.value();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 160;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PHANTOM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PHANTOM_DEATH;
    }

    /** It is hardly heard walking. */
    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.SOUL_SAND_STEP, 0.08f, 0.7f);
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.6f;
    }
}
