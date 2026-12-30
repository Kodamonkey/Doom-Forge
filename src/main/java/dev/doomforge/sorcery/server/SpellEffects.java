package dev.doomforge.sorcery.server;

import dev.doomforge.combat.server.Blows;
import dev.doomforge.foe.core.BlowKind;
import dev.doomforge.foe.core.BlowResult;
import dev.doomforge.folk.FolkBody;
import dev.doomforge.ruin.Fires;
import dev.doomforge.saga.Doing;
import dev.doomforge.saga.Doing.What;
import dev.doomforge.saga.core.Act;
import dev.doomforge.sorcery.ArcaneBolt;
import dev.doomforge.sorcery.ConvergenceSphere;
import dev.doomforge.sorcery.FarnessField;
import dev.doomforge.sorcery.SorceryAttachments;
import dev.doomforge.sorcery.SorceryDamage;
import dev.doomforge.sorcery.SorceryParticles;
import dev.doomforge.sorcery.SorcerySounds;
import dev.doomforge.sorcery.core.ConvergenceMath;
import dev.doomforge.sorcery.core.ConvergenceTuning;
import dev.doomforge.sorcery.core.RepulsionMath;
import dev.doomforge.sorcery.core.SorceryTuning;
import dev.doomforge.sorcery.core.Spell;
import dev.doomforge.sorcery.core.Vec;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The real effect of each spell, server side. Any {@link LivingEntity} can be the caster, so the
 * duelists of part 2d reuse them. Rules and costs are already settled when these run.
 */
public final class SpellEffects {
    private static final int RING_POINTS = 32;
    private static final double RING_RADIUS = 1.5;
    private static final Vec3 UP = new Vec3(0, 1, 0);
    /** Points across the aegis arc, and its rows relative to the eyes (it covers the body). */
    private static final int ARC_COLUMNS = 7;
    private static final double[] ARC_ROWS = {-0.6, -0.2, 0.2};
    private static final double ARC_RADIUS = 1.0;

    private SpellEffects() {
    }

    /**
     * Fires an arcane bolt from the caster's casting hand along {@code aim}, at the tuned speed and
     * range, owned by the caster. Returns the bolt, or null when not on a server level.
     *
     * <p>A target in melee range can overlap the hand point, and a bolt whose first move starts inside
     * a target's box never hits it (box clipping only counts entry faces). So the path from the eyes
     * to the end of the first move is traced first with the shooter overload of
     * {@code ProjectileUtil.getEntityHitResult}, which also catches a start inside a box. If it finds
     * something the bolt may hit, the bolt starts at the eyes and strikes it at once through its own
     * hit path ({@link ArcaneBolt#strikeNow}).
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
        bolt.setCharged(damage >= t.boltMaxDamage() - 1.0E-3F);
        EntityHitResult pointBlank = pointBlankTarget(level, caster, bolt, eye, hand.add(forward.scale(t.boltSpeed())));
        if (pointBlank != null) {
            bolt.setPos(eye);
        }
        level.addFreshEntity(bolt);
        if (pointBlank != null) {
            bolt.strikeNow(pointBlank);
        }
        // A player caster already heard it from its own client: playSound(player, ...) excludes them.
        Player except = caster instanceof Player player ? player : null;
        level.playSound(except, hand.x, hand.y, hand.z, SorcerySounds.BOLT_CAST, caster.getSoundSource(),
                SorcerySounds.BOLT_CAST_VOLUME, SorcerySounds.BOLT_CAST_PITCH);
        return bolt;
    }

    /**
     * The nearest thing the bolt may hit on the way from the eyes to {@code end} (cut short by a
     * block), including one whose box already holds the eyes; null if there is none.
     */
    @Nullable
    private static EntityHitResult pointBlankTarget(ServerLevel level, LivingEntity caster, ArcaneBolt bolt, Vec3 eye,
            Vec3 end) {
        HitResult block = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        if (block.getType() != HitResult.Type.MISS) {
            end = block.getLocation();
        }
        AABB search = new AABB(eye, end).inflate(1.0);
        // The filter is the bolt's own test: living things and their parts, never the caster, never
        // spectators (they are not pickable).
        return ProjectileUtil.getEntityHitResult(caster, eye, end, search, bolt::mayHit, eye.distanceToSqr(end) + 1.0);
    }

