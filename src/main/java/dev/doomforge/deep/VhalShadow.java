package dev.doomforge.deep;

import dev.doomforge.combat.core.WeaponKind;
import dev.doomforge.foe.MakesBlows;
import dev.doomforge.foe.ReactsToBlows;
import dev.doomforge.foe.Strikes;
import dev.doomforge.foe.core.Attack;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.BlowKind;
import dev.doomforge.foe.core.BlowResult;
import dev.doomforge.foe.core.FoeRank;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;

/** What stays where he has just cut and cuts again. Nothing hurts it; a parry is felt by him. Never saved. */
public final class VhalShadow extends Mob implements MakesBlows, ReactsToBlows {
    private static final int LONGEST = 60;

    @Nullable
    private Vhal owner;

    public VhalShadow(EntityType<? extends VhalShadow> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    /** Takes his place and his pose. */
    static void cast(Vhal owner, Blow cut, LivingEntity target) {
        VhalShadow shadow = new VhalShadow(DeepRegistry.VHAL_SHADOW.get(), owner.level());
        shadow.owner = owner;
        shadow.moveTo(owner.getX(), owner.getY(), owner.getZ(), owner.getYRot(), 0);
        shadow.yBodyRot = shadow.yHeadRot = owner.yBodyRot;
        shadow.yBodyRotO = shadow.yHeadRotO = owner.yBodyRot;
        if (owner.level().addFreshEntity(shadow)) {
            Strikes.of(shadow).start(Attack.of(cut), target);
        }
    }

    @Override
    public FoeRank rank() {
        return FoeRank.GUARDIAN;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && (owner == null || !owner.fighting() || tickCount > LONGEST)) {
            discard();
        }
    }

    @Override
    public void onBlowsOver(boolean cut) {
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.WITCH, getX(), getY(0.5), getZ(), 20, 0.5, 0.9, 0.5, 0.05);
        }
        discard();
    }

    @Nullable
    @Override
    public SoundEvent blowSound(Blow blow) {
        return SoundEvents.ILLUSIONER_MIRROR_MOVE;
    }

    @Override
    public BlowResult onBlow(ServerPlayer attacker, BlowKind kind, WeaponKind weapon, int hit) {
        return BlowResult.LANDS;
    }

    @Override
    public void onParried(ServerPlayer by) {
        if (owner != null) {
            owner.onParried(by);
        }
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return true;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity other) {
    }

    @Override
    public boolean canBeSeenAsEnemy() {
        return false;
    }

    @Override
    public boolean canChangeDimensions(Level from, Level to) {
        return false;
    }
}
