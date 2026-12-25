package dev.doomforge.rival;

import dev.doomforge.config.RivalConfig;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.progress.core.EmberSource;
import dev.doomforge.rival.core.KnightMind;
import dev.doomforge.rival.core.KnightTuning;
import dev.doomforge.rival.core.Mind;
import dev.doomforge.rival.core.RivalBody;
import dev.doomforge.rival.core.Stance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** A warrior in dark armour crossed by green runes (fights design, 10.3). Its posture breaks by parrying it. */
public class RuneKnight extends Rival {
    private static final float DROPS_SWORD = 0.085f;

    public RuneKnight(EntityType<? extends RuneKnight> type, Level level) {
        super(type, level);
    }

    /** Its numbers. Another knight answers with its own. */
    protected KnightTuning tuning() {
        return RivalConfig.knight();
    }

    @Override
    protected final RivalBody body() {
        return tuning().body();
    }

    @Override
    protected Mind createMind(long now) {
        return new KnightMind(tuning(), random::nextFloat, now);
    }

    @Override
    protected boolean seeksRevenge() {
        return RivalConfig.knightReturns();
    }

    @Override
    public EmberSource prize() {
        return EmberSource.KNIGHT;
    }

    @Override
    protected void arm() {
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(RivalEntities.RUNE_SWORD.get()));
        setDropChance(EquipmentSlot.MAINHAND, DROPS_SWORD);
    }

    @Override
    protected void onDraw() {
        RivalSounds.drawSword(this);
    }

    @Override
    protected void onStance(Stance stance) {
        if (stance == Stance.SHINING) {
            RivalSounds.shine(this);
        } else if (stance == Stance.GUARD) {
            RivalSounds.play(this, SoundEvents.ARMOR_EQUIP_IRON.value(), 0.9F, 1.4F);
        } else if (stance == Stance.STEP) {
            RivalSounds.dodge(this);
        }
    }

    @Override
    public SoundEvent blowSound(Blow blow) {
        return SoundEvents.ARMOR_EQUIP_NETHERITE.value();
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
    protected SoundEvent stepSound() {
        return SoundEvents.IRON_GOLEM_STEP;
    }

    @Override
    public float getVoicePitch() {
        return 0.8F + random.nextFloat() * 0.15F;
    }
}
