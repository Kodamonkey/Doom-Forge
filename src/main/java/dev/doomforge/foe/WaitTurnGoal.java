package dev.doomforge.foe;

import dev.doomforge.foe.core.GroupTurns;
import dev.doomforge.foe.core.RingRule;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/**
 * Waits for its turn around the player, looking at them. For any walking mob that asks for its turn with
 * {@link Turns#ask}; meanwhile it goes on asking. Give it a priority above the goal that approaches and strikes.
 */
public final class WaitTurnGoal extends Goal {
    /** Neighbours closer than this, in degrees around the player, push each other apart. */
    private static final double ELBOW_ROOM = 40;
    private static final int KEEP_WAY_TICKS = 25;
    private static final double LOOK_AHEAD = 0.9;
    private static final double SLACK = 1;
    private static final float TURN = 20;
    private static final int LOOKS_UP_EVERY = 20;

    private final PathfinderMob mob;
    private int way = 1;
    private int keepWay;
    private int lookUp;

    public WaitTurnGoal(PathfinderMob mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    /** The player it waits for, or null when it need not wait or cannot. */
    @Nullable
    private ServerPlayer waitsFor(double slack) {
        if (!(mob.getTarget() instanceof ServerPlayer player) || mob.isPassenger() || Strikes.of(mob).busy()
                || !Turns.mustWait(mob, player) && !Turns.covers(mob, player) && !stepsBack(player)) {
            return null;
        }
        GroupTurns turns = Turns.of(player);
        if (Turns.covers(mob, player) || stepsBack(player)) {
            return Turns.distance(mob, player) <= RingRule.COVERS_WITHIN + slack ? player : null;
        }
        return turns.reachable(mob.level().getGameTime())
                && Turns.distance(mob, player) <= RingRule.outer(turns.rank(mob.getId())) + slack ? player : null;
    }

    private boolean stepsBack(ServerPlayer player) {
        return Turns.of(player).stepsBack(mob.getId(), mob.level().getGameTime());
    }

    @Override
    public boolean canUse() {
        return waitsFor(0) != null;
    }

    @Override
    public boolean canContinueToUse() {
        return waitsFor(SLACK) != null;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        mob.getNavigation().stop();
        way = mob.getRandom().nextBoolean() ? 1 : -1;
        keepWay = 0;
    }

    @Override
    public void stop() {
        mob.setXxa(0);
        mob.setZza(0);
        if (mob.getTarget() != null && !Stagger.active(mob)) {
            mob.getNavigation().moveTo(mob.getTarget(), 1);
        }
    }

    @Override
    public void tick() {
        if (!(mob.getTarget() instanceof ServerPlayer player)) {
            return;
        }
        boolean covers = Turns.covers(mob, player);
        if (!covers) { // Or it would keep the turn from whoever can do something up there.
            Turns.ask(mob, player, false); // Nobody else does it for the ones whose goal of striking gives way to this one.
        }
        mob.getLookControl().setLookAt(player, 30, 30);
        mob.setXxa(0); // Minecraft leaves the last sideways step on.
        mob.setZza(0);
        float yaw = (float) (Mth.atan2(player.getZ() - mob.getZ(), player.getX() - mob.getX()) * Mth.RAD_TO_DEG) - 90;
        mob.setYRot(Mth.approachDegrees(mob.getYRot(), yaw, Strikes.turnPerTick(mob, TURN)));
        if (covers && --lookUp <= 0) {
            lookUp = LOOKS_UP_EVERY;
            Turns.lookUp(mob, player);
        }
        if (!mob.onGround() || !Footing.at(mob, mob.position(), 0)) {
            return;
        }
        GroupTurns turns = Turns.of(player);
        if (--keepWay <= 0) {
            int away = turns.away(mob.getId(), ELBOW_ROOM);
            way = away != 0 ? away : way;
            keepWay = KEEP_WAY_TICKS;
        }
        double distance = Turns.distance(mob, player);
        int rank = turns.rank(mob.getId());
        covers |= stepsBack(player);
        RingRule.Step step = covers ? RingRule.cover(distance) : RingRule.step(distance, rank, way);
        if (!fits(step, yaw)) {
            way = -way;
            keepWay = KEEP_WAY_TICKS;
            step = covers ? step : RingRule.step(distance, rank, way);
            if (!fits(step, yaw)) {
                return;
            }
        }
        if (step != RingRule.Step.STAY) {
            Footing.strafe(mob, step.forward(), step.around());
        }
    }

    /** There is ground to stand on and room for its body where the step goes. */
    private boolean fits(RingRule.Step step, float yaw) {
        if (step == RingRule.Step.STAY) {
            return true;
        }
        Vec3 ahead = Vec3.directionFromRotation(0, yaw);
        // Facing the player, its left is the way in which the angle around them grows.
        Vec3 to = ahead.scale(step.forward()).add(new Vec3(ahead.z, 0, -ahead.x).scale(step.around()));
        to = to.normalize().scale(LOOK_AHEAD);
        return Footing.at(mob, mob.position().add(to), 0) && Footing.room(mob, to);
    }
}
