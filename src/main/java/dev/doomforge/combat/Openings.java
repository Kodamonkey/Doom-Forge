package dev.doomforge.combat;

import dev.doomforge.combat.core.AskedOpenings;
import dev.doomforge.combat.core.StrikeChoice;
import dev.doomforge.combat.net.CriticalPayload;
import dev.doomforge.foe.FoeMove;
import dev.doomforge.foe.Stagger;
import dev.doomforge.mobility.LowBody;
import java.util.List;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * Whom a mere click strikes with a critical, with the new core. The player's own side says who, and the server only
 * whether that one was open.
 */
public final class Openings {
    /** Blocks further that they may be on the server: since the player saw them they may have been pushed, or walked. */
    private static final double SLACK = 2;

    private Openings() {
    }

    /**
     * On the player's own side: whoever they aim at, if that one is open and within reach of a critical, or null.
     * Somebody who is not and stands closer to where they look comes first, and gets a strike like any other.
     *
     * @param rival whether this one fights the player
     */
    @Nullable
    public static LivingEntity aimed(Player player, Predicate<LivingEntity> rival) {
        double near = player.entityInteractionRange() + CombatWeapons.tuning(player).reachBonus();
        List<LivingEntity> found = StrikeTargets.find(player, near + StrikeChoice.OPEN_STEP, StrikeChoice.OPEN_CONE,
                e -> open(player, e) || rival.test(e), e -> open(player, e) || distance(player, e) < near);
        LivingEntity first = found.isEmpty() ? null : found.getFirst();
        return first != null && open(player, first) ? first : null;
    }

    /** On the player's own side: what {@link CriticalPayload#since} says of whoever {@link #aimed} found. */
    public static long since(LivingEntity open) {
        FoeMove move = FoeMove.of(open);
        return move != null && move.open() ? move.toldAt() : AskedOpenings.GUESSED;
    }

    /** On the server: whether the player gets the critical that they ask for, as {@link CriticalPayload} says. */
    public static boolean grants(Player player, int id, long since) {
        double reach = player.entityInteractionRange() + CombatWeapons.tuning(player).reachBonus() + StrikeChoice.OPEN_STEP;
        return player.level().getEntity(id) instanceof LivingEntity e && Stagger.grants(e, since) && StrikeTargets.canStrike(player, e)
                && !StrikeTargets.isFriend(player, e) && distance(player, e) <= reach + SLACK;
    }

    /**
     * On the server: whether what was granted is still there when the critical starts. How far they are does not count
     * any more: whoever could undo it with a step would have the end of their last strike for free.
     */
    public static boolean remains(Player player, int id, long since) {
        return player.level().getEntity(id) instanceof LivingEntity e && Stagger.grants(e, since);
    }

    private static boolean open(Player player, LivingEntity e) {
        if (e.getId() == CombatAttachments.data(player).guessedOpen && !StrikeTargets.isFriend(player, e)) {
            return true;
        }
        FoeMove move = FoeMove.of(e);
        return move != null && move.open() && !StrikeTargets.isFriend(player, e)
                && !CombatAttachments.data(player).askedOpenings.has(e.getId(), move.toldAt());
    }

    private static double distance(Player player, LivingEntity e) {
        return Math.sqrt(e.getBoundingBox().distanceToSqr(LowBody.strikesFrom(player)));
    }
}
