package dev.doomforge.foe;

import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.config.GuardConfig;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.foe.core.Awareness;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.FaceOff;
import dev.doomforge.foe.core.FaceOff.State;
import dev.doomforge.foe.core.FoeRank;
import dev.doomforge.foe.core.GroupTurns;
import dev.doomforge.foe.core.StrikePhase;
import dev.doomforge.foe.net.FaceOffPayload;
import dev.doomforge.sorcery.SorceryAttachments;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The body of a {@link FaceOff}: it stands while somebody offers one, comes, pretends and strikes. Only with the new core.
 * Give it a priority above everything that walks or strikes, and call {@link #watch} on every tick of the mob on the server.
 */
public final class FaceOffGoal extends Goal {
    /** Further than this from where they stood and they have moved. */
    private static final double STEP = 0.3;
    /** Blocks up or down that it still walks to them: higher than that it might never get there. */
    private static final double LEVEL = 1.5;
    private static final float TURN = 20;
    /** Blocks per tick that a mob makes of the square of its speed, on common ground. */
    private static final double SPEED = 2.12;
    private static final int REPATH = 5;
    private static final FaceOff.Facts NOBODY = new FaceOff.Facts(0, false, false, false, false, false, false);

    private final PathfinderMob mob;
    private final FacesOff own;
    private final FaceOff face = new FaceOff();
    @Nullable
    private ServerPlayer player;
    private Vec3 stood = Vec3.ZERO;
    @Nullable
    private ServerPlayer winner;
    private int repath;

    public <M extends PathfinderMob & FacesOff> FaceOffGoal(M mob) {
        this.mob = mob;
        own = mob;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    /** It has been accepted and is not over. */
    public boolean on() {
        return face.on();
    }

    public State state() {
        return face.state();
    }

    /** Before its AI, on every tick, also while it reels. */
    public void watch() {
        if (winner != null) {
            ServerPlayer by = winner;
            winner = null;
            stepBack(by);
            own.beaten(by);
            return;
        }
        if (face.on() && !(goesOn() && player.level() == mob.level() && player.isAlive())) {
            face.wounded();
            over();
            return;
        }
        if (!goesOn()) {
            face.tick(NOBODY);
            return;
        }
        if (!face.on()) {
            ServerPlayer near = offers();
            if (near != player) {
                player = near;
                stood = near == null ? Vec3.ZERO : near.position();
            }
            if (mob.getTarget() == null && mob.getLastHurtByMob() == null) { // Whoever has just been struck has no target yet.
                face.forget();
            }
            if (near == null) {
                face.tick(NOBODY);
                return;
            }
        }
        boolean before = face.on();
        State now = face.tick(facts());
        if (!before && now == State.WALKING) {
            begins();
        }
        if (face.on()) {
            Turns.of(player).reserve(mob.getId(), time());
        } else if (before) {
            over();
        }
    }

    public void onBlowStart(Blow blow) {
        if (!face.on() && !blow.isFeint()) {
            face.spoil();
        }
    }

    public void onBlowImpact() {
        if (winner == null && face.on()) {
            face.landed();
            if (!face.on()) {
                over();
            }
        }
    }

    public void onHurt() {
        boolean before = face.on();
        face.wounded();
        if (before) {
            over();
        }
    }

    public void onAnswered(ServerPlayer by, boolean stepped) {
        if (by == player && face.on()) {
            face.answered(!stepped || !GuardConfig.guard().enabled());
            if (face.state() == State.WON) {
                winner = by; // It is still inside the blow.
                over();
            }
        }
    }

    private boolean goesOn() {
        return ServerConfig.newCore() && mob.isAlive() && !mob.isNoAi() && !Stagger.active(mob);
    }

    /** Whoever it fights, or else the nearest of whom it knows that there is somebody. */
    @Nullable
    private ServerPlayer offers() {
        if (mob.getTarget() != null) {
            return mob.getTarget() instanceof ServerPlayer target && target.isAlive() ? target : null;
        }
        return mob.level().getNearestPlayer(mob.getX(), mob.getY(), mob.getZ(), FaceOff.FARTHEST + 1,
                who -> who instanceof ServerPlayer near && Alertness.state(mob, near) != Awareness.State.CALM && mob.canAttack(near))
                instanceof ServerPlayer near ? near : null;
    }

    private FaceOff.Facts facts() {
        boolean still = player.position().distanceToSqr(stood) <= STEP * STEP && !CombatAttachments.data(player).striking()
                && SorceryAttachments.charge(player).spell() == null;
        if (!still && !face.on()) {
            stood = player.position();
        }
        GroupTurns turns = Turns.of(player);
        Strikes strikes = Strikes.of(mob);
        boolean guardless = !GuardConfig.guard().enabled();
        return new FaceOff.Facts(Turns.distance(mob, player),
                Math.abs(player.getY() - mob.getY()) <= LEVEL && mob.getSensing().hasLineOfSight(player),
                guardless || CombatAttachments.data(player).guard.stance(), still,
                turns.quiet(mob.getId(), time()) && !turns.barred(mob.getId(), time()) && !strikes.busy(), strikes.busy(), guardless);
    }

    private void begins() {
        Alertness.reveal(mob, player);
        if (mob.getTarget() != player) {
            mob.setTarget(player);
        }
        repath = 0;
        PacketDistributor.sendToPlayer(player, new FaceOffPayload(mob.getId(), true));
    }

    private void over() {
        Turns.of(player).free(mob.getId());
        PacketDistributor.sendToPlayer(player, new FaceOffPayload(mob.getId(), false));
        Strikes strikes = Strikes.of(mob);
        if (face.state() == State.CANCELLED && strikes.phase() == StrikePhase.WINDUP) {
            strikes.cut();
        }
    }

    /** It is gone from here, dead or not. */
    public void leave() {
        if (face.on()) {
            face.wounded();
            over();
        }
    }

    private void stepBack(ServerPlayer from) {
        for (Mob other : mob.level().getEntitiesOfClass(Mob.class, from.getBoundingBox().inflate(FaceOff.AROUND),
                other -> other != mob && other.getTarget() == from && Turns.distance(other, from) <= FaceOff.AROUND
                        && Opponents.rank(other) == FoeRank.COMMON)) {
            Turns.of(from).stepBack(other.getId(), time() + FaceOff.STEPS_BACK);
        }
    }

    private long time() {
        return mob.level().getGameTime();
    }

    @Override
    public boolean canUse() {
        return face.holds() && player != null;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        mob.getNavigation().stop();
        mob.setAggressive(true);
    }

    @Override
    public void stop() {
        mob.getNavigation().stop();
        mob.setAggressive(false);
    }

    @Override
    public void tick() {
        mob.getLookControl().setLookAt(player, 30, 30);
        Strikes strikes = Strikes.of(mob);
        if (strikes.busy()) {
            return;
        }
        if (face.state() == State.STRIKING && strikes.ready()) {
            strikes.start(FaceOff.attack(own.faceBlow(), own.faceFeint(), mob.getRandom()::nextInt), player);
        } else if (face.state() == State.WALKING) {
            if (--repath <= 0) {
                repath = REPATH;
                mob.getNavigation().moveTo(player, Math.sqrt(FaceOff.PACE / SPEED) / mob.getAttributeValue(Attributes.MOVEMENT_SPEED));
            }
        } else {
            mob.getNavigation().stop();
            float yaw = (float) (Mth.atan2(player.getZ() - mob.getZ(), player.getX() - mob.getX()) * Mth.RAD_TO_DEG) - 90;
            mob.setYRot(Mth.approachDegrees(mob.getYRot(), yaw, Strikes.turnPerTick(mob, TURN)));
        }
    }
}
