package dev.doomforge.combat.client;

import dev.doomforge.combat.CombatData;
import dev.doomforge.combat.core.GuardMath;
import dev.doomforge.combat.core.GuardTuning;
import dev.doomforge.combat.core.Parry;
import dev.doomforge.combat.core.ParryGuess;
import dev.doomforge.config.GuardConfig;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.foe.FoeMove;
import dev.doomforge.foe.Stagger;
import dev.doomforge.progress.Abilities;
import dev.doomforge.progress.core.Ability;
import dev.doomforge.sorcery.SorceryAttachments;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * With the new core: a warned blow that makes contact here on a guard that parries it counts as parried from that tick,
 * without waiting for the server. If it was not, the server makes another strike of the click that followed.
 */
final class ParrySight {
    /** As far as somebody with a blow of steel gets, in blocks from body to body. */
    private static final double REACH = 4.5;

    private ParrySight() {
    }

    /** Once per tick, after the guard has read its button and before the clicks are looked at. */
    static void look(LocalPlayer player, CombatData data, long now) {
        if (!ServerConfig.newCore()) {
            return;
        }
        if (player.hurtTime > 0 && player.hurtTime == player.hurtDuration) {
            data.parryGuess.wrong();
        }
        int steady = Abilities.has(player, Ability.STEADY_PULSE) ? GuardConfig.steadyTicks() : 0;
        GuardTuning tuning = GuardConfig.guard();
        if (data.guard.judge(now, steady, tuning) != Parry.NONE && !SorceryAttachments.state(player).farnessUp()) {
            for (LivingEntity foe : player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(REACH),
                    foe -> strikes(foe, player) && GuardMath.inFront(player.getYRot(), foe.getX() - player.getX(),
                            foe.getZ() - player.getZ(), tuning.coneDegrees()))) {
                data.askedOpenings.forgetGuesses();
                data.parryGuess.guess(now, foe.getId(), opens(foe));
                data.combo.parried(now);
            }
        }
        Entity last = player.level().getEntity(data.parryGuess.foe());
        FoeMove move = last instanceof LivingEntity foe ? FoeMove.of(foe) : null;
        data.parryGuess.look(now, move != null && move.open());
        data.guessedOpen = data.parryGuess.open(now);
    }

    /** The server tells of a parry. */
    static void heard(LocalPlayer player, CombatData data, int by, long now) {
        data.parryGuess.heard(now, by, player.level().getEntity(by) instanceof LivingEntity foe && opens(foe));
    }

    /** The critical or the answer that it gave is out. */
    static void spent(CombatData data) {
        data.parryGuess.spend();
        data.guessedOpen = ParryGuess.NOBODY;
    }

    private static boolean opens(LivingEntity foe) {
        return !foe.getType().is(Stagger.NEVER);
    }

    /** Its blow of steel, meant for the player, makes contact in this very tick. */
    private static boolean strikes(LivingEntity foe, LocalPlayer player) {
        FoeMove move = FoeMove.of(foe);
        return move != null && !move.staggered() && move.target() == player.getId() && move.power().steel()
                && (int) move.elapsed(foe, 0) == move.windup();
    }
}
