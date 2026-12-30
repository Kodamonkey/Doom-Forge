package dev.doomforge.combat.server;

import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.CombatData;
import dev.doomforge.combat.core.AfterParry;
import dev.doomforge.combat.core.ComboState;
import dev.doomforge.combat.core.CriticalTuning;
import dev.doomforge.combat.core.DefenseAward;
import dev.doomforge.combat.core.Parry;
import dev.doomforge.combat.net.GuardOutcomePayload;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.foe.ReactsToBlows;
import dev.doomforge.foe.Stagger;
import dev.doomforge.foe.Strikes;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.BlowShape;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.mobility.core.MobilityMove;
import dev.doomforge.mobility.core.PerfectStep;
import dev.doomforge.saga.Doing;
import dev.doomforge.sorcery.SorceryAttachments;
import dev.doomforge.sorcery.SorceryStats;
import dev.doomforge.stamina.Stamina;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** What the new core gives to whoever defends at the right moment. */
public final class DefenseRewards {
    private DefenseRewards() {
    }

    /** Once the attacker reels. */
    static void parried(ServerPlayer player, LivingEntity attacker, Parry how) {
        give(player, DefenseAward.of(how));
        Strikes.settle(attacker, player);
        Stagger.open(attacker, true);
        long now = player.level().getGameTime();
        CombatAttachments.data(player).afterParry.parried(now, attacker.getId(),
                Stagger.openedByParry(attacker) ? now : AfterParry.SHUT);
    }

    /** This player dashed out of the blow at the last moment. */
    public static void stepped(ServerPlayer player, Mob attacker, Blow blow) {
        CombatData data = CombatAttachments.data(player);
        Vec3 way = attacker.position().subtract(data.dashFrom);
        boolean headOn = blow.shape().kind() == BlowShape.Kind.LINE && PerfectStep.towards(data.dashDir, way.x, way.z);
        DefenseAward award = DefenseAward.step(blow.power(), headOn, ServerConfig.tuning().cost(MobilityMove.DASH));
        give(player, award);
        MobilityAttachments.state(player).steppedPerfectly();
        data.feet.steppedPerfectly();
        Doing.steps(player, attacker);
        data.defended(player.level().getGameTime(), attacker.getId());
        PacketDistributor.sendToPlayer(player,
                new GuardOutcomePayload(GuardOutcomePayload.Outcome.STEPPED, 0, ComboState.NO_PRESS, attacker.getId()));
        if (award.opens() > 0) {
            Stagger.apply(attacker, award.opens());
            if (attacker instanceof ReactsToBlows rival) {
                rival.onStepped(player, award.posture());
            }
            Stagger.open(attacker);
        }
    }

    private static void give(ServerPlayer player, DefenseAward award) {
        CombatData data = CombatAttachments.data(player);
        CriticalTuning critical = ServerGuard.critical(player);
        long now = player.level().getGameTime();
        if (award.fullStreak()) {
            data.streak.charge(now, critical);
        } else {
            data.streak.connect(now, critical);
        }
        ServerCombat.showStreak(player);
        Stamina.restore(player, award.stamina());
        if (award.essence() > 0) {
            SorceryAttachments.state(player).addEssence(award.essence(), SorceryStats.tuning(player));
            player.syncData(SorceryAttachments.STATE);
        }
    }
}
