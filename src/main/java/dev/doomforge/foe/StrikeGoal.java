package dev.doomforge.foe;

import dev.doomforge.foe.core.Attack;
import dev.doomforge.foe.core.Blow;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;

/**
 * For our own mobs: walks up to the target, waits for its turn and strikes with one of several attacks. Pair it with
 * a {@link WaitTurnGoal} of a lower priority number.
 */
public class StrikeGoal extends Goal {
    /**
     * @param from     least distance to the target, from centre to centre
     * @param to       greatest distance
     * @param weight   how often it is chosen among those that are possible
     * @param cooldown ticks before it can be chosen again
     */
    public record Option(Attack attack, double from, double to, int weight, int cooldown) {
        /** One that is possible whenever its first blow would reach. */
        public static Option of(Attack attack, int weight, int cooldown) {
            Blow first = attack.blows().getFirst();
            return new Option(attack, 0, first.shape().reach() + first.advance() - 0.1, weight, cooldown);
        }
    }

    private static final int REPATH = 8;
    /** Degrees per tick, standing still. */
    private static final float TURN = 20;

    protected final PathfinderMob mob;
    private final double speed;
    private final List<Option> options;
    private final long[] readyAt;
    private final double stopsAt;
    private int repath;

    public StrikeGoal(PathfinderMob mob, double speed, List<Option> options) {
        this.mob = mob;
        this.speed = speed;
        this.options = List.copyOf(options);
        readyAt = new long[options.size()];
        stopsAt = options.stream().mapToDouble(Option::to).min().orElseThrow();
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
        boolean mine = !(target instanceof ServerPlayer player)
                || distance <= Turns.ASK_FROM && turn(player, distance <= stopsAt || strikes.busy());
        if (strikes.busy()) {
            return;
        }
        if (mine && strikes.ready() && mob.getSensing().hasLineOfSight(target)) {
            int pick = pick(target, distance);
            if (pick >= 0 && strikes.start(options.get(pick).attack(), target)) {
                readyAt[pick] = now() + options.get(pick).cooldown();
                return;
            }
        }
        if (distance <= stopsAt * 0.8) {
            mob.getNavigation().stop();
            // Only walking turns the body, and it no longer walks: whoever stays at its back would never be faced.
            float yaw = (float) (Mth.atan2(target.getZ() - mob.getZ(), target.getX() - mob.getX()) * Mth.RAD_TO_DEG) - 90;
            mob.setYRot(Mth.approachDegrees(mob.getYRot(), yaw, TURN));
        } else if (--repath <= 0) {
            repath = REPATH;
            mob.getNavigation().moveTo(target, speed);
        }
    }

    /** Asks for the turn. A rival overrides it with {@link Turns#claim} and true. */
    protected boolean turn(ServerPlayer player, boolean arrived) {
        return Turns.ask(mob, player, arrived);
    }

    /** Which of the options is possible now. Override it to narrow them down, by phase for example. */
    protected boolean allows(Option option, LivingEntity target) {
        return true;
    }

    private int pick(LivingEntity target, double distance) {
        int total = 0;
        int pick = -1;
        for (int i = 0; i < options.size(); i++) {
            Option option = options.get(i);
            if (distance < option.from() || distance > option.to() || now() < readyAt[i] || !allows(option, target)
                    || target instanceof ServerPlayer player && !Turns.clear(mob, player, option.attack())) {
                continue;
            }
            total += option.weight();
            if (mob.getRandom().nextInt(total) < option.weight()) {
                pick = i;
            }
        }
        return pick;
    }

    private long now() {
        return mob.level().getGameTime();
    }
}
