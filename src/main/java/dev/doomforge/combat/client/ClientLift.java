package dev.doomforge.combat.client;

import dev.doomforge.anim.client.AnimClock;
import dev.doomforge.anim.client.PlayerAnimations;
import dev.doomforge.combat.AirStrikes;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.CombatClips;
import dev.doomforge.combat.CombatData;
import dev.doomforge.combat.CombatWeapons;
import dev.doomforge.combat.StrikeTargets;
import dev.doomforge.combat.core.HitSpec;
import dev.doomforge.combat.core.Lift;
import dev.doomforge.combat.core.Move;
import dev.doomforge.combat.core.MoveTable;
import dev.doomforge.combat.net.LiftPayload;
import dev.doomforge.config.GuardConfig;
import dev.doomforge.mobility.client.ClientMobility;
import dev.doomforge.stamina.Stamina;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * With the new core, the jump key right after a click: the local player throws whoever is in front into the air, and goes
 * after them if the key stays down. Whenever it could be meant for anything else it is only a jump.
 */
public final class ClientLift {
    /** The key is still down since it gave a lift, and does nothing else. */
    private static boolean held;

    private ClientLift() {
    }

    static void forget() {
        held = false;
    }

    /**
     * Before anything else reads the jump key in this tick.
     *
     * @param pressed it has just gone down
     * @return whether it belongs to a lift, and nobody else may have it
     */
    public static boolean takes(LocalPlayer player, Input input, boolean pressed, boolean down) {
        CombatData data = CombatAttachments.data(player);
        long now = AnimClock.ticks();
        if (held) {
            held = down && data.combo.active() && data.combo.move() == Move.LAUNCH;
            if (held) {
                input.jumping = false;
                if (data.combo.landed() && now - data.combo.hitStart() >= data.combo.spec().windup() + Lift.FOLLOWS) {
                    held = false;
                    follow(player);
                }
                return true;
            }
        }
        if (!pressed) {
            return false;
        }
        MoveTable table = CombatWeapons.moves(player);
        LivingEntity foe = foe(player, data, table, now);
        boolean critical = data.combo.move() == Move.CRITICAL;
        if (foe == null || !data.combo.launch(table)) {
            return false;
        }
        if (critical) {
            Stamina.state(player).restore(GuardConfig.critical(data.seenKind).cost(), Stamina.tuning(player));
            data.spentStreak.refused(data.combo.activeSeq());
            ClientMobility.stopLunge();
        }
        Stamina.state(player).take(Lift.COST, 0, Stamina.tuning(player));
        data.lift.used(now);
        held = true;
        input.jumping = false;
        PacketDistributor.sendToServer(new LiftPayload(data.combo.activeSeq(), foe.getId()));
        HitSpec spec = data.combo.hit();
        int gone = (int) (now - data.combo.hitStart());
        data.shownStrike = CombatClips.LAUNCH;
        PlayerAnimations.play(player.getId(), data.shownStrike, spec.impactTick() - gone, spec.durationTicks() - gone);
        return true;
    }

    /** Whom it would throw, or null if the key is for jumping. */
    @Nullable
    private static LivingEntity foe(LocalPlayer player, CombatData data, MoveTable table, long now) {
        if (!Lift.inTime(data.combo, now, 0) || !table.moves().contains(Move.LAUNCH) || !player.onGround() || player.isInWater()
                || !data.lift.ready(now, 0) || !Stamina.state(player).covers(Lift.COST)) {
            return null;
        }
        double reach = StrikeTargets.reach(player, table.spec(Move.LAUNCH, 0).reach());
        List<LivingEntity> ahead = StrikeTargets.find(player, reach, Lift.CONE, ClientCombat::isRival);
        if (ahead.isEmpty() || !ClientCombat.isRival(ahead.getFirst()) || !AirStrikes.lifts(ahead.getFirst())
                || AirStrikes.needsToJump(player, ClientCombat::isRival)) {
            return null;
        }
        return ahead.getFirst();
    }

    private static void follow(LocalPlayer player) {
        if (player.onGround()) {
            Vec3 v = player.getDeltaMovement();
            player.jumpFromGround();
            player.setDeltaMovement(v.x, Lift.LEAP, v.z);
        }
    }
}
