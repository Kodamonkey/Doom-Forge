package dev.doomforge.bestiary;

import dev.doomforge.bestiary.core.SlagShield;
import dev.doomforge.bestiary.core.Stalk;
import dev.doomforge.foe.Strikes;
import dev.doomforge.foe.Turns;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Moves the stalker as its {@link Stalk} says, and strikes when it arrives. */
final class StalkGoal extends Goal {
    /** Looking this straight at it is a stare; further off the middle of the screen it is not. */
    private static final double STARE = Math.cos(Math.toRadians(13));
    private static final double STARE_FROM = 28;
    private static final double RING = 13;
    /** Degrees around its prey it goes for at a time. */
    private static final double STRETCH = 50;
    private static final int REPATH = 8;

    private final Stalker mob;
    private Stalk.Mood mood = Stalk.Mood.CIRCLE;
    private int repath;
    private boolean stared;
    private int way = 1;

    StalkGoal(Stalker mob) {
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
        repath = 0;
        way = mob.getRandom().nextBoolean() ? 1 : -1;
    }

    @Override
    public void stop() {
        mob.getNavigation().stop();
        mob.setAggressive(false);
    }

    @Override
    public void tick() {
        LivingEntity target = mob.getTarget();
        if (target == null) {
            return;
        }
        mob.getLookControl().setLookAt(target, 30, 30);
        Strikes strikes = Strikes.of(mob);
        double distance = Math.hypot(target.getX() - mob.getX(), target.getZ() - mob.getZ());
        if (strikes.busy()) {
            if (target instanceof ServerPlayer player) {
                Turns.ask(mob, player, true);
            }
            return;
        }
        if (mob.tickCount % 2 == 0) {
            stared = staredAt();
        }
        double offLook = SlagShield.angle(target.getYHeadRot(), mob.getX() - target.getX(), mob.getZ() - target.getZ());
        Stalk.Mood now = mob.stalk.tick(new Stalk.Sight(distance, offLook, stared));
        if (now != mood) {
            mood = now;
            repath = 0;
            mob.setAggressive(mood == Stalk.Mood.RUSH);
            if (mood == Stalk.Mood.RUSH) {
                mob.whisper();
            }
        }
        switch (mood) {
            case CIRCLE -> circle(target, distance);
            case RUSH -> rush(target, strikes, distance);
            case RETREAT -> retreat(target);
        }
    }

    private boolean due() {
        if (--repath > 0) {
            return false;
        }
        repath = REPATH;
        return true;
    }

    /** Some player, not only its prey, looks straight at it with nothing in between. */
    private boolean staredAt() {
        Vec3 chest = mob.position().add(0, mob.getBbHeight() * 0.7, 0);
        for (Player player : mob.level().players()) {
            if (player.isSpectator() || player.isCreative() || player.distanceToSqr(mob) > STARE_FROM * STARE_FROM) {
                continue;
            }
            Vec3 to = chest.subtract(player.getEyePosition()).normalize();
            if (player.getViewVector(1).dot(to) > STARE && player.hasLineOfSight(mob)) {
                return true;
            }
        }
        return false;
    }

    /** Around its prey, towards their back. */
    private void circle(LivingEntity target, double distance) {
        if (!due()) {
            return;
        }
        double here = Math.toDegrees(Math.atan2(mob.getZ() - target.getZ(), mob.getX() - target.getX()));
        double back = target.getYHeadRot() - 90; // As an angle around them, looking away is 90 less than their yaw.
        double left = Mth.wrapDegrees(back - here);
        if (Math.abs(left) < 25 && distance > Stalk.NEAR && distance < Stalk.FAR) {
            mob.getNavigation().stop();
            return;
        }
        if (Math.abs(left) < 150) {
            way = left > 0 ? 1 : -1; // From right in front either way will do: keep the one it had.
        }
        double angle = Math.toRadians(here + way * Math.min(STRETCH, Math.abs(left)));
        Vec3 to = standing(target.getX() + Math.cos(angle) * RING, target.getY(), target.getZ() + Math.sin(angle) * RING);
        if (to == null || !mob.getNavigation().moveTo(to.x, to.y, to.z, 0.9)) {
            way = -way;
        }
    }

    /** The ground there, within a few blocks of that height. */
    private Vec3 standing(double x, double y, double z) {
        Level level = mob.level();
        BlockPos.MutableBlockPos pos = BlockPos.containing(x, y, z).mutable();
        if (!level.isLoaded(pos)) {
            return null;
        }
        int from = pos.getY();
        for (int i = 0; i <= 12; i++) {
            pos.setY(from + (i % 2 == 0 ? -i / 2 : (i + 1) / 2));
            if (level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
                    && !level.getBlockState(pos.below()).getCollisionShape(level, pos.below()).isEmpty()) {
                return Vec3.atBottomCenterOf(pos);
            }
        }
        return null;
    }

    private void rush(LivingEntity target, Strikes strikes, double distance) {
        boolean inReach = Strikes.inReach(mob, Stalker.RAKE, target);
        boolean mine = !(target instanceof ServerPlayer player)
                || distance <= Turns.ASK_FROM && Turns.ask(mob, player, inReach) && Turns.clear(mob, player, Stalker.RAKE);
        if (inReach && mine && strikes.ready()) {
            strikes.start(Stalker.RAKE, target);
        } else if (inReach) {
            mob.getNavigation().stop();
        } else if (due()) {
            mob.getNavigation().moveTo(target, 1.2);
        }
    }

    private void retreat(LivingEntity target) {
        if (due() || mob.getNavigation().isDone()) {
            Vec3 away = DefaultRandomPos.getPosAway(mob, 12, 6, target.position());
            if (away != null) {
                mob.getNavigation().moveTo(away.x, away.y, away.z, 1.15);
                repath = REPATH * 2;
            }
        }
    }
}
