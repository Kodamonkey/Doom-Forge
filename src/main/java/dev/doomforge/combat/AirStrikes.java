package dev.doomforge.combat;

import dev.doomforge.combat.core.AirString;
import dev.doomforge.combat.core.Lift;
import dev.doomforge.combat.core.MoveTable;
import dev.doomforge.combat.core.StrikeChoice;
import dev.doomforge.foe.FoeMove;
import dev.doomforge.foe.ReactsToBlows;
import dev.doomforge.foe.Stagger;
import dev.doomforge.foe.core.BlowPower;
import dev.doomforge.foe.core.StrikePhase;
import dev.doomforge.mobility.FactsReader;
import dev.doomforge.mobility.MobilityAttachments;
import java.util.function.Predicate;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** The strikes in the air, with the new core: what they need from the world. The same on both sides. */
public final class AirStrikes {
    /** Somebody who fights back and is this near, in blocks: the jump key only jumps. */
    private static final double RIVAL_NEAR = 12;

    private AirStrikes() {
    }

    /** @param slack see {@link AirString#flies} */
    public static boolean flies(Player player, CombatData data, int slack) {
        return !FactsReader.groundedForTick(player) && !MobilityAttachments.state(player).plunging() && !player.getAbilities().flying && !player.isFallFlying()
                && AirString.flies(data.feet.jumping(), MobilityAttachments.state(player).airTicks(), slack);
    }

    /** {@link CombatData#strikeFacts} for this player where they are now. */
    public static StrikeChoice.Facts facts(Player player, CombatData data, MoveTable table, boolean open, boolean pays, int slack,
            long now) {
        if (FactsReader.groundedForTick(player)) {
            data.combo.grounded();
        }
        StrikeChoice.Facts facts = data.strikeFacts(table, open, pays, now);
        data.combo.air().read(facts, flies(player, data, slack), table);
        return facts;
    }

    /** Whether the strikes of the air throw this one up and down: a common creature, on its own feet or in the air. */
    public static boolean lifts(LivingEntity e) {
        boolean common = !(e instanceof ReactsToBlows) && !(e instanceof Player) && !e.getType().is(Stagger.NEVER)
                && !e.isNoGravity() && !e.isPassenger() && !e.isVehicle() && !e.isInWater() && !e.isInLava();
        return Lift.lifts(e.getMaxHealth(), common);
    }

    /**
     * Something is about that a jump may be for: somebody who fights back, or a blow on its way that nothing stops. The
     * waves of the ground and the low blows are only theirs.
     */
    public static boolean needsToJump(Player player, Predicate<LivingEntity> rival) {
        return !player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(RIVAL_NEAR), e -> {
            if (e == player || !e.isAlive()) {
                return false;
            }
            FoeMove move = FoeMove.of(e);
            boolean red = move != null && move.power() == BlowPower.UNSTOPPABLE && move.target() == player.getId()
                    && (move.phase(e, 0) == StrikePhase.WINDUP || move.phase(e, 0) == StrikePhase.ACTIVE);
            return red || e instanceof ReactsToBlows && rival.test(e) && player.hasLineOfSight(e);
        }).isEmpty();
    }
}
