package dev.doomforge.sorcery.server;

import dev.doomforge.sorcery.SorceryDamage;
import dev.doomforge.sorcery.core.RepulsionMath;
import dev.doomforge.sorcery.core.SorceryTuning;
import dev.doomforge.sorcery.core.Vec;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * The real effect of each spell, server side. Any {@link LivingEntity} can be the caster, so the
 * duelists of part 2d reuse them. Rules and costs are already settled when these run.
 */
public final class SpellEffects {
    /** Arcane green, the essence bar colour 0x3DDC84. */
    private static final DustParticleOptions ARCANE_DUST =
            new DustParticleOptions(new Vector3f(0x3D / 255F, 0xDC / 255F, 0x84 / 255F), 1.5F);
    /** Repulsion sound; ClientSorcery plays the same one locally for the caster. */
    public static final SoundEvent REPULSION_SOUND = SoundEvents.EVOKER_CAST_SPELL;
    public static final float REPULSION_VOLUME = 1.0F;
    public static final float REPULSION_PITCH = 0.6F;

    private static final int RING_POINTS = 32;
    private static final double RING_RADIUS = 1.5;

    private SpellEffects() {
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
            level.sendParticles(ARCANE_DUST, origin.x + Math.cos(angle) * RING_RADIUS, y,
                    origin.z + Math.sin(angle) * RING_RADIUS, 1, 0, 0, 0, 0);
        }
        level.sendParticles(ParticleTypes.ENCHANT, origin.x, y, origin.z, 30, 0.8, 0.4, 0.8, 0.5);
        // A player caster already heard it from its own client: playSound(player, ...) excludes them.
        Player except = caster instanceof Player player ? player : null;
        level.playSound(except, origin.x, origin.y, origin.z, REPULSION_SOUND,
                caster.getSoundSource(), REPULSION_VOLUME, REPULSION_PITCH);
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
