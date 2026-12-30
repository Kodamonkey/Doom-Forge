package dev.doomforge.foe;

import dev.doomforge.config.FoeConfig;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.foe.core.ArrowRule;
import dev.doomforge.foe.core.Attack;
import dev.doomforge.foe.core.BlowCue;
import dev.doomforge.foe.core.BlowPower;
import dev.doomforge.foe.core.FoeKind;
import dev.doomforge.foe.core.FoeRules;
import dev.doomforge.foe.core.GroupTurns;
import dev.doomforge.foe.core.NoWay;
import dev.doomforge.foe.core.OneInThree;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/**
 * Makes a monster of Minecraft strike players with warned blows. Its own AI goes on choosing the target and walking up
 * to it; this only holds its attack back and starts a {@link Strikes} instead. It runs beside the other goals, before
 * all of them. Against anybody who is not a player it does nothing.
 */
final class WarnedMelee extends Goal {
    /** Ticks held back: over half the interval of a zombie, which keeps its arms down until then. */
    private static final int HELD = 15;
    /** Melee goals stop and start again while they fight; this long after one it is still fighting. */
    private static final int STILL_FIGHTING = 20;
    /**
     * A melee goal ends when it gets there, and Minecraft lets it look again only after 20 ticks: too long to stand
     * still in front of a player. This close to one it looks again after 4.
     */
    private static final long MELEE_RESTS = 20;
    private static final int RETHINKS = 4;
    private static final double WIDE_AWAKE = 12;
    private static final int NO_WAY_TICKS = 40;
    /** Where a monster of the Nether stops while it waits. */
    private static final double BRAIN_WAITS_AT = 4;
    private static final double BLAZE_MELEE = 3;
    /** Blocks over the feet of its target from which a striking blaze comes down, and how fast. */
    private static final double LOW = 0.5;
    private static final double SINKS = -0.3;
    /** One chance in these per tick, as in Minecraft. */
    private static final int LEAP_CHANCE = 5;
    private static final int MELEE_PRIORITY = 4;
    /** 4.7 blocks per second, a bit over a player's walk. */
    private static final double TOP_SPEED = 0.33;

    private final Mob mob;
    private final boolean brain;
    private final NoWay noWay = new NoWay();
    private final OneInThree wide;
    private long lastMelee = Long.MIN_VALUE / 2;
    private boolean fighting;
    private boolean waitingRooted;
    private int bowHeld;
    @Nullable
    private FoeKind attackOf;
    @Nullable
    private Attack attack;

    private WarnedMelee(Mob mob) {
        this.mob = mob;
        wide = new OneInThree(() -> mob.getRandom().nextBoolean());
        brain = mob.getBrain().checkMemory(MemoryModuleType.ATTACK_COOLING_DOWN, MemoryStatus.REGISTERED);
        setFlags(EnumSet.noneOf(Flag.class));
    }

    /** Puts it on a monster that has just appeared. */
    static void addTo(Mob mob) {
        GoalSelector goals = mob.goalSelector;
        List<WrappedGoal> all = new ArrayList<>(goals.getAvailableGoals());
        int melee = MELEE_PRIORITY;
        for (WrappedGoal goal : all) {
            if (goal.getGoal() instanceof WarnedMelee) {
                return;
            }
            if (goal.getGoal() instanceof MeleeAttackGoal) {
                melee = goal.getPriority();
            }
        }
        WarnedMelee warned = new WarnedMelee(mob);
        // Goals run in the order in which they were added.
        goals.getAvailableGoals().clear();
        goals.addGoal(0, warned);
        for (WrappedGoal goal : all) {
            if (goal.getGoal() instanceof LeapAtTargetGoal && warned.kind() == FoeKind.SPIDER_BITE) {
                goals.addGoal(goal.getPriority(), warned.leapAtOthers());
            } else {
                goals.getAvailableGoals().add(goal);
            }
        }
        if (!warned.brain && !(mob instanceof Blaze) && mob instanceof PathfinderMob walker) {
            goals.addGoal(melee - 1, new WaitTurnGoal(walker));
        }
    }

