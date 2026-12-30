package dev.doomforge.foe;

import java.util.EnumSet;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;

/** What an enemy does while it knows something and has nobody to go for: it turns, goes to look and searches. */
final class SenseGoal extends Goal {
    private static final double ARRIVED = 1.8;
    private static final int PATH_EVERY = 10;
    private static final int GLANCE = 25;
    private static final int WANDERS_EVERY = 45;
    private static final double WANDERS_WITHIN = 7;

    private final Mob mob;
    private final Alertness alertness;
    private int age;
    private float glance;
    /** Where it was last told to walk. */
    private Vec3 bound = Vec3.ZERO;

    SenseGoal(Mob mob, Alertness alertness) {
        this.mob = mob;
        this.alertness = alertness;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return mob.getTarget() == null && alertness.foremost() != null && !Stagger.active(mob);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        age = 0;
        mob.getNavigation().stop();
    }

    @Override
    public void stop() {
        mob.getNavigation().stop();
    }

    @Override
    public void tick() {
        Alertness.Memory memory = alertness.foremost();
        if (memory == null) {
            return;
        }
        age++;
        switch (memory.knows.state()) {
            case STARTLED -> {
                mob.getNavigation().stop();
                lookAt(memory.player.getEyePosition());
            }
            case DOUBT -> {
                if (memory.knows.goesToLook()) {
                    goTo(memory.place, false);
                } else {
                    mob.getNavigation().stop();
                    lookAt(eyesAt(memory.place));
                }
            }
            case FIGHT -> goTo(memory.place, false);
            case SEARCH -> {
                if (Exposure.of(memory.player).searchers.join(mob.getId(), mob.level().getGameTime())) {
                    goTo(memory.place, true);
                } else {
                    mob.getNavigation().stop();
                    lookAround();
                }
            }
            case CALM -> {
            }
        }
    }

    private void goTo(Vec3 place, boolean wanders) {
        boolean there = mob.position().distanceToSqr(place) < ARRIVED * ARRIVED;
        if (mob instanceof HasSenses own && own.staysPut()) {
            lookAt(eyesAt(place));
            return;
        }
        if (wanders && mob instanceof PathfinderMob walker && age % WANDERS_EVERY == 0) {
            Vec3 next = DefaultRandomPos.getPos(walker, (int) WANDERS_WITHIN, 4);
            if (next != null && next.distanceTo(place) < WANDERS_WITHIN) {
                mob.getNavigation().moveTo(next.x, next.y, next.z, 1);
                return;
            }
        }
        boolean elsewhere = !wanders && bound.distanceToSqr(place) > ARRIVED * ARRIVED;
        if (!there && age % PATH_EVERY == 1 && (elsewhere || mob.getNavigation().isDone() && (!wanders || age < WANDERS_EVERY))) {
            bound = place;
            mob.getNavigation().moveTo(place.x, place.y, place.z, 1);
        }
        if (mob.getNavigation().isDone()) {
            lookAround();
        } else if (!wanders) {
            lookAt(eyesAt(place));
        }
    }

    private void lookAround() {
        if (age % GLANCE == 1) {
            glance = mob.getYRot() + (mob.getRandom().nextBoolean() ? 1 : -1) * Mth.nextFloat(mob.getRandom(), 40, 110);
        }
        lookAt(mob.getEyePosition().add(Vec3.directionFromRotation(0, glance).scale(4)));
    }

    private Vec3 eyesAt(Vec3 place) {
        return place.add(0, 1, 0);
    }

    private void lookAt(Vec3 point) {
        mob.getLookControl().setLookAt(point.x, point.y, point.z);
    }
}
