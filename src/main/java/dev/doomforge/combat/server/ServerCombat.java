package dev.doomforge.combat.server;

import dev.doomforge.anim.net.AnimNetwork;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.CombatClips;
import dev.doomforge.combat.CombatData;
import dev.doomforge.combat.CombatFacts;
import dev.doomforge.combat.CombatSounds;
import dev.doomforge.combat.CombatWeapons;
import dev.doomforge.combat.Openings;
import dev.doomforge.combat.core.ComboEvent;
import dev.doomforge.combat.core.ComboState;
import dev.doomforge.combat.core.ComboTuning;
import dev.doomforge.combat.core.CriticalTuning;
import dev.doomforge.combat.core.HitSpec;
import dev.doomforge.combat.core.PressResult;
import dev.doomforge.combat.net.ComboPressPayload;
import dev.doomforge.combat.net.ComboRejectedPayload;
import dev.doomforge.combat.net.CriticalPayload;
import dev.doomforge.combat.net.GuardOutcomePayload;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.progress.Abilities;
import dev.doomforge.progress.core.Ability;
import dev.doomforge.sorcery.FarnessField;
import dev.doomforge.sorcery.SorceryAttachments;
import dev.doomforge.sorcery.SpellHands;
import dev.doomforge.sorcery.core.SorceryTuning;
import dev.doomforge.sorcery.core.Spell;
import dev.doomforge.stamina.Stamina;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Server authority over the combo: runs the same rules as the client and lands the hits (design 11.2). */
public final class ServerCombat {
    /** Blocks further that somebody open may be here than where the client saw them. */
    private static final double OPENING_SLACK = 0.5;

    private ServerCombat() {
    }

    /** Network entry point. */
    public static void onPress(ServerPlayer player, ComboPressPayload payload) {
        player.resetLastActionTime();
        long now = player.level().getGameTime();
        CombatData data = CombatAttachments.data(player);
        applyCuts(player, data);
        // The client never sends a press while it charges, and tells nobody when it cancels a charge:
        // a press means that the charge is over.
        if (!SpellHands.leaveSwordFree(SorceryAttachments.charge(player).spell())) {
            SorceryAttachments.charge(player).clear();
        }
        PressResult result = data.combo.press(now, payload.seq(), payload.startOver(),
                CombatFacts.read(player, holdingSpell(player, now)), CombatWeapons.tuning(player), true);
        if (result == PressResult.IGNORED) {
            reject(player, payload.seq());
        }
    }

    /** Network entry point: the attack button was still down when a hit ended, with the streak full. */
    public static void onCritical(ServerPlayer player, CriticalPayload payload) {
        player.resetLastActionTime();
        CombatData data = CombatAttachments.data(player);
        applyCuts(player, data);
        CriticalTuning critical = ServerGuard.critical(player);
        if (!earnsCritical(player, data, critical) || !Stamina.state(player).covers(critical.cost() - Stamina.late())) {
            reject(player, payload.seq());
            Stamina.sync(player); // The client already took the cost off its own bar.
            return;
        }
        // This press came earlier and may have started already.
        data.combo.cancelSeq(payload.instead());
        data.combo.requestCritical(critical.hit(), payload.seq());
    }

    /**
     * Someone stopped this player's blow by hand: it goes no further, the next one is the first of the combo and it
     * takes longer to come. A parry holds the player besides, without guard; the dash is always free.
     */
    static void recoil(ServerPlayer player, int ticks, boolean parried) {
        long now = player.level().getGameTime();
        CombatData data = CombatAttachments.data(player);
        int seq = data.combo.active() ? data.combo.activeSeq() : ComboState.NO_PRESS;
        data.combo.interrupt(now, ticks);
        if (parried) {
            data.guard.breakFor(now, ticks);
        }
        AnimNetwork.show(player, parried ? CombatClips.REELING : CombatClips.BOUNCE, false);
        PacketDistributor.sendToPlayer(player, new GuardOutcomePayload(
                parried ? GuardOutcomePayload.Outcome.CUT : GuardOutcomePayload.Outcome.BOUNCED, ticks, seq));
    }

    /** Tells the player and everyone watching how long the streak is. */
    static void showStreak(ServerPlayer player) {
        int hits = CombatAttachments.data(player).streak.hits();
        if (CombatAttachments.streak(player) != hits) {
            player.setData(CombatAttachments.STREAK, hits);
        }
    }

