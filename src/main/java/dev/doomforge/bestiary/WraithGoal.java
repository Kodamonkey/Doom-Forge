package dev.doomforge.bestiary;

import dev.doomforge.foe.Strikes;
import dev.doomforge.foe.Turns;
import java.util.EnumSet;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/** Keeps the wraith at the distance of a jump and a half, going slowly around, and shoots when it has the turn. */
final class WraithGoal extends Goal {
    private static final double NEAR = 6.5;
    private static final double FAR = 8.5;
    private static final double SHOOTS_WITHIN = 9.4;
    private static final int COOLDOWN = 70;
    private static final int KEEP_WAY = 70;
    private static final int REPATH = 10;

    private final LanternWraith mob;
    private int way = 1;
    private int keepWay;
    private int repath;
    private int readyAt;

    WraithGoal(LanternWraith mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = mob.getTarget();
        return target != null && target.isAlive();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        mob.setAggressive(true);
        readyAt = Math.max(readyAt, mob.tickCount + COOLDOWN / 2);
    }

    @Override
    public void stop() {
        hover().follow(Double.NEGATIVE_INFINITY);
        mob.setAggressive(false);
        mob.getNavigation().stop();
    }

    @Override
    public void tick() {
        LivingEntity target = mob.getTarget();
        if (target == null) {
            return;
        }
        mob.getLookControl().setLookAt(target, 30, 40);
        hover().follow(target.getY());
        Strikes strikes = Strikes.of(mob);
        double distance = Math.hypot(target.getX() - mob.getX(), target.getZ() - mob.getZ());
        if (strikes.busy()) {
            readyAt = mob.tickCount + COOLDOWN;
            mob.getNavigation().stop();
            return;
        }
        boolean sees = mob.getSensing().hasLineOfSight(target);
        if (sees && distance <= SHOOTS_WITHIN && mob.tickCount >= readyAt && strikes.ready()
                && (!(target instanceof ServerPlayer player)
                        || Turns.ask(mob, player, false) && Turns.clear(mob, player, LanternWraith.ORBS))) {
            strikes.start(LanternWraith.ORBS, target);
            return;
        }
        if (sees && distance < FAR + 4) {
            mob.getNavigation().stop();
            drift(target, distance);
        } else if (!sees && mob.getY() < hover().height() - 0.3) {
            // First over the edge that hides it.
            mob.getNavigation().stop();
            mob.getMoveControl().setWantedPosition(mob.getX(), hover().height(), mob.getZ(), 1.2);
        } else if (--repath <= 0) {
            repath = REPATH;
            mob.getNavigation().moveTo(target, 1.3);
        }
    }

    private void drift(LivingEntity target, double distance) {
        if (--keepWay <= 0 || mob.horizontalCollision && keepWay < KEEP_WAY - 10) {
            way = -way;
            keepWay = KEEP_WAY + mob.getRandom().nextInt(KEEP_WAY);
        }
        Vec3 out = new Vec3(mob.getX() - target.getX(), 0, mob.getZ() - target.getZ());
        out = out.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : out.normalize();
        double off = distance < NEAR ? NEAR + 1 - distance : distance > FAR ? FAR - 1 - distance : 0;
        Vec3 to = mob.position().add(out.scale(off * 1.5)).add(new Vec3(-out.z, 0, out.x).scale(way * 1.1));
        mob.getMoveControl().setWantedPosition(to.x, hover().height(), to.z, distance < NEAR ? 1.4 : 0.8);
    }

    private HoverControl hover() {
        return (HoverControl) mob.getMoveControl();
    }
}
