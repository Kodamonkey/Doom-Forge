package dev.doomforge.combat.server;

import dev.doomforge.anim.net.AnimNetwork;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.CombatClips;
import dev.doomforge.combat.CombatData;
import dev.doomforge.combat.CombatFacts;
import dev.doomforge.combat.CombatSounds;
import dev.doomforge.combat.CombatWeapons;
import dev.doomforge.combat.core.ComboEvent;
import dev.doomforge.combat.core.ComboTuning;
import dev.doomforge.combat.core.HitSpec;
import dev.doomforge.combat.core.PressResult;
import dev.doomforge.combat.net.ComboPressPayload;
import dev.doomforge.combat.net.ComboRejectedPayload;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.sorcery.FarnessField;
import dev.doomforge.sorcery.SorceryAttachments;
import dev.doomforge.sorcery.core.SorceryTuning;
import dev.doomforge.sorcery.core.Spell;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Server authority over the combo: runs the same rules as the client and lands the hits (design 11.2). */
public final class ServerCombat {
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
        SorceryAttachments.charge(player).clear();
        PressResult result = data.combo.press(now, payload.seq(), payload.startOver(),
                CombatFacts.read(player, holdingSpell(player, now)), CombatWeapons.tuning(player), true);
        if (result == PressResult.IGNORED) {
            reject(player, payload.seq());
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
                        break;
                    }
                    // Attacking gives up what is left of the dash's i-frames (design 7.3).
                    MobilityAttachments.state(player).endIFrames(now);
                    // Everyone watching this player, but not the player, whose client already plays it.
                    HitSpec spec = tuning.hit(e.hit());
                    AnimNetwork.show(player, CombatClips.hit(e.hit()), spec.impactTick(), spec.durationTicks());
                }
                case IMPACT -> {
                    // playSound(player, ...) excludes that player: they hear it from client prediction.
                    player.level().playSound(player, player.getX(), player.getY(), player.getZ(),
                            CombatSounds.SLASH, SoundSource.PLAYERS, CombatSounds.SLASH_VOLUME,
                            CombatSounds.slashPitch(e.hit(), data.seenKind));
                    StrikeExecutor.strike(player, e.hit(), tuning);
                }
                case CANCELLED -> {
                    AnimNetwork.stop(player, CombatClips.hit(e.hit()));
                    // Usually the client cut it too, and ignores this; a stun may only be known here.
                    reject(player, e.seq());
                }
                case DROPPED -> reject(player, e.seq());
                case ENDED -> {
                }
            }
        }
    }

    private static void applyCuts(ServerPlayer player, CombatData data) {
        data.applyCuts(MobilityAttachments.state(player).lastDashStart(),
                SorceryAttachments.state(player).castCount(), SorceryAttachments.charge(player).count(),
                CombatWeapons.kind(player.getMainHandItem()));
    }

    /** A cancelled charge may tell the server nothing: its mark counts until the next press or until it is too old. */
    private static boolean holdingSpell(ServerPlayer player, long now) {
        if (FarnessField.isUp(player)) {
            return true;
        }
        SorceryAttachments.ChargeMark mark = SorceryAttachments.charge(player);
        if (mark.spell() == null) {
            return false;
        }
        SorceryTuning tuning = ServerConfig.sorcery();
        int longest = mark.spell() == Spell.CONVERGENCE ? tuning.convergence().cancelTicks() : tuning.boltCancelTicks();
        return now - mark.startOf(mark.spell()) <= longest + tuning.chargeSlackTicks();
    }
}
