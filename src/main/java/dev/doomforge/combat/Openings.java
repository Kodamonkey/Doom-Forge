package dev.doomforge.combat;

import dev.doomforge.combat.core.GuardMath;
import dev.doomforge.foe.FoeMove;
import java.util.Comparator;
import javax.annotation.Nullable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Whom a mere click strikes with a critical, with the new core. The same on both sides. */
public final class Openings {
    /** What the critical steps forward by itself. */
    private static final double STEP = 1.5;
    /** Full width of what counts as in front, in degrees. */
    private static final double CONE = 100;

    private Openings() {
    }

    /**
     * The nearest one in front of the player that is open and within reach of a critical, or null.
     *
     * @param slack blocks more that it may be away
     */
    @Nullable
    public static LivingEntity before(Player player, double slack) {
        double reach = player.entityInteractionRange() + CombatWeapons.tuning(player).reachBonus() + STEP + slack;
        return player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(reach),
                        e -> e != player && open(e) && distance(player, e) <= reach && inFront(player, e)
                                && player.hasLineOfSight(e))
                .stream().min(Comparator.comparingDouble(e -> distance(player, e))).orElse(null);
    }

    public static boolean open(LivingEntity entity) {
        FoeMove move = FoeMove.of(entity);
        return entity.isAlive() && move != null && move.open();
    }

    private static double distance(Player player, LivingEntity e) {
        Vec3 eye = player.getEyePosition();
        return Math.sqrt(e.getBoundingBox().distanceToSqr(eye));
    }

    private static boolean inFront(Player player, LivingEntity e) {
        return GuardMath.inFront(player.getYRot(), e.getX() - player.getX(), e.getZ() - player.getZ(), CONE);
    }
}
