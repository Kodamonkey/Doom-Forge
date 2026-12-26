package dev.doomforge.combat.client;

import dev.doomforge.anim.client.AnimClock;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.CombatData;
import dev.doomforge.combat.CombatWeapons;
import dev.doomforge.combat.Openings;
import dev.doomforge.combat.core.ComboFlag;
import dev.doomforge.combat.core.ComboState;
import dev.doomforge.combat.core.ComboTuning;
import dev.doomforge.combat.core.CriticalTuning;
import dev.doomforge.combat.core.Move;
import dev.doomforge.combat.core.MoveTable;
import dev.doomforge.combat.core.PressResult;
import dev.doomforge.combat.core.StrikeOrder;
import dev.doomforge.config.GuardConfig;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.mobility.core.Push;
import dev.doomforge.stamina.Stamina;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** With the new core, a click on somebody open is a critical at once, and it steps up to them by itself. */
public final class DirectCritical {
    @Nullable
    private static LivingEntity target;
    /** The press that asked for it. */
    private static int seq = ComboState.NO_PRESS;

    private DirectCritical() {
    }

    /** False if this click is a blow like any other: nobody open in front, or no stamina for it. */
    static boolean tryStart(LocalPlayer player, CombatData data, Set<ComboFlag> flags, int press, long now) {
        if (!ServerConfig.newCore()) {
            return false;
        }
        CriticalTuning critical = GuardConfig.critical(data.seenKind);
        LivingEntity open = Openings.before(player, 0);
        if (open == null || !Stamina.state(player).covers(critical.cost())) {
            return false;
        }
        ComboTuning tuning = CombatWeapons.tuning(player);
        MoveTable table = MoveTable.of(data.seenKind, tuning, critical.hit());
        if (data.combo.press(now, press, StrikeOrder.of(Move.CRITICAL), flags, table, tuning, false) == PressResult.IGNORED) {
            return false;
        }
        target = open;
        seq = press;
        return true;
    }

    /**
     * Moves the player in this tick if the critical is still stepping up to its target.
     *
     * @return whether it did: nothing else may touch their speed
     */
    public static boolean carries(LocalPlayer player, Input input) {
        ComboState combo = CombatAttachments.data(player).combo;
        if (target == null || !combo.active() || combo.activeSeq() != seq) {
            return false;
        }
        List<Double> push = combo.spec().push();
        int tick = (int) (AnimClock.ticks() - combo.hitStart()) - 1;
        if (tick < 0 || tick >= push.size()) {
            return false;
        }
        Vec3 way = target.position().subtract(player.position()).multiply(1, 0, 1);
        // A wide one is touched from further away.
        double wider = Math.max(0, target.getBbWidth() - player.getBbWidth()) / 2;
        double speed = Push.upTo(push.get(tick), way.length() - wider);
        if (speed <= 0) {
            return false;
        }
        Vec3 step = way.normalize().scale(speed);
        player.setDeltaMovement(step.x, player.getDeltaMovement().y, step.z);
        input.leftImpulse = 0;
        input.forwardImpulse = 0;
        return true;
    }

    /** Static state must not leak into the next world. */
    static void forget() {
        target = null;
        seq = ComboState.NO_PRESS;
    }
}
