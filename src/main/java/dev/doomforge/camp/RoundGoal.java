package dev.doomforge.camp;

import dev.doomforge.camp.core.Round;
import dev.doomforge.ruin.core.Spot;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/** Keeps its {@link Round} by the clock of the world while it knows of nobody. Whatever took it away, it goes back to it, as near as its feet get. */
final class RoundGoal extends Goal {
    /** It walks to where it has to be so many ticks later, just fast enough to be there in time. */
    private static final int AHEAD = 8;
    /** Also when the last one is over: where it cannot get to, it would look for one all the time. */
    private static final int PATH_EVERY = 10;
    private static final double THERE = 0.1;
    /** From this far it looks for a way: closer than that, its round is straight ahead. */
    private static final double LATE = 2;
    /** And from so far under or over it: the foot of its tower is not its post. */
    private static final double OTHER_FLOOR = 1.5;
    private static final double HURRIES = 1;
    /** Blocks per tick of a mob, over the square of its speed. */
    private static final double GROUND = 2.16;

    private final Mob mob;
    private final BlockPos middle;
    private final Round round;
    @Nullable
    private final Spot floor;

    /** @param floor what it makes for once it has come down from a post that no mob climbs up to again */
    RoundGoal(Mob mob, BlockPos middle, Round round, @Nullable Spot floor) {
        this.mob = mob;
        this.middle = middle;
        this.round = round;
        this.floor = floor;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return mob.getTarget() == null;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void stop() {
        mob.getNavigation().stop();
    }

    @Override
    public void tick() {
        long now = mob.level().getGameTime();
        Round.Pose next = round.pose(now + AHEAD);
        Vec3 to = Vec3.atBottomCenterOf(middle).add(next.x(), next.y(), next.z());
        if (floor != null && Math.abs(to.y - mob.getY()) > OTHER_FLOOR) {
            to = Vec3.atBottomCenterOf(middle).add(floor.x(), floor.y(), floor.z());
        }
        double away = Math.hypot(to.x - mob.getX(), to.z - mob.getZ());
        if (away >= LATE || Math.abs(to.y - mob.getY()) > OTHER_FLOOR) {
            if ((now + mob.getId()) % PATH_EVERY == 0) {
                mob.getNavigation().moveTo(to.x, to.y, to.z, HURRIES);
            }
            return;
        }
        mob.getNavigation().stop();
        if (away > THERE) {
            double speed = Math.sqrt(away / AHEAD / GROUND) / mob.getAttributeValue(Attributes.MOVEMENT_SPEED);
            mob.getMoveControl().setWantedPosition(to.x, to.y, to.z, Math.min(HURRIES, speed));
        }
        double length = Math.hypot(next.lookX(), next.lookZ());
        mob.getLookControl().setLookAt(mob.getX() + next.lookX() / length * 8, mob.getEyeY(), mob.getZ() + next.lookZ() / length * 8, 12, 30);
    }
}
