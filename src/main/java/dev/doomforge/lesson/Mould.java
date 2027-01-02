package dev.doomforge.lesson;

import dev.doomforge.foe.MakesBlows;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.FoeRank;
import dev.doomforge.rival.core.PoseTrack;
import javax.annotation.Nullable;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * A body of ash that trains whoever comes to the Small Anvil. It only does what its {@link Session} says: it never leaves its
 * place, looks at its pupil, and no strike can end it.
 */
public final class Mould extends Monster implements MakesBlows {
    /** How long it takes to turn its wrist: its greeting. */
    public static final int WRIST_TICKS = 30;
    private static final float TURNS = 20;
    private static final EntityDataAccessor<Integer> GREETED = SynchedEntityData.defineId(Mould.class, EntityDataSerializers.INT);

    /** What the client remembers of how it was moving. Nothing uses it on a server. */
    public final PoseTrack body = new PoseTrack();
    private int greetedAt = -WRIST_TICKS;
    @Nullable
    private Session session;

    Mould(EntityType<? extends Mould> type, Level level) {
        super(type, level);
        xpReward = 0;
    }

    static AttributeSupplier.Builder attributes() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 1000).add(Attributes.ATTACK_DAMAGE, 5)
                .add(Attributes.MOVEMENT_SPEED, 0).add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    void teach(Session session) {
        this.session = session;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(GREETED, 0);
    }

    void greet() {
        entityData.set(GREETED, entityData.get(GREETED) + 1);
        playSound(SoundEvents.ARMOR_EQUIP_CHAIN.value(), 0.7F, 0.7F);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (key == GREETED && entityData.get(GREETED) > 0) {
            greetedAt = tickCount;
        }
    }

    /** Ticks since it began to turn its wrist, on a client. */
    public float greeting(float partialTick) {
        return tickCount - greetedAt + partialTick;
    }

    @Override
    public void tick() {
        super.tick();
        setDeltaMovement(0, Math.min(0, getDeltaMovement().y), 0);
        if (level().isClientSide) {
            body.motion.tick(0, 0, 0, onGround(), false);
            return;
        }
        if (isAlive() && getHealth() < getMaxHealth()) {
            setHealth(getMaxHealth());
        }
        if (session != null) {
            look(session.pupil());
        } else {
            discard(); // Nobody is left to teach.
        }
    }

    /** Between its blows. While it strikes, the blow turns it. */
    private void look(Player pupil) {
        double x = pupil.getX() - getX();
        double z = pupil.getZ() - getZ();
        if (x * x + z * z > 0.01) {
            float yaw = Mth.approachDegrees(getYRot(), (float) (Mth.atan2(z, x) * Mth.RAD_TO_DEG) - 90, TURNS);
            setYRot(yaw);
            yBodyRot = yHeadRot = yaw;
        }
        lookAt(pupil);
    }

    private void lookAt(Player pupil) {
        Vec3 to = pupil.getEyePosition().subtract(getEyePosition());
        setXRot((float) (-Mth.atan2(to.y, to.horizontalDistance()) * Mth.RAD_TO_DEG));
    }

    // Its blows.

    @Override
    public void onBlowImpact(Blow blow, boolean hurt) {
        if (session != null) {
            session.onBlow(blow, hurt);
        }
    }

    /** Its session counts the time between them. */
    @Override
    public int pause() {
        return 2;
    }

    @Override
    public boolean turnsAsItSays() {
        return true;
    }

    /** As one of those that do not fly off at the first strike: what is learnt here has to work on them. */
    @Override
    public FoeRank rank() {
        return FoeRank.HARD;
    }

    // Nothing ends it nor moves it.

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && level() instanceof ServerLevel level) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.LIGHT_GRAY_CONCRETE_POWDER.defaultBlockState()),
                    getX(), getY(0.6), getZ(), 10, 0.2, 0.35, 0.2, 0.05);
        }
        return hurt;
    }

    @Override
    public void die(DamageSource source) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            super.die(source);
        } else {
            setHealth(getMaxHealth());
        }
    }

    @Override
    public void knockback(double strength, double x, double z) {
    }

    /** Whoever runs into it is pushed away all the same. */
    @Override
    public void push(double x, double y, double z) {
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected boolean shouldDropLoot() {
        return false;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PACKED_MUD_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PACKED_MUD_BREAK;
    }
}
