package dev.doomforge.candle;

import dev.doomforge.candle.core.CandleBlows;
import dev.doomforge.foe.Strikes;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** What is left of a candle, thrown at whoever stands high. */
public class CandleStub extends ThrowableItemProjectile {
    private static final double SPEED = 1.1;
    private static final float SENT_BACK = 4;

    public CandleStub(EntityType<? extends CandleStub> type, Level level) {
        super(type, level);
    }

    static void throwAt(Mob by, LivingEntity target) {
        CandleStub stub = new CandleStub(CandleEntities.STUB.get(), by.level());
        stub.setOwner(by);
        Vec3 from = by.getEyePosition().add(Vec3.directionFromRotation(0, by.getYRot()).scale(0.4));
        stub.setPos(from);
        Vec3 way = target.getBoundingBox().getCenter().subtract(from);
        double ticks = way.length() / SPEED;
        stub.shoot(way.x, way.y + stub.getGravity() * ticks * ticks / 2, way.z, (float) SPEED, 1);
        by.level().addFreshEntity(stub);
    }

    @Override
    protected Item getDefaultItem() {
        return Items.CANDLE;
    }

    /** It goes by its own. */
    @Override
    protected boolean canHitEntity(Entity target) {
        return super.canHitEntity(target) && !(target instanceof CandleSoldier && getOwner() instanceof CandleSoldier);
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (level().isClientSide || !(hit.getEntity() instanceof LivingEntity target)) {
            return;
        }
        if (getOwner() instanceof Mob by) {
            Strikes.harm(by, CandleBlows.THROWN, target);
        } else {
            target.hurt(damageSources().thrown(this, getOwner()), SENT_BACK);
        }
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (level() instanceof ServerLevel level) {
            level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, getItem()), getX(), getY(), getZ(), 6, 0.05, 0.05, 0.05, 0.06);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.CANDLE_HIT, getSoundSource(), 1, 0.9f);
            discard();
        }
    }
}
