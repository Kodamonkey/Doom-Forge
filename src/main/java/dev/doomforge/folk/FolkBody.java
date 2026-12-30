package dev.doomforge.folk;

import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.portal.DimensionTransition;

/**
 * The body of a neighbour. Blows, spells and people go through it: nothing hurts it, moves it or stops at it, and it
 * moves nobody. It is only the body: who they are is kept elsewhere, so its type is registered with
 * {@code noSave()} and losing it loses nobody.
 *
 * <p>Whatever acts on everybody around it without asking Minecraft whether it may (a push, a barrier) has to ask
 * {@link #passes} first.
 */
public abstract class FolkBody extends PathfinderMob {
    /** With an enemy this near and in sight, the crosshair is for the enemy. As in {@code UseOrder}. */
    private static final double FOE_NEAR = 8;
    private static final int LOOK_EVERY = 4;

    /** On a client only: whoever plays there has an enemy near. */
    private boolean ignored;

    protected FolkBody(EntityType<? extends FolkBody> type, Level level) {
        super(type, level);
        blocksBuilding = false; // Nobody has to ask them to move to put down a block.
    }

    /** Whether this is somebody whom no blow, push nor barrier concerns. */
    public static boolean passes(Entity who) {
        return who instanceof FolkBody;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide && tickCount % LOOK_EVERY == 0) {
            ignored = level().players().stream().anyMatch(p -> p.isLocalPlayer() && hasFoe(p));
        }
    }

    private static boolean hasFoe(Player player) {
        return !player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(FOE_NEAR),
                e -> e instanceof Enemy && e.isAlive() && e.distanceTo(player) <= FOE_NEAR && player.hasLineOfSight(e)).isEmpty();
    }

    // ---- Nothing hurts them

    @Override
    public boolean isInvulnerable() {
        return true;
    }

    /** Not even what goes through those who cannot be hurt. */
    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return true;
    }

    /** {@code /kill} and the void take the body away: whoever keeps the person gives them another. */
    @Override
    public void kill() {
        discard();
    }

    @Override
    protected void onBelowWorld() {
        discard();
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    /** What the Wither asks. */
    @Override
    public boolean attackable() {
        return false;
    }

    @Override
    public boolean canBeSeenAsEnemy() {
        return false;
    }

    @Override
    public boolean canBeHitByProjectile() {
        return false;
    }

    /** True for whoever wants to talk to them, and not in the middle of a fight. */
    @Override
    public boolean isPickable() {
        return super.isPickable() && !ignored;
    }

    @Override
    public boolean ignoreExplosion(Explosion explosion) {
        return true;
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    public boolean canFreeze() {
        return false;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return false;
    }

    @Override
    public boolean isAffectedByPotions() {
        return false;
    }

    // ---- Nothing moves them, and they move nobody

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void push(double x, double y, double z) {
    }

    @Override
    protected void pushEntities() {
    }

    @Override
    public void knockback(double strength, double x, double z) {
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE;
    }

    @Override
    protected boolean canRide(Entity vehicle) {
        return false;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public boolean canUsePortal(boolean allowPassengers) {
        return false;
    }

    /** Another dimension would be given another body like this one, of which nobody would know. */
    @Override
    public boolean teleportTo(ServerLevel to, double x, double y, double z, Set<RelativeMovement> relative, float yRot, float xRot) {
        return to == level() && super.teleportTo(to, x, y, z, relative, yRot, xRot);
    }

    @Nullable
    @Override
    public Entity changeDimension(DimensionTransition transition) {
        return transition.newLevel() == level() ? super.changeDimension(transition) : null;
    }

    /** They set off no plate and no thread. */
    @Override
    public boolean isIgnoringBlockTriggers() {
        return true;
    }

    // ---- They stay

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }
}
