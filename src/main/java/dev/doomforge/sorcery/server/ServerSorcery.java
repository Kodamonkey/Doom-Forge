package dev.doomforge.sorcery.server;

import dev.doomforge.config.ServerConfig;
import dev.doomforge.anim.net.AnimNetwork;
import dev.doomforge.sorcery.SorceryAttachments;
import dev.doomforge.sorcery.SpellClips;
import dev.doomforge.sorcery.SorceryFacts;
import dev.doomforge.sorcery.core.AimCheck;
import dev.doomforge.sorcery.core.BoltMath;
import dev.doomforge.sorcery.core.CastDecision;
import dev.doomforge.sorcery.core.SorceryService;
import dev.doomforge.sorcery.core.SorceryState;
import dev.doomforge.sorcery.core.SorceryTuning;
import dev.doomforge.sorcery.core.Spell;
import dev.doomforge.sorcery.core.Vec;
import dev.doomforge.sorcery.net.SorceryAction;
import dev.doomforge.sorcery.net.SorceryRejectedPayload;
import dev.doomforge.sorcery.net.SorceryRequestPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** Server authority over sorcery: decides, charges, runs the spell and syncs the caster. */
public final class ServerSorcery {
    private ServerSorcery() {
    }

    /** Network entry point. Never throws on malformed input: bad values are ignored or clamped. */
    public static void onRequest(ServerPlayer player, SorceryRequestPayload payload) {
        SorceryAction action = payload.action();
        Spell spell = payload.spell();
        if (action == null || spell == null) {
            return;
        }
        switch (action) {
            case START_CHARGE -> {
                // Only the bolt charges. The mark is read and cleared by the bolt's CAST or by giving up;
                // a CAST without a fresh START_CHARGE is still capped by the real elapsed time.
                if (spell == Spell.BOLT) {
                    SorceryAttachments.charge(player).start = player.level().getGameTime();
                    AnimNetwork.show(player, SpellClips.charge(spell), SpellClips.offHand(player));
                }
            }
            case CANCEL_CHARGE -> {
                if (spell == Spell.BOLT) {
                    SorceryAttachments.charge(player).start = -1L;
                    AnimNetwork.stop(player, SpellClips.charge(spell));
                }
            }
            case CAST -> cast(player, spell, payload.chargeTicks(),
                    new Vec(payload.aimX(), payload.aimY(), payload.aimZ()));
        }
    }

    /**
     * Checks the rules with the server's own data and, if they pass, charges the essence and runs the
     * spell. Shared by the network handler and {@code /doomforge debug cast}. {@code chargeTicks} and
     * {@code aim} are claims: the charge is capped by the real time since START_CHARGE and the aim
     * falls back to the server's look when it is not finite, zero or too far off.
     */
    public static CastDecision cast(ServerPlayer player, Spell spell, int chargeTicks, Vec aim) {
        SorceryTuning tuning = ServerConfig.sorcery();
        int charge = 0;
        if (spell == Spell.BOLT) {
            SorceryAttachments.ChargeMark mark = SorceryAttachments.charge(player);
            charge = BoltMath.effectiveCharge(chargeTicks, mark.start, player.level().getGameTime(), tuning);
            mark.start = -1L;
        }
        Vec3 look = player.getViewVector(1.0F);
        Vec facing = AimCheck.resolve(aim, new Vec(look.x, look.y, look.z), tuning.aimToleranceDegrees());

        SorceryState state = SorceryAttachments.state(player);
        CastDecision decision = SorceryService.cast(spell, charge, state, SorceryFacts.read(player), tuning);
        if (!decision.accepted()) {
            PacketDistributor.sendToPlayer(player, new SorceryRejectedPayload(spell, decision.reason()));
            player.syncData(SorceryAttachments.STATE);
            AnimNetwork.stop(player, SpellClips.charge(spell));
            return decision;
        }
        AnimNetwork.show(player, SpellClips.cast(spell), SpellClips.offHand(player));
        switch (spell) {
            case BOLT -> SpellEffects.fireBolt(player, facing, BoltMath.damage(charge, tuning), tuning);
            case REPULSION -> SpellEffects.repulse(player, facing, tuning);
            case AEGIS -> {
                // The cone stays fixed along the resolved aim for the whole window.
                state.startAegis(facing, tuning);
                SpellEffects.raiseAegis(player, facing, tuning);
            }
            case FARNESS, CONVERGENCE -> {
            }
        }
        player.syncData(SorceryAttachments.STATE);
        return decision;
    }
}
