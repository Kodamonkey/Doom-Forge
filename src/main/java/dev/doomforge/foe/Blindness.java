package dev.doomforge.foe;

import java.util.EnumSet;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.phys.Vec3;

/** Ash in the eyes of an enemy: it stands where it is and begins no blow. The one it had begun goes on. Server only. */
public final class Blindness {
    public static final int TICKS = 30;
    private static final int SPECKS_EVERY = 5;
    /** Before anything else it may want. */
    private static final int PRIORITY = -1;

    private long until;
    private boolean asked;

    Blindness() {
    }

    /**
     * Only the common ones. A hard one is to lose a feint for it, once there are feints.
     *
     * @return whether it sees nothing from now on
     */
    public static boolean blind(Mob mob, ServerPlayer by) {
        if (!mob.isAlive() || mob.isNoAi() || !Alertness.common(mob)) {
            return false;
        }
        Blindness own = mob.getData(FoeAttachments.BLINDNESS);
        own.until = mob.level().getGameTime() + TICKS;
        if (!own.asked) {
            own.asked = true;
            mob.goalSelector.addGoal(PRIORITY, new Blinks(mob));
        }
        Alertness.blinded(mob, by);
        return true;
    }

    public static boolean active(Mob mob) {
        Blindness own = mob.getExistingDataOrNull(FoeAttachments.BLINDNESS);
        return own != null && mob.level().getGameTime() < own.until;
    }

    static void tick(Mob mob) {
        Blindness own = mob.getExistingDataOrNull(FoeAttachments.BLINDNESS);
        if (own == null || own.until == 0) {
            return;
        }
        long left = own.until - mob.level().getGameTime();
        if (left <= 0) {
            own.until = 0;
            Alertness.seesAgain(mob);
        } else if (left % SPECKS_EVERY == 0) {
            ((ServerLevel) mob.level()).sendParticles(ParticleTypes.WHITE_ASH, mob.getX(), mob.getEyeY(), mob.getZ(), 8,
                    mob.getBbWidth() * 0.35, 0.12, mob.getBbWidth() * 0.35, 0);
        }
    }

    /** Head down, and going nowhere. */
    private static final class Blinks extends Goal {
        private final Mob mob;

        Blinks(Mob mob) {
            this.mob = mob;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return active(mob);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            mob.getNavigation().stop();
        }

        @Override
        public void tick() {
            if (mob instanceof Creeper creeper && !creeper.isIgnited()) {
                creeper.setSwellDir(-1);
            }
            Vec3 down = mob.getEyePosition().add(Vec3.directionFromRotation(50, mob.yBodyRot));
            mob.getLookControl().setLookAt(down.x, down.y, down.z);
        }
    }
}
