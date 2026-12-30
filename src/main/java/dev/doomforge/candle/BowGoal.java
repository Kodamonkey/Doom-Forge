package dev.doomforge.candle;

import dev.doomforge.candle.core.ArcherMind;
import dev.doomforge.candle.core.CandleBlows;
import dev.doomforge.foe.Opponents;
import dev.doomforge.foe.Strikes;
import dev.doomforge.foe.Turns;
import dev.doomforge.foe.core.Attack;
import java.util.EnumSet;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;

/** Keeps the archer where it can shoot, and shoots when it has the turn. Up close there is the knife. */
final class BowGoal extends Goal {
    private static final int REPATH = 10;
    private static final float TURN = 12;
    private static final double HURRIES = 1.15;

    private final CandleArcher mob;
    private int repath;

    BowGoal(CandleArcher mob) {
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
        repath = 0;
    }

    @Override
    public void stop() {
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
        Strikes strikes = Strikes.of(mob);
        if (strikes.busy()) {
            mob.getNavigation().stop();
            return;
        }
        double distance = Math.hypot(target.getX() - mob.getX(), target.getZ() - mob.getZ());
        boolean sees = mob.getSensing().hasLineOfSight(target);
        boolean high = Opponents.look(mob, target).high() || !target.onGround();
        if (target instanceof ServerPlayer player && sees && distance <= ArcherMind.FAR) {
            Turns.answersUp(mob, player);
        }
        if (strikes.ready() && strikes(target, distance, sees, high)) {
            return;
        }
        walk(target, mob.mind().step(distance, sees));
    }

    private boolean strikes(LivingEntity target, double distance, boolean sees, boolean high) {
        long now = mob.level().getGameTime();
        if (mob.mind().cuts(now) && Strikes.inReach(mob, CandleBlows.KNIFE, target) && turn(target, CandleBlows.KNIFE)
                && Strikes.of(mob).start(CandleBlows.KNIFE, target)) {
            mob.mind().cut(now);
            return true;
        }
        Attack arrow = CandleBlows.arrow(high);
        if (mob.mind().shoots(distance, sees, high, now) && turn(target, arrow) && Strikes.of(mob).start(arrow, target)) {
            mob.mind().shot(now, high);
            return true;
        }
        return false;
    }

    private boolean turn(LivingEntity target, Attack attack) {
        return !(target instanceof ServerPlayer player) || Turns.askFromAfar(mob, player) && Turns.clear(mob, player, attack);
    }

    private void walk(LivingEntity target, ArcherMind.Step step) {
        if (step == ArcherMind.Step.STAY) {
            mob.getNavigation().stop();
            float yaw = (float) (Mth.atan2(target.getZ() - mob.getZ(), target.getX() - mob.getX()) * Mth.RAD_TO_DEG) - 90;
            mob.setYRot(Mth.approachDegrees(mob.getYRot(), yaw, TURN));
        } else if (--repath <= 0) {
            repath = REPATH;
            if (step == ArcherMind.Step.NEARER) {
                mob.getNavigation().moveTo(target, 1);
                return;
            }
            Vec3 away = DefaultRandomPos.getPosAway(mob, 7, 4, target.position());
            if (away != null) {
                mob.getNavigation().moveTo(away.x, away.y, away.z, HURRIES);
            }
        }
    }
}
