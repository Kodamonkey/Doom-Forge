package dev.doomforge.sorcery.server;

import dev.doomforge.sorcery.ArcaneBolt;
import dev.doomforge.sorcery.SorceryDamage;
import dev.doomforge.sorcery.SorceryParticles;
import dev.doomforge.sorcery.SorcerySounds;
import dev.doomforge.sorcery.core.RepulsionMath;
import dev.doomforge.sorcery.core.SorceryTuning;
import dev.doomforge.sorcery.core.Vec;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The real effect of each spell, server side. Any {@link LivingEntity} can be the caster, so the
 * duelists of part 2d reuse them. Rules and costs are already settled when these run.
 */
public final class SpellEffects {
    private static final int RING_POINTS = 32;
    private static final double RING_RADIUS = 1.5;

    private SpellEffects() {
    }

    /**
     * Fires an arcane bolt from the caster's right hand along {@code aim}, at the tuned speed and
     * range, owned by the caster. Returns the bolt, or null when not on a server level.
     */
    @Nullable
    public static ArcaneBolt fireBolt(LivingEntity caster, Vec aim, float damage, SorceryTuning t) {
        if (!(caster.level() instanceof ServerLevel level)) {
            return null;
        }
        Vec dir = aim.normalized();
        if (dir.equals(Vec.ZERO)) {
            Vec3 look = caster.getViewVector(1.0F);
            dir = new Vec(look.x, look.y, look.z).normalized();
        }
        Vec3 forward = new Vec3(dir.x(), dir.y(), dir.z());
        Vec3 eye = caster.getEyePosition();
        Vec3 hand = ArcaneBolt.handPosition(caster, forward);
        // Against a wall the hand point can sit past a thin block (a pane, a door): start in front of it.
        HitResult wall = level.clip(new ClipContext(eye, hand, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        if (wall.getType() != HitResult.Type.MISS) {
            hand = wall.getLocation().subtract(forward.scale(0.05));
        }
        Vec velocity = dir.scale(t.boltSpeed());
        ArcaneBolt bolt = ArcaneBolt.create(level, caster, new Vec(hand.x, hand.y, hand.z), velocity, damage,
                t.boltRange());
        level.addFreshEntity(bolt);
        // A player caster already heard it from its own client: playSound(player, ...) excludes them.
        Player except = caster instanceof Player player ? player : null;
        level.playSound(except, hand.x, hand.y, hand.z, SorcerySounds.BOLT_CAST, caster.getSoundSource(),
                SorcerySounds.BOLT_CAST_VOLUME, SorcerySounds.BOLT_CAST_PITCH);
        return bolt;
    }

    /**
     * Hurts and pushes every living thing in the radius, away from the caster. The push applies even
     * when the damage is blocked (stage 2 design, section 6). {@code facing} is the caster's look,
     * used when a target stands exactly on or above the caster.
     */
    public static void repulse(LivingEntity caster, Vec facing, SorceryTuning t) {
        if (!(caster.level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 origin = caster.position();
        double radius = t.repulsionRadius();
        DamageSource source = SorceryDamage.arcane(level, caster);
        AABB box = new AABB(origin, origin).inflate(radius);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box,
                target -> canRepulse(caster, target))) {
            Vec3 offset = target.position().subtract(origin);
            Vec fromCaster = new Vec(offset.x, offset.y, offset.z);
            if (!RepulsionMath.inRange(fromCaster, radius)) {
                continue;
            }
            target.hurt(source, t.repulsionDamage());
            // Set after hurt, so it replaces the vanilla knockback that hurt may have added.
            Vec push = RepulsionMath.impulse(fromCaster, facing, t);
            target.setDeltaMovement(push.x(), push.y(), push.z());
            target.hurtMarked = true;
        }

        double y = caster.getY() + caster.getBbHeight() * 0.6;
        for (int i = 0; i < RING_POINTS; i++) {
            double angle = 2 * Math.PI * i / RING_POINTS;
            level.sendParticles(SorceryParticles.ARCANE_DUST, origin.x + Math.cos(angle) * RING_RADIUS, y,
                    origin.z + Math.sin(angle) * RING_RADIUS, 1, 0, 0, 0, 0);
        }
        level.sendParticles(ParticleTypes.ENCHANT, origin.x, y, origin.z, 30, 0.8, 0.4, 0.8, 0.5);
        // A player caster already heard it from its own client: playSound(player, ...) excludes them.
        Player except = caster instanceof Player player ? player : null;
        level.playSound(except, origin.x, origin.y, origin.z, SorcerySounds.REPULSION,
                caster.getSoundSource(), SorcerySounds.REPULSION_VOLUME, SorcerySounds.REPULSION_PITCH);
    }

    /** Not the caster, spectators, armor stands, the caster's pets, villagers or iron golems. */
    private static boolean canRepulse(LivingEntity caster, LivingEntity target) {
        if (target == caster || !target.isAlive() || target.isSpectator()) {
            return false;
        }
        if (target instanceof ArmorStand || target instanceof AbstractVillager || target instanceof IronGolem) {
            return false;
        }
        return !(target instanceof OwnableEntity pet && caster.getUUID().equals(pet.getOwnerUUID()));
    }
}
