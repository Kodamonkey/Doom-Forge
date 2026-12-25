package dev.doomforge.mobility.client;

import dev.doomforge.config.ServerConfig;
import dev.doomforge.mobility.FactsReader;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.mobility.core.DashMath;
import dev.doomforge.mobility.core.Dir;
import dev.doomforge.mobility.core.Flag;
import dev.doomforge.mobility.core.Glide;
import dev.doomforge.mobility.core.MobilityFacts;
import dev.doomforge.mobility.core.MobilityMove;
import dev.doomforge.mobility.core.MobilityRules;
import dev.doomforge.mobility.core.MobilityState;
import dev.doomforge.mobility.core.MobilityTuning;
import dev.doomforge.mobility.core.MovesTuning;
import dev.doomforge.mobility.core.RejectReason;
import dev.doomforge.mobility.net.GlideEndPayload;
import dev.doomforge.stamina.Stamina;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** The local player's ash glide: when the wings open and close, and how they carry. Driven by {@link ClientMobility}. */
final class ClientGlide {
    private static final int RETRY = 5;

    /** The jump key now held was pressed in the air: held since the ground, it only means to keep jumping. */
    private boolean pressedInAir;
    /** The server closed the wings for a reason that may pass: ticks until they try again. */
    private int wait;
    /** Or for one that will not: not again until the key is let go. */
    private boolean refused;
    /** The server believes the wings are open. */
    private boolean told;

    void reset() {
        pressedInAir = false;
        refused = false;
        wait = 0;
        told = false;
    }

    /**
     * Once per tick, after the other moves had their chance with the key.
     *
     * @param busy something else moves the player: a dash
     */
    void tick(LocalPlayer player, MobilityFacts facts, boolean pressed, boolean held, boolean busy) {
        if (!held || facts.has(Flag.GROUNDED)) {
            pressedInAir = false;
            refused = false;
        } else if (pressed) {
            pressedInAir = true;
        }
        if (wait > 0) {
            wait--;
        }
        MobilityState state = MobilityAttachments.state(player);
        MobilityTuning tuning = ServerConfig.tuning();
        boolean wanted = pressedInAir && !refused && wait == 0 && !busy && !FactsReader.stuckInBlock(player);
        if (state.gliding()) {
            if (!wanted || !MobilityRules.keepsGliding(facts, facts.has(Flag.STRIKING))
                    || !Stamina.state(player).spend(tuning.moves().glideCostPerTick(), ServerConfig.stamina())) {
                state.stopGliding();
            }
        } else if (wanted && Glide.falling(player.getDeltaMovement().y, tuning.moves())
                && MobilityRules.jumpSpent(state, facts, tuning)) {
            told |= ClientMobility.tryMove(player, MobilityMove.GLIDE, Dir.ZERO, facts);
        }
        if (state.gliding()) {
            player.resetFallDistance();
        } else if (told) {
            told = false;
            PacketDistributor.sendToServer(new GlideEndPayload());
        }
    }

    void onRefused(LocalPlayer player, RejectReason reason) {
        MobilityState state = MobilityAttachments.state(player);
        if (state.gliding()) {
            state.stopGliding();
            if (reason == RejectReason.BAD_STATE) {
                wait = RETRY;
            } else {
                refused = true;
            }
        }
    }

    /**
     * Sets the velocity for this tick. With no key held the wings go on where the player looks.
     *
     * @param input    where the keys point, of any length, or zero
     * @param airAccel what Minecraft adds this tick for them
     */
    static void carry(LocalPlayer player, Dir input, double airAccel) {
        MovesTuning t = ServerConfig.tuning().moves();
        Vec3 v = player.getDeltaMovement();
        double y = Glide.sink(v.y, t.glideFall());
        if (player.hurtTime > 0) { // A blow still pushes.
            player.setDeltaMovement(v.x, y, v.z);
            return;
        }
        double length = Math.hypot(input.x(), input.z());
        Dir to = length < 1.0E-6 ? DashMath.direction(player.getYRot(), 1, 0)
                : new Dir(input.x() / length, input.z() / length);
        Dir w = Glide.steer(v.x, v.z, to, t.glideSpeed(), airAccel);
        player.setDeltaMovement(w.x(), y, w.z());
    }
}