    private static void reject(ServerPlayer player, int seq) {
        PacketDistributor.sendToPlayer(player, new ComboRejectedPayload(seq));
    }

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        long now = player.level().getGameTime();
        ComboTuning tuning = CombatWeapons.tuning(player);
        CombatData data = CombatAttachments.data(player);
        applyCuts(player, data);
        List<ComboEvent> events =
                data.combo.tick(now, CombatFacts.read(player, holdingSpell(player, now)), tuning, true);
        for (ComboEvent e : events) {
            switch (e.type()) {
                case STARTED -> {
                    // Already cut by a dash or a spell, whose clip everyone else is watching.
                    if (ComboEvent.cancelled(events, e.seq())) {
                        if (e.critical()) {
                            Stamina.sync(player); // It was never paid for here.
                        }
                        break;
                    }
                    if (e.critical() && !payCritical(player, data)) {
                        Stamina.sync(player);
                        data.combo.cancelSeq(e.seq());
                        break;
                    }
                    // Attacking gives up what is left of the dash's i-frames (design 7.3).
                    MobilityAttachments.state(player).endIFrames(now);
                    // Everyone watching this player, but not the player, whose client already plays it.
                    HitSpec spec = data.combo.hit();
                    AnimNetwork.show(player, CombatClips.hit(e.hit()), spec.impactTick(), spec.durationTicks());
                }
                case IMPACT -> {
                    if (!ServerConfig.newCore()) {
                        slash(player, e.hit(), data);
                    }
                    land(player, data, e.hit(), tuning, now);
                }
                case CANCELLED -> {
                    AnimNetwork.stop(player, CombatClips.hit(e.hit()));
                    // Usually the client cut it too, and ignores this; a stun may only be known here.
                    reject(player, e.seq());
                }
                case DROPPED -> {
                    reject(player, e.seq());
                    if (e.critical()) {
                        Stamina.sync(player); // It was never paid for here.
                    }
                }
                case ENDED -> {
                }
            }
        }
        if (CombatSounds.whistles(data.combo, now)) {
            slash(player, data.combo.hitIndex(), data);
        }
        data.streak.tick(now, ServerGuard.critical(player));
        showStreak(player);
        ServerGuard.tick(player);
    }

    /** The streak and the stamina go when it starts, and do not come back if it misses. */
    private static boolean payCritical(ServerPlayer player, CombatData data) {
        CriticalTuning critical = ServerGuard.critical(player);
        if (!earnsCritical(player, data, critical) || !Stamina.spend(player, critical.cost())) {
            return false;
        }
        data.streak.lose();
        showStreak(player);
        return true;
    }

    /** With the streak full, or for nothing against somebody open. */
    private static boolean earnsCritical(ServerPlayer player, CombatData data, CriticalTuning critical) {
        return data.streak.charged(critical) || Openings.before(player, OPENING_SLACK) != null;
    }

    private static void land(ServerPlayer player, CombatData data, int hit, ComboTuning tuning, long now) {
        CriticalTuning critical = ServerGuard.critical(player);
        StrikeExecutor.Landed landed = StrikeExecutor.strike(player, hit, data.combo.hit(), tuning, critical);
        if (landed.hurt()) {
            Trophies.connected(player);
        }
        if (!landed.turnedBack()) {
            Trophies.swung(player, hit);
        }
        if (hit == ComboState.CRITICAL) {
            if (landed.hurt() && Abilities.has(player, Ability.DEEP_FINISH)) {
                Stamina.restore(player, critical.deepStamina());
            }
        } else if (landed.rival()) {
            data.streak.connect(now, critical);
            showStreak(player);
        }
    }

    /** The player does not get it: their client already played it. */
    private static void slash(ServerPlayer player, int hit, CombatData data) {
        player.level().playSound(player, player.getX(), player.getY(), player.getZ(), CombatSounds.SLASH,
                SoundSource.PLAYERS, CombatSounds.SLASH_VOLUME, CombatSounds.slashPitch(hit, data.seenKind));
    }

    private static void applyCuts(ServerPlayer player, CombatData data) {
        data.applyCuts(MobilityAttachments.state(player).lastDashStart(),
                SorceryAttachments.state(player).castCount(), SorceryAttachments.charge(player).count(),
                CombatWeapons.kind(player.getMainHandItem()));
    }

    /** A cancelled charge may tell the server nothing: its mark counts until the next press or until it is too old. */
    static boolean holdingSpell(ServerPlayer player, long now) {
        if (FarnessField.isUp(player)) {
            return true;
        }
        SorceryAttachments.ChargeMark mark = SorceryAttachments.charge(player);
        if (mark.spell() == null || SpellHands.leaveSwordFree(mark.spell())) {
            return false;
        }
        SorceryTuning tuning = ServerConfig.sorcery();
        int longest = mark.spell() == Spell.CONVERGENCE ? tuning.convergence().cancelTicks() : tuning.boltCancelTicks();
        return now - mark.startOf(mark.spell()) <= longest + tuning.chargeSlackTicks();
    }
}
