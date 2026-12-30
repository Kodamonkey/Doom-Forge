package dev.doomforge.sorcery;

import dev.doomforge.combat.server.Blows;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.foe.core.BlowKind;
import dev.doomforge.foe.core.BlowResult;
import dev.doomforge.saga.Doing;
import dev.doomforge.saga.Doing.What;
import dev.doomforge.sorcery.core.Box;
import dev.doomforge.sorcery.core.CutMath;
import dev.doomforge.sorcery.core.EdgeTuning;
import dev.doomforge.sorcery.core.Vec;
import dev.doomforge.sorcery.net.SpellBurstPayload;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;

/** The cut that leaves a blade lit by the Arcane Edge: a crescent that flies straight through a crowd. */
public class ArcaneCut extends PiercingShot {
    private static final EntityDataAccessor<Float> ROLL =
            SynchedEntityData.defineId(ArcaneCut.class, EntityDataSerializers.FLOAT);
    /** How far below the eyes it flies: at the height of the arms, and out of the caster's own view. */
    private static final double BELOW_EYES = 0.35;
    /** Blocks before the caster at which it is seen to start. */
    private static final double LEAD = 1.0;
    private static final double SHOVE = 0.35;
    /** Ticks without a trail: next to the caster it would be in the way. */
    private static final int TRAIL_AFTER = 1;

    private float damage;

    public ArcaneCut(EntityType<? extends ArcaneCut> type, Level level) {
        super(type, level);
    }

    /** A level cut. For anybody: a boss throws the same one as a player. */
    @Nullable
    public static ArcaneCut launch(LivingEntity caster, Vec3 direction, float damage) {
        return launch(caster, direction, damage, 0);
    }

    /**
     * Throws a cut from the caster's arms, with the range, speed and width of the Arcane Edge.
     *
     * @param direction where to; its length does not matter
     * @param damage    to each one it goes through
     * @param roll      degrees by which its right end is lifted
     * @return null when not on a server
     */
    @Nullable
    public static ArcaneCut launch(LivingEntity caster, Vec3 direction, float damage, float roll) {
        if (!(caster.level() instanceof ServerLevel level) || direction.lengthSqr() < 1.0E-8) {
            return null;
        }
        EdgeTuning t = ServerConfig.sorcery().edge();
        Vec3 forward = direction.normalize();
        Vec3 arms = caster.getEyePosition().add(0, -BELOW_EYES, 0);
        double lead = Math.min(LEAD, t.cutRange() / 2);
        ArcaneCut cut = new ArcaneCut(SorceryEntities.ARCANE_CUT.get(), level);
        cut.setOwner(caster);
        cut.damage = damage;
        cut.entityData.set(ROLL, roll);
        // The wall right before the caster stops it too: it starts there and finds it at once.
        Vec3 start = level.clip(new ClipContext(arms, arms.add(forward.scale(lead)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE,
                caster)).getLocation().subtract(forward.scale(0.05));
        cut.aim(arms, start, forward, t.cutSpeed(), t.cutRange() - lead);
        level.addFreshEntity(cut);
        SorcerySounds.CUT.forEach(cue -> level.playSound(null, start.x, start.y, start.z, cue.sound(),
                caster.getSoundSource(), cue.volume(), cue.pitch()));
        return cut;
    }

    /** Degrees by which its right end is lifted. */
    public float roll() {
        return entityData.get(ROLL);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(ROLL, 0F);
    }

    @Override
    protected double girth() {
        return ServerConfig.sorcery().edge().cutHalfWidth();
    }

    @Override
    protected boolean touches(Box body, Vec from, Vec to) {
        return CutMath.crosses(body, from, to, CutMath.side(to.subtract(from).normalized(), roll()), girth());
    }

    /** Its range is so short that otherwise it would fade before it got back to whoever threw it. */
    @Override
    protected boolean returnsInFull() {
        return true;
    }

    /** Enemies only: it goes far and nobody aims with its horns. */
    @Override
    protected boolean canHitEntity(Entity target) {
        Entity body = target instanceof PartEntity<?> part ? part.getParent() : target;
        if (!super.canHitEntity(target) || !(body instanceof LivingEntity living) || living instanceof ArmorStand
                || living instanceof AbstractVillager) {
            return false;
        }
        return switch (getOwner()) {
            case ServerPlayer player -> Blows.isRival(player, living) || player.getLastHurtMob() == living;
            case Mob mob -> living instanceof Player || mob.getTarget() == living;
            case null, default -> true;
        };
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        Entity target = result.getEntity();
        if (getOwner() instanceof ServerPlayer caster
                && Blows.ask(caster, target, BlowKind.ARCANE_CUT) != BlowResult.LANDS) {
            setPos(result.getLocation());
            end(); // It breaks on whoever stops it.
            return;
        }
        if (!target.hurt(SorceryDamage.arcaneCut(level(), this, getOwner()), damage)) {
            return;
        }
        Doing.reaches(getOwner(), What.EDGE, target);
        Vec3 direction = getDeltaMovement().normalize();
        if (target instanceof LivingEntity living) {
            living.knockback(SHOVE, -direction.x, -direction.z);
        }
        Vec3 at = target.getBoundingBox().getCenter();
        SpellBurstPayload.send(this, SpellBurstPayload.Kind.CUT, at, direction, roll());
        level().playSound(null, at.x, at.y, at.z, SorcerySounds.CUT_HIT.sound(), getSoundSource(),
                SorcerySounds.CUT_HIT.volume(), SorcerySounds.CUT_HIT.pitch());
    }

    /** At a wall it breaks into dust along its whole width; at the end of its range it has already faded. */
    @Override
    protected void end() {
        if (level() instanceof ServerLevel level) {
            Vec3 forward = getDeltaMovement().normalize();
            Vec side = CutMath.side(new Vec(forward.x, forward.y, forward.z), roll());
            for (int i = -3; i <= 3; i++) {
                double out = i / 3.0 * girth();
                level.sendParticles(SorceryParticles.ARCANE_DUST_SMALL, getX() + side.x() * out, getY() + side.y() * out,
                        getZ() + side.z() * out, 2, 0.08, 0.08, 0.08, 0);
            }
            level.sendParticles(ParticleTypes.ENCHANT, getX(), getY(), getZ(), 6, 0.4, 0.1, 0.4, 0.4);
        }
        discard();
    }

    /** Dust off its horns, and now and then a glyph. */
    @Override
    protected void trail(Vec3 motion) {
        if (tickCount <= TRAIL_AFTER || motion.lengthSqr() < 1.0E-6 || FarnessField.isHeld(this)) {
            return;
        }
        Vec side = CutMath.side(new Vec(motion.x, motion.y, motion.z).normalized(), roll());
        for (int way = -1; way <= 1; way += 2) {
            double out = way * girth() * Mth.lerp(random.nextDouble(), 0.75, 1.0);
            Vec3 at = position().add(side.x() * out, side.y() * out, side.z() * out).add(motion.scale(random.nextDouble() - 0.5));
            level().addParticle(SorceryParticles.ARCANE_DUST_SMALL, at.x, at.y, at.z, 0, 0, 0);
        }
        if (tickCount % 2 == 0) {
            double out = (random.nextDouble() * 2 - 1) * girth();
            level().addParticle(ParticleTypes.ENCHANT, getX() + side.x() * out, getY() + side.y() * out,
                    getZ() + side.z() * out, 0, 0.1, 0);
        }
    }
}