    /**
     * Launches Convergence's sphere from the hand that made it, owned by the caster.
     *
     * @param held ticks charged, at least those it takes to fuse
     */
    @Nullable
    public static ConvergenceSphere launchConvergence(LivingEntity caster, Vec aim, int held, boolean leftHand,
            ConvergenceTuning t) {
        if (!(caster.level() instanceof ServerLevel level)) {
            return null;
        }
        Vec3 forward = new Vec3(aim.x(), aim.y(), aim.z()).normalize();
        Vec3 side = forward.cross(UP);
        side = side.lengthSqr() < 1.0E-6 ? Vec3.ZERO : side.normalize().scale(leftHand ? -0.3 : 0.3);
        Vec3 eye = caster.getEyePosition();
        Vec3 hand = eye.add(forward.scale(0.9)).add(side).add(0, -0.25, 0);
        HitResult wall = level.clip(new ClipContext(eye, hand, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        if (wall.getType() != HitResult.Type.MISS) {
            hand = wall.getLocation().subtract(hand.subtract(eye).normalize().scale(0.05));
        }
        ConvergenceSphere sphere = ConvergenceSphere.create(level, caster, eye, hand, forward,
                ConvergenceMath.power(held, t), ConvergenceMath.damage(held, t), t);
        level.addFreshEntity(sphere);
        // A player caster already heard it from its own client: playSound(player, ...) excludes them.
        Player except = caster instanceof Player player ? player : null;
        level.playSound(except, hand.x, hand.y, hand.z, SorcerySounds.CONVERGENCE_CAST, caster.getSoundSource(),
                SorcerySounds.CONVERGENCE_CAST_VOLUME, SorcerySounds.CONVERGENCE_CAST_PITCH);
        return sphere;
    }

    /** The sounds of the charge, for everyone but the caster, whose client plays them by itself. */
    public static void convergenceCues(ServerPlayer caster, ConvergenceTuning t) {
        long start = SorceryAttachments.charge(caster).startOf(Spell.CONVERGENCE);
        long held = caster.level().getGameTime() - start;
        if (start < 0 || held > t.fullTicks()) {
            return;
        }
        SorcerySounds.Cue cue = SorcerySounds.convergenceCue((int) held, t);
        if (cue != null) {
            caster.level().playSound(caster, caster.getX(), caster.getEyeY(), caster.getZ(), cue.sound(),
                    caster.getSoundSource(), cue.volume(), cue.pitch());
        }
    }

    /**
     * Hurts and pushes every living thing in the radius, away from the caster. The push applies even
     * when the damage is blocked (stage 2 design, section 6), except by Farness. {@code facing} is the caster's look,
     * used when a target stands exactly on or above the caster.
     */
    public static void repulse(LivingEntity caster, Vec facing, SorceryTuning t) {
        if (!(caster.level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 origin = caster.position();
        double radius = t.repulsionRadius();
        Doing.begins(caster, What.BURST, Act.Kind.REPULSION, false);
        DamageSource source = SorceryDamage.arcane(level, caster);
        AABB box = new AABB(origin, origin).inflate(radius);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box,
                target -> canRepulse(caster, target))) {
            Vec3 offset = target.position().subtract(origin);
            Vec fromCaster = new Vec(offset.x, offset.y, offset.z);
            if (!RepulsionMath.inRange(fromCaster, radius)) {
                continue;
            }
            BlowResult answer = caster instanceof ServerPlayer player ? Blows.ask(player, target, BlowKind.REPULSION)
                    : BlowResult.LANDS;
            if (answer == BlowResult.PARRIED) {
                continue;
            }
            if (answer == BlowResult.LANDS) {
                target.hurt(source, t.repulsionDamage());
            }
            if (target instanceof Player holder && FarnessField.isUp(holder)) {
                continue; // Nothing from outside moves whoever holds Farness, like the push of an explosion.
            }
            if (caster instanceof Player && answer == BlowResult.LANDS) {
                Blows.shake(target); // Even if it was just hurt and took no damage: it is thrown all the same.
            }
            // Set after hurt, so it replaces the vanilla knockback that hurt may have added.
            Vec push = RepulsionMath.impulse(fromCaster, facing, t);
            target.setDeltaMovement(push.x(), push.y(), push.z());
            target.hurtMarked = true;
            Doing.reaches(caster, What.BURST, target);
        }
        Doing.over(caster, What.BURST);

        if (caster instanceof ServerPlayer player) {
            Fires.repelled(player, radius);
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

    /**
     * The visible and audible part of raising the aegis: a low metallic hum and the first green arc.
     * The blocking window itself lives in the caster's state; for a player {@code ServerSorcery} starts
     * it with {@code SorceryState.startAegis}, and {@code SorceryTicker} keeps drawing the arc.
     */
    public static void raiseAegis(LivingEntity caster, Vec facing, SorceryTuning t) {
        if (!(caster.level() instanceof ServerLevel level)) {
            return;
        }
        aegisArc(level, caster, facing, t.aegisConeDegrees());
        Vec3 eye = caster.getEyePosition();
        // A player caster already heard it from its own client: playSound(player, ...) excludes them.
        Player except = caster instanceof Player player ? player : null;
        level.playSound(except, eye.x, eye.y, eye.z, SorcerySounds.AEGIS_RAISE, caster.getSoundSource(),
                SorcerySounds.AEGIS_RAISE_VOLUME, SorcerySounds.AEGIS_RAISE_PITCH);
    }

    /**
     * An arc of green dust and a few enchanting glyphs one block in front of the caster's eyes,
     * spanning {@code coneDegrees} around {@code facing}. A zero facing falls back to the caster's look.
     */
    public static void aegisArc(ServerLevel level, LivingEntity caster, Vec facing, double coneDegrees) {
        Vec dir = facing.normalized();
        if (dir.equals(Vec.ZERO)) {
            Vec3 look = caster.getViewVector(1.0F);
            dir = new Vec(look.x, look.y, look.z).normalized();
        }
        Vec3 forward = new Vec3(dir.x(), dir.y(), dir.z());
        Vec3 side = forward.cross(UP);
        if (side.lengthSqr() < 1.0E-6) {
            // Facing straight up or down: take the side from the head's yaw.
            float yaw = caster.getYHeadRot() * Mth.DEG_TO_RAD;
            side = new Vec3(-Mth.cos(yaw), 0, -Mth.sin(yaw));
        } else {
            side = side.normalize();
        }
        Vec3 up = side.cross(forward).normalize();
        Vec3 eye = caster.getEyePosition();
        double half = Math.toRadians(Mth.clamp(coneDegrees, 0.0, 360.0) / 2.0);
        for (int i = 0; i < ARC_COLUMNS; i++) {
            double angle = -half + 2 * half * i / (ARC_COLUMNS - 1);
            Vec3 out = forward.scale(Math.cos(angle)).add(side.scale(Math.sin(angle))).scale(ARC_RADIUS);
            for (double row : ARC_ROWS) {
                Vec3 point = eye.add(out).add(up.scale(row));
                level.sendParticles(SorceryParticles.AEGIS_MOTE.get(), point.x, point.y, point.z, 1, 0, 0, 0, 0);
            }
        }
        Vec3 center = eye.add(forward.scale(ARC_RADIUS));
        level.sendParticles(SorceryParticles.AEGIS_GLYPH.get(), center.x, center.y, center.z, 2, 0.4, 0.4, 0.4, 0.3);
    }

    /** Server only: the aegis stopped something at {@code at}. A sharp shield clang and green sparks. */
    public static void aegisBlockSignal(LivingEntity defender, Vec3 at) {
        if (!(defender.level() instanceof ServerLevel level)) {
            return;
        }
        level.sendParticles(SorceryParticles.AEGIS_SPARK.get(), at.x, at.y, at.z, 10, 0.15, 0.15, 0.15, 0);
        level.sendParticles(SorceryParticles.AEGIS_GLYPH.get(), at.x, at.y, at.z, 6, 0.1, 0.1, 0.1, 0.6);
        level.playSound(null, at.x, at.y, at.z, SorcerySounds.AEGIS_BLOCK, defender.getSoundSource(),
                SorcerySounds.AEGIS_BLOCK_VOLUME, SorcerySounds.AEGIS_BLOCK_PITCH);
    }

    /**
     * Not the caster, spectators, armor stands, neighbours, the caster's pets, villagers or iron golems, nor the
     * caster's mount or anything riding along with the caster.
     */
    private static boolean canRepulse(LivingEntity caster, LivingEntity target) {
        if (target == caster || !target.isAlive() || target.isSpectator() || FolkBody.passes(target) || SorceryDamage.spares(caster, target)) {
            return false;
        }
        if (target == caster.getVehicle() || target.hasPassenger(caster)
                || target.getRootVehicle() == caster.getRootVehicle()) {
            return false;
        }
        if (target instanceof ArmorStand || target instanceof AbstractVillager || target instanceof IronGolem) {
            return false;
        }
        return !(target instanceof OwnableEntity pet && caster.getUUID().equals(pet.getOwnerUUID()));
    }
}
