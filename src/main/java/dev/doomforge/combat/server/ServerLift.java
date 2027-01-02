package dev.doomforge.combat.server;

import dev.doomforge.anim.net.AnimNetwork;
import dev.doomforge.combat.AirStrikes;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.CombatClips;
import dev.doomforge.combat.CombatData;
import dev.doomforge.combat.CombatWeapons;
import dev.doomforge.combat.Forms;
import dev.doomforge.combat.StrikeTargets;
import dev.doomforge.combat.core.AirString;
import dev.doomforge.combat.core.ComboState;
import dev.doomforge.combat.core.HitSpec;
import dev.doomforge.combat.core.Lift;
import dev.doomforge.combat.core.Move;
import dev.doomforge.combat.core.MoveTable;
import dev.doomforge.combat.net.ComboCorrectedPayload;
import dev.doomforge.combat.net.LiftPayload;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.foe.Stagger;
import dev.doomforge.mobility.FactsReader;
import dev.doomforge.saga.Doing;
import dev.doomforge.stamina.Stamina;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** Server side of the lift, and how the strikes of the air move whoever they reach. */
public final class ServerLift {
    /** Blocks further that they may be here: since the player saw them they may have been pushed, or walked. */
    private static final double SLACK = 2;

    private ServerLift() {
    }

    /** Network entry point. */
    public static void onLift(ServerPlayer player, LiftPayload payload) {
        if (!ServerConfig.newCore()) {
            return;
        }
        CombatData data = CombatAttachments.data(player);
        data.strikeAfterBlow();
        ServerCombat.applyCuts(player, data);
        ComboState combo = data.combo;
        MoveTable table = CombatWeapons.moves(player);
        long now = player.level().getGameTime();
        int slack = ServerConfig.combat().serverSlackTicks();
        boolean waits = combo.waitingSeq() == payload.seq();
        boolean active = combo.activeSeq() == payload.seq() && combo.active();
        if (!waits && !(active && Lift.inTime(combo, now, slack)) || !table.moves().contains(Move.LAUNCH)
                || !FactsReader.groundedForTick(player) || !data.lift.ready(now, slack)
                || !reaches(player, Forms.living(player.level(), payload.foe())) || !Stamina.take(player, Lift.COST)) {
            Stamina.sync(player);
            if (active) {
                PacketDistributor.sendToPlayer(player,
                        new ComboCorrectedPayload(payload.seq(), 0, combo.move(), Math.max(0, combo.hitIndex()), 0));
            }
            return;
        }
        data.lift.used(now);
        data.liftFoe = payload.foe();
        if (waits) {
            data.liftSeq = payload.seq();
            return;
        }
        if (combo.move() == Move.CRITICAL) {
            ServerCombat.giveBackCritical(player, data);
        }
        if (combo.launch(table)) {
            HitSpec spec = combo.hit();
            int gone = (int) Math.max(0, now - combo.hitStart());
            data.shownStrike = CombatClips.LAUNCH;
            AnimNetwork.show(player, data.shownStrike, Math.max(1, spec.impactTick() - gone), spec.durationTicks() - gone);
        } else if (combo.correct(payload.seq(), Move.LAUNCH, combo.hitIndex(), table)) {
            Doing.lifts(player);
            throwUp(Forms.living(player.level(), payload.foe())); // It landed here a moment before the player asked for it.
        }
    }

    private static boolean reaches(ServerPlayer player, LivingEntity foe) {
        return foe != null && AirStrikes.lifts(foe) && StrikeTargets.canStrike(player, foe) && !StrikeTargets.isFriend(player, foe)
                && Forms.away(player, foe) <= StrikeTargets.reach(player, SLACK + 3);
    }

    /** Whether the strike in progress moves this one by itself, in place of its knockback. */
    static boolean moves(Move move, LivingEntity target, boolean principal) {
        return (move == Move.LAUNCH ? principal : move.ofTheAir() && !target.onGround()) && AirStrikes.lifts(target);
    }

    static void move(ServerPlayer player, ComboState combo, LivingEntity target) {
        if (combo.move() == Move.LAUNCH) {
            throwUp(target);
            return;
        }
        boolean slam = combo.move() == Move.SLAM;
        double y = target.getDeltaMovement().y;
        send(target, slam ? Math.min(y, -AirString.THROWN_FALL) : AirString.lift(combo.hitIndex(), y));
        if (!slam) {
            target.resetFallDistance();
            CombatAttachments.data(player).heldFoe = target.getId();
        }
        Stagger.apply(target, Lift.HELD_HELPLESS);
    }

    /** The slam takes the player down before it lands: whoever they had up there comes down with them, and is there for it. */
    static void bringDown(ServerPlayer player) {
        LivingEntity target = Forms.living(player.level(), CombatAttachments.data(player).heldFoe);
        CombatAttachments.data(player).heldFoe = -1;
        if (target != null && !target.onGround() && AirStrikes.lifts(target) && Forms.away(player, target) <= StrikeTargets.reach(player, SLACK + 3)) {
            send(target, Math.min(target.getDeltaMovement().y, -AirString.SLAM_FALL));
        }
    }

    private static void throwUp(LivingEntity target) {
        send(target, Lift.THROW);
        Stagger.apply(target, Lift.HELPLESS);
    }

    /** Straight up or down: it stays in front of whoever strikes it. */
    private static void send(LivingEntity target, double y) {
        target.setDeltaMovement(new Vec3(0, y, 0));
        target.setOnGround(false);
        target.hasImpulse = true;
        target.hurtMarked = true;
    }
}