    /** A spider's jump, without a warning, for whoever is not a player. */
    private Goal leapAtOthers() {
        return new LeapAtTargetGoal(mob, 0.4F) {
            @Override
            public boolean canUse() {
                return opponent() == null && super.canUse();
            }
        };
    }

    private FoeKind kind() {
        return VanillaFoes.kind(mob);
    }

    @Override
    public boolean canUse() {
        return true;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    /** The player it fights with warned blows, or null when it fights as in Minecraft. */
    @Nullable
    private ServerPlayer opponent() {
        return mob.getTarget() instanceof ServerPlayer player && player.isAlive() && FoeConfig.active()
                && !VanillaFoes.fightsItsOwnWay(mob) ? player : null;
    }

    @Override
    public void tick() {
        ServerPlayer player = opponent();
        if (player == null) {
            standDown();
            if (mob instanceof AbstractSkeleton) {
                drawBow();
            }
            return;
        }
        if (!holdBack(player)) {
            return;
        }
        fighting = true;
        if (!(mob instanceof Zombie)) {
            mob.setAggressive(true); // How it holds its weapon. Zombies look after their own arms.
        }
        Strikes strikes = Strikes.of(mob);
        double distance = Turns.distance(mob, player);
        if (Stagger.active(mob) || Blindness.active(mob) && !strikes.busy() || distance > Turns.ASK_FROM) {
            root(false);
            hurry();
            return;
        }
        FoeKind kind = kind();
        if (attack == null || kind != attackOf) {
            attack = VanillaFoes.attack(mob, kind, wide.next(), player);
            attackOf = kind;
        }
        boolean near = Strikes.inReach(mob, attack, player);
        boolean mine = Turns.ask(mob, player, near || strikes.busy());
        if (strikes.busy()) {
            root(false);
            stayLow(player);
            return;
        }
        root(brain && !mine && distance < BRAIN_WAITS_AT && Turns.mustWait(mob, player));
        if (!mine) {
            return;
        }
        noticeNoWay(player, near);
        if (near && ServerConfig.newCore()) {
            follow(player);
        }
        if (strikes.ready() && canPlant()) {
            if (kind == FoeKind.SPIDER_BITE && leaps(player, distance)) {
                strike(strikes, VanillaFoes.attack(mob, FoeKind.SPIDER_LEAP, false, player), player);
                return;
            }
            if (near) {
                // Its weapon, the configuration or the ground may be different by now.
                strike(strikes, VanillaFoes.attack(mob, kind, wide.next(), player), player);
                attack = null;
                return;
            }
        }
        hurry();
    }

    /** Its next blow begins from where its body looks, and Minecraft only turns the body of whoever walks. */
    private void follow(ServerPlayer player) {
        float yaw = (float) (Mth.atan2(player.getZ() - mob.getZ(), player.getX() - mob.getX()) * Mth.RAD_TO_DEG) - 90;
        mob.setYRot(Mth.approachDegrees(mob.getYRot(), yaw, Strikes.turnPerTick(mob)));
    }

    private void strike(Strikes strikes, Attack what, ServerPlayer player) {
        if (Turns.clear(mob, player, what)) {
            if (strikes.start(what, player)) {
                wide.made();
            }
        }
    }

    private boolean leaps(ServerPlayer player, double distance) {
        return FoeRules.leaps(distance) && mob.onGround() && mob.getRandom().nextInt(LEAP_CHANCE) == 0
                && mob.getSensing().hasLineOfSight(player);
    }

    private boolean canPlant() {
        return mob.onGround() || mob.isInWater() || mob instanceof Blaze;
    }

    /**
     * Keeps the attack of Minecraft from happening.
     *
     * @return whether it wants to attack hand to hand at all
     */
    private boolean holdBack(ServerPlayer player) {
        long now = mob.level().getGameTime();
        if (brain) {
            Stagger.restBrain(mob.getBrain());
            return true;
        }
        boolean close = Turns.distance(mob, player) < WIDE_AWAKE;
        for (WrappedGoal wrapped : mob.goalSelector.getAvailableGoals()) {
            if (wrapped.getGoal() instanceof MeleeAttackGoal melee) {
                melee.ticksUntilNextAttack = HELD;
                if (wrapped.isRunning()) {
                    lastMelee = now;
                } else if (close) {
                    melee.lastCanUseCheck = Math.min(melee.lastCanUseCheck, now - MELEE_RESTS + RETHINKS);
                }
            } else if (wrapped.getGoal() instanceof Blaze.BlazeAttackGoal blaze
                    && (mob.distanceTo(player) < BLAZE_MELEE || Strikes.of(mob).busy())) {
                blaze.attackTime = Math.max(blaze.attackTime, 2);
                lastMelee = now;
            }
        }
        // An enderman stands still while it is looked at, but that does not stop its claws.
        return now - lastMelee <= STILL_FIGHTING || mob instanceof EnderMan
                || Strikes.of(mob).busy() || Turns.mustWait(mob, player);
    }

    private void standDown() {
        root(false);
        if (fighting) {
            fighting = false;
            attack = null;
            wide.forget();
            if (mob.getTarget() == null) {
                mob.setAggressive(false);
            }
        }
    }

    private void root(boolean rooted) {
        if (rooted != waitingRooted) {
            waitingRooted = rooted;
            if (rooted) {
                Root.WAITING.hold(mob);
            } else {
                Root.WAITING.release(mob);
            }
        }
    }

    /** A blaze goes up and down as it likes, but not away from the blow it has just announced. */
    private void stayLow(ServerPlayer player) {
        if (mob instanceof Blaze && mob.getY() > player.getY() + LOW) {
            Vec3 motion = mob.getDeltaMovement();
            mob.setDeltaMovement(motion.x, Math.min(motion.y, SINKS), motion.z);
        }
    }

    /** Slow monsters approach faster. Their own AI sets the pace again each time it looks for the way. */
    private void hurry() {
        if (kind().hurried() && !mob.getNavigation().isDone() && !Stagger.active(mob)) {
            mob.getNavigation().setSpeedModifier(FoeRules.approach(mob.getAttributeValue(Attributes.MOVEMENT_SPEED), 1,
                    FoeConfig.approachFactor(), TOP_SPEED));
        }
    }

    /** If the player is up a pillar the others come as near as they can, as in Minecraft, instead of walking around. */
    private void noticeNoWay(ServerPlayer player, boolean near) {
        Path path = mob.getNavigation().getPath();
        boolean walking = path != null && !path.isDone();
        if (noWay.tick(walking, walking && path.canReach(), near) && player.onGround()) {
            Turns.of(player).unreachable(mob.level().getGameTime() + NO_WAY_TICKS);
            Turns.noWay(mob, player);
        }
    }

    /** The last moments before the shot are warned, and the shot waits if a blow of somebody else is about to land. */
    private void drawBow() {
        if (!FoeConfig.active() || !(mob.getTarget() instanceof ServerPlayer player) || !mob.isUsingItem()
                || !(mob.getUseItem().getItem() instanceof BowItem)) {
            bowHeld = 0;
            return;
        }
        if (mob.getTicksUsingItem() != ArrowRule.warnAfter()) {
            return;
        }
        if (Turns.barred(mob, player)) {
            mob.useItemRemaining++;
            return;
        }
        GroupTurns turns = Turns.of(player);
        long arrival = ArrowRule.arrival(mob.level().getGameTime(), mob.distanceTo(player));
        if (ArrowRule.holds(turns.fits(mob.getId(), arrival, arrival, FoeConfig.impactGap()), bowHeld)) {
            bowHeld++;
            mob.useItemRemaining++;
            return;
        }
        bowHeld = 0;
        mob.setData(FoeAttachments.MOVE, new FoeMove(FoeMove.BOW, ArrowRule.WARNING, 1, 2, BlowPower.NORMAL,
                player.getId(), mob.tickCount, 0, mob.level().getGameTime(), BlowCue.PLAIN, false));
        FoeSounds.drawBow(mob);
    }
}
