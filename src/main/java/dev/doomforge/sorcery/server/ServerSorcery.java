package dev.doomforge.sorcery.server;

import dev.doomforge.config.ServerConfig;
import dev.doomforge.anim.net.AnimNetwork;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.CombatData;
import dev.doomforge.progress.Abilities;
import dev.doomforge.saga.Doing;
import dev.doomforge.sorcery.FarnessField;
import dev.doomforge.sorcery.SorceryAttachments;
import dev.doomforge.sorcery.SpellClips;
import dev.doomforge.sorcery.SorceryFacts;
import dev.doomforge.sorcery.core.AimCheck;
import dev.doomforge.sorcery.core.BoltMath;
import dev.doomforge.sorcery.core.CastDecision;
import dev.doomforge.sorcery.core.CastReject;
import dev.doomforge.sorcery.core.CastRules;
import dev.doomforge.sorcery.core.ConvergenceMath;
import dev.doomforge.sorcery.core.SorceryService;
import dev.doomforge.sorcery.core.SorceryState;
import dev.doomforge.sorcery.core.SorceryTuning;
import dev.doomforge.sorcery.core.Spell;
import dev.doomforge.sorcery.core.Vec;
import dev.doomforge.sorcery.net.SorceryAction;
import dev.doomforge.sorcery.net.SorceryRejectedPayload;
import dev.doomforge.sorcery.net.SorceryRequestPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.HumanoidArm;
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
        long now = player.level().getGameTime();
        switch (action) {
            case START_CHARGE -> {
                switch (spell) {
                    // The mark is read and cleared by the bolt's CAST or by giving up; a CAST without a
                    // fresh START_CHARGE is still capped by the real elapsed time.
                    case BOLT -> {
                        if (!Abilities.has(player, SorceryFacts.ability(spell))) {
                            refuse(player, spell, CastDecision.reject(CastReject.NOT_LEARNED));
                        } else if (!FarnessField.isUp(player)) { // No charging behind the barrier.
                            startCharge(player, spell, now);
                        }
                    }
                    case CONVERGENCE -> {
                        CastDecision decision = CastRules.mayStart(spell, SorceryAttachments.state(player),
                                SorceryFacts.read(player, spell), ServerConfig.sorcery());
                        if (decision.accepted()) {
                            startCharge(player, spell, now);
                        } else {
                            refuse(player, spell, decision);
                        }
                    }
                    case FARNESS -> cast(player, spell, 0, Vec.ZERO);
                    case AEGIS, REPULSION, ARCANE_EDGE -> {
                    }
                }
            }
            case CANCEL_CHARGE -> {
                if (spell == Spell.FARNESS) {
                    if (FarnessField.isUp(player)) {
                        ServerFarness.drop(player);
                        // Let go on purpose: the hand opens, as its own client already shows.
                        AnimNetwork.show(player, SpellClips.cast(spell), SpellClips.offHand(player));
                    }
                } else {
                    if (SorceryAttachments.charge(player).spell() == spell) {
                        SorceryAttachments.charge(player).clear();
                    }
                    AnimNetwork.stop(player, SpellClips.charge(spell));
                }
            }
            case CAST -> cast(player, spell, payload.chargeTicks(),
                    new Vec(payload.aimX(), payload.aimY(), payload.aimZ()));
            case CAST_ON_EDGE -> {
                if (spell == Spell.BOLT && ServerConfig.newCore()) {
                    CombatData data = CombatAttachments.data(player);
                    // Away from the contact of a strike it is a bolt like any other, which cuts and is seen.
                    int slack = ServerConfig.combat().serverSlackTicks();
                    boolean edge = data.combo.nearContact(now, slack);
                    CastDecision decision = cast(player, spell, payload.chargeTicks(),
                            new Vec(payload.aimX(), payload.aimY(), payload.aimZ()), !edge);
                    if (edge && decision.accepted()) {
                        data.combo.touched(now, slack);
                        data.seenCasts++; // This one does not cut the strike it leaves with.
                    }
                }
            }
        }
    }

    /**
     * Checks the rules with the server's own data and, if they pass, charges the essence and runs the
     * spell. Shared by the network handler and {@code /doomforge debug cast}. {@code chargeTicks} and
     * {@code aim} are claims: the charge is capped by the real time since START_CHARGE and the aim
     * falls back to the server's look when it is not finite, zero or too far off.
     */
    public static CastDecision cast(ServerPlayer player, Spell spell, int chargeTicks, Vec aim) {
        return cast(player, spell, chargeTicks, aim, true);
    }

    /** @param gesture whether the body shows it; not while the arms strike */
    private static CastDecision cast(ServerPlayer player, Spell spell, int chargeTicks, Vec aim, boolean gesture) {
        SorceryTuning tuning = ServerConfig.sorcery();
        int charge = effectiveCharge(player, spell, chargeTicks, tuning);
        Vec3 look = player.getViewVector(1.0F);
        Vec facing = AimCheck.resolve(aim, new Vec(look.x, look.y, look.z), tuning.aimToleranceDegrees());

        SorceryState state = SorceryAttachments.state(player);
        CastDecision decision = SorceryService.cast(spell, charge, state, SorceryFacts.read(player, spell), tuning);
        if (!decision.accepted()) {
            refuse(player, spell, decision);
            return decision;
        }
        SorceryAttachments.ChargeMark mark = SorceryAttachments.charge(player);
        if (spell == Spell.FARNESS || mark.spell() == Spell.CONVERGENCE) {
            // One spell in the hands: no charging behind the barrier, nor a sphere while doing something else.
            mark.clear();
            if (spell != Spell.FARNESS) {
                AnimNetwork.stop(player, SpellClips.charge(Spell.CONVERGENCE));
            }
        }
        boolean offHand = SpellClips.offHand(player);
        // Farness is a gesture that lasts: the one of its key being held.
        if (gesture) {
            AnimNetwork.show(player, spell == Spell.FARNESS ? SpellClips.charge(spell) : SpellClips.cast(spell), offHand);
        }
        switch (spell) {
            case BOLT -> SpellEffects.fireBolt(player, facing, BoltMath.damage(charge, tuning), tuning);
            case REPULSION -> SpellEffects.repulse(player, facing, tuning);
            case AEGIS -> {
                // The cone stays fixed along the resolved aim for the whole window.
                state.startAegis(facing, tuning);
                SpellEffects.raiseAegis(player, facing, tuning);
            }
            case FARNESS -> ServerFarness.raise(player, state);
            case ARCANE_EDGE -> ServerEdge.light(player, state, tuning);
            case CONVERGENCE -> SpellEffects.launchConvergence(player, facing, charge,
                    offHand != (player.getMainArm() == HumanoidArm.LEFT), tuning.convergence());
        }
        Doing.casts(player, spell);
        player.syncData(SorceryAttachments.STATE);
        return decision;
    }

    private static void startCharge(ServerPlayer player, Spell spell, long now) {
        SorceryAttachments.charge(player).begin(spell, now);
        AnimNetwork.show(player, SpellClips.charge(spell), SpellClips.offHand(player));
    }

    /** The charge the server believes. Spends the mark: each charge is good for one cast. */
    private static int effectiveCharge(ServerPlayer player, Spell spell, int claimed, SorceryTuning tuning) {
        if (spell != Spell.BOLT && spell != Spell.CONVERGENCE) {
            return 0;
        }
        SorceryAttachments.ChargeMark mark = SorceryAttachments.charge(player);
        long start = mark.startOf(spell);
        long now = player.level().getGameTime();
        mark.clear();
        return spell == Spell.BOLT ? BoltMath.effectiveCharge(claimed, start, now, tuning)
                : ConvergenceMath.effectiveHeld(claimed, start, now, tuning.chargeSlackTicks(), tuning.convergence());
    }

    private static void refuse(ServerPlayer player, Spell spell, CastDecision decision) {
        PacketDistributor.sendToPlayer(player, new SorceryRejectedPayload(spell, decision.reason()));
        player.syncData(SorceryAttachments.STATE);
        AnimNetwork.stop(player, SpellClips.charge(spell));
    }
}
