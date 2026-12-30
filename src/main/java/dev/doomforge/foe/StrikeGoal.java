package dev.doomforge.foe;

import dev.doomforge.config.ServerConfig;
import dev.doomforge.foe.core.Against;
import dev.doomforge.foe.core.Foe;
import dev.doomforge.foe.core.FoeTable;
import dev.doomforge.foe.core.NoWay;
import java.util.EnumSet;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.pathfinder.Path;

/**
 * For our own mobs: walks up to the target, waits for its turn and strikes with one of the attacks of its table. Pair it with
 * a {@link WaitTurnGoal} of a lower priority number.
 */
public class StrikeGoal extends Goal {
    private static final int REPATH = 8;
    /** Degrees per tick, standing still. */
    private static final float TURN = 20;

    protected final PathfinderMob mob;
    private final double speed;
    private final FoeTable table;
    private final NoWay noWay = new NoWay();
    private final long[] readyAt;
    private final double stopsAt;
    /** The same for whoever stands high. */
    private final double stopsBelow;
    private int repath;

    public StrikeGoal(PathfinderMob mob, double speed, FoeTable table) {
        this.mob = mob;
        this.speed = speed;
        this.table = table;
        readyAt = new long[table.rows().size()];
        stopsAt = table.rows().stream().filter(row -> row.against() != Against.HIGH).mapToDouble(FoeTable.Row::to).min().orElseThrow();
        stopsBelow = table.rows().stream().filter(row -> row.against() == Against.HIGH).mapToDouble(FoeTable.Row::to).min().orElse(stopsAt);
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
        mob.getLookControl().setLookAt(target, 30, 30);
        Strikes strikes = Strikes.of(mob);
        double distance = Turns.distance(mob, target);
        double stopsAt = stopsAt(target);
        boolean mine = !(target instanceof ServerPlayer player)
                || distance <= Turns.ASK_FROM && turn(player, distance <= stopsAt || strikes.busy());
        if (strikes.busy()) {
            return;
        }
        if (target instanceof ServerPlayer player) {
            lookUp(player, distance);
        }
        if (mine && strikes.ready() && mob.getSensing().hasLineOfSight(target)) {
            int pick = pick(target, distance);
            if (pick >= 0 && strikes.start(table.rows().get(pick).attack(), target)) {
                readyAt[pick] = now() + table.rows().get(pick).cooldown();
                return;
            }
        }
        if (distance <= stopsAt * 0.8) {
            mob.getNavigation().stop();
            // Only walking turns the body, and it no longer walks: whoever stays at its back would never be faced.
            float yaw = (float) (Mth.atan2(target.getZ() - mob.getZ(), target.getX() - mob.getX()) * Mth.RAD_TO_DEG) - 90;
            mob.setYRot(Mth.approachDegrees(mob.getYRot(), yaw, Strikes.turnPerTick(mob, TURN)));
        } else if (--repath <= 0) {
            repath = REPATH;
            mob.getNavigation().moveTo(target, speed);
        }
    }

    /** Right below somebody it would not see them: it strikes from as far as it can. */
    private double stopsAt(LivingEntity target) {
        return table.answersUp() && Opponents.look(mob, target).high() && mob.getSensing().hasLineOfSight(target) ? stopsBelow : stopsAt;
    }

    /** Whoever has nothing for a player who stands high tells the others that there is no way. */
    private void lookUp(ServerPlayer player, double distance) {
        if (table.answersUp()) {
            Turns.answersUp(mob, player);
            return;
        }
        Path path = mob.getNavigation().getPath();
        boolean walking = path != null && !path.isDone();
        boolean near = distance <= stopsAt && !Opponents.look(mob, player).high();
        if (distance <= Turns.ASK_FROM && noWay.tick(walking, walking && path.canReach(), near) && player.onGround()) {
            Turns.noWay(mob, player);
        }
    }

    /** Asks for the turn. A rival overrides it with {@link Turns#claim} and true. */
    protected boolean turn(ServerPlayer player, boolean arrived) {
        return Turns.ask(mob, player, arrived);
    }

    /** Whether this row of its table is possible now. Override it to narrow them down, by phase for example. */
    protected boolean allows(FoeTable.Row row, LivingEntity target) {
        return true;
    }

    private int pick(LivingEntity target, double distance) {
        int total = 0;
        int pick = -1;
        Foe foe = Opponents.look(mob, target);
        for (int i = 0; i < table.rows().size(); i++) {
            FoeTable.Row row = table.rows().get(i);
            if (distance < row.from() || distance > row.to() || now() < readyAt[i] || !row.against().fits(foe)
                    || ServerConfig.newCore() && !row.getsTo(foe.up(), mob.getBbHeight())
                    || !allows(row, target) || target instanceof ServerPlayer player && !Turns.clear(mob, player, row.attack())) {
                continue;
            }
            total += row.weight();
            if (mob.getRandom().nextInt(total) < row.weight()) {
                pick = i;
            }
        }
        return pick;
    }

    private long now() {
        return mob.level().getGameTime();
    }
}
