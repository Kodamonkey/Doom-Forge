package dev.doomforge.candle;

import dev.doomforge.candle.core.ArcherMind;
import dev.doomforge.candle.core.CandleBlows;
import dev.doomforge.candle.core.Soldier;
import dev.doomforge.foe.Strikes;
import dev.doomforge.foe.core.Blow;
import javax.annotation.Nullable;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Thin and hooded: it brings down whoever fights from a wall. */
public class CandleArcher extends CandleSoldier {
    /** Blocks per tick, as a skeleton's. */
    private static final float SPEED = 1.6f;
    /** An arrow hurts for its speed times this, and it is a little slower when it arrives. */
    private static final double ARRIVES = 1.66;
    private static final float SCATTER = 2;

    private final ArcherMind mind = new ArcherMind();

    public CandleArcher(EntityType<? extends CandleArcher> type, Level level) {
        super(type, level, Soldier.ARCHER);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(3, new BowGoal(this));
        livesQuietly();
    }

    ArcherMind mind() {
        return mind;
    }

    /** Its sergeant sends the next arrow now. */
    void ordered() {
        mind.ordered();
    }

    /** How often it shoots is what its mind says. */
    @Override
    public int pause() {
        return 0;
    }

    @Override
    public void onBlowImpact(Blow blow, boolean hurt) {
        LivingEntity target = Strikes.of(this).target();
        if (blow.id().equals(CandleBlows.ARROW) && target != null) {
            shoot(target, blow.factor());
        }
    }

    private void shoot(LivingEntity target, float factor) {
        AbstractArrow arrow = ProjectileUtil.getMobArrow(this, new ItemStack(Items.ARROW), 1, null);
        arrow.setBaseDamage(getAttributeValue(Attributes.ATTACK_DAMAGE) * factor / ARRIVES);
        Vec3 way = target.position().add(0, target.getBbHeight() * 0.6, 0).subtract(arrow.position());
        double ticks = way.length() / SPEED;
        arrow.shoot(way.x, way.y + arrow.getGravity() * ticks * ticks / 2, way.z, SPEED, SCATTER);
        say(SoundEvents.ARROW_SHOOT, 1, 0.9f);
        level().addFreshEntity(arrow);
    }

    @Nullable
    @Override
    public SoundEvent blowSound(Blow blow) {
        return blow.id().equals(CandleBlows.ARROW) ? SoundEvents.CROSSBOW_LOADING_MIDDLE.value() : SoundEvents.ILLUSIONER_AMBIENT;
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
        return super.getVoicePitch() * 1.4f;
    }
}
