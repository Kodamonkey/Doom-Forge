package dev.doomforge.twinblades;

import dev.doomforge.combat.CombatDamage;
import dev.doomforge.combat.StrikeTargets;
import dev.doomforge.combat.core.twinblades.Form;
import dev.doomforge.combat.core.twinblades.FormSpec;
import dev.doomforge.combat.server.Blows;
import dev.doomforge.combat.server.ServerForms;
import dev.doomforge.saga.core.Act;
import dev.doomforge.sorcery.PiercingShot;
import dev.doomforge.sorcery.core.Box;
import dev.doomforge.sorcery.core.CutMath;
import dev.doomforge.sorcery.core.Vec;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;

/** The cut of air that two blades throw: two slim crescents that cross, straight ahead and through a crowd. */
public class WindCut extends PiercingShot {
    /** Tilt of the crescent of each hand, in degrees, as they are drawn. */
    public static final float LEFT_TILT = 24;
    public static final float RIGHT_TILT = -38;
    public static final double HALF_WIDTH = 0.95;
    public static final double SPEED = 1.25;
    /** How far below the eyes it leaves: at the height of the hands. */
    private static final double BELOW_EYES = 0.35;
    /** Blocks before the player at which it is seen to start. */
    private static final double LEAD = 0.8;

    /** Null once it is not of whoever threw it, or on a client. */
    private ServerForms.Edge edge;
    private ServerPlayer thrower;
    private boolean struck;

    public WindCut(EntityType<? extends WindCut> type, Level level) {
        super(type, level);
    }

    /** From the hands of the player, where they look. */
    public static void launch(ServerPlayer player, ServerForms.Edge edge) {
        ServerLevel level = player.serverLevel();
        Vec3 forward = player.getLookAngle();
        Vec3 hands = player.getEyePosition().add(0, -BELOW_EYES, 0);
        WindCut cut = new WindCut(TwinBladesEntities.WIND_CUT.get(), level);
        cut.setOwner(player);
        cut.thrower = player;
        cut.act.begins(player, Act.Kind.WIND_BLADE);
        cut.edge = edge;
        // The wall right before the player stops it too: it starts there and finds it at once.
        Vec3 start = level.clip(new ClipContext(hands, hands.add(forward.scale(LEAD)), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player)).getLocation().subtract(forward.scale(0.05));
        cut.aim(hands, start, forward, SPEED, FormSpec.of(Form.WIND_BLADE).reach() - LEAD);
        level.addFreshEntity(cut);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    protected double girth() {
        return HALF_WIDTH;
    }

    @Override
    protected boolean touches(Box body, Vec from, Vec to) {
        Vec forward = to.subtract(from).normalized();
        return CutMath.crosses(body, from, to, CutMath.side(forward, -LEFT_TILT), HALF_WIDTH)
                || CutMath.crosses(body, from, to, CutMath.side(forward, -RIGHT_TILT), HALF_WIDTH);
    }

    /**
     * Like any strike: whoever fights the player, or the last one they went for; never who may not be harmed. Turned back,
     * it is of whoever did it. Of nobody, because they have gone, nothing says whom it may hurt: it hurts nobody.
     */
    @Override
    protected boolean canHitEntity(Entity target) {
        Entity body = target instanceof PartEntity<?> part ? part.getParent() : target;
        if (!super.canHitEntity(target) || !(body instanceof LivingEntity living)) {
            return false;
        }
        Entity owner = getOwner();
        if (owner == null) {
            return false;
        }
        return !(owner instanceof ServerPlayer player) || (Blows.isRival(player, living) || player.getLastHurtMob() == living)
                && (target != body || StrikeTargets.canStrike(player, living)) && !StrikeTargets.isFriend(player, living);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        Entity target = result.getEntity();
        if (edge == null || thrower == null) {
            discard();
            return;
        }
        if (getOwner() != thrower || !(target instanceof LivingEntity living)) {
            // Turned back by somebody, or a part of something bigger.
            target.hurt(CombatDamage.shockwave(level(), getOwner()), edge.damage() * FormSpec.of(Form.WIND_BLADE).damage());
            return;
        }
        if (ServerForms.windTouches(thrower, this, living, edge, !struck)) {
            struck = true;
            act.reaches(thrower, living);
        } else {
            setPos(result.getLocation());
            end(); // It breaks on whoever stops it.
        }
    }

    /** Nothing but a breath. */
    @Override
    protected void end() {
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.CLOUD, getX(), getY(), getZ(), 4, 0.35, 0.2, 0.35, 0.02);
        }
        discard();
    }

    @Override
    protected void trail(Vec3 motion) {
    }
}
