package dev.doomforge.mobility.server;

import dev.doomforge.anim.net.AnimNetwork;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.mobility.FactsReader;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.mobility.MobilityClips;
import dev.doomforge.mobility.core.DashMath;
import dev.doomforge.mobility.core.Decision;
import dev.doomforge.mobility.core.Dir;
import dev.doomforge.mobility.core.Heading;
import dev.doomforge.mobility.core.MobilityMove;
import dev.doomforge.mobility.core.MobilityService;
import dev.doomforge.mobility.core.MobilityState;
import dev.doomforge.mobility.net.MobilityRejectedPayload;
import dev.doomforge.stamina.Stamina;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.network.PacketDistributor;

/** Server authority over mobility requests (design 7.4). */
public final class ServerMobility {
    private ServerMobility() {
    }

    public static Decision request(ServerPlayer player, MobilityMove move, Dir dir, int flight) {
        Dir clean = DashMath.sanitize((float) dir.x(), (float) dir.z());
        MobilityState state = MobilityAttachments.state(player);
        Decision decision = MobilityService.request(move, state, FactsReader.read(player), ServerConfig.tuning(),
                amount -> Stamina.spend(player, amount));
        if (!decision.accepted()) {
            // The client already took the cost off its own bar.
            Stamina.sync(player);
            PacketDistributor.sendToPlayer(player, new MobilityRejectedPayload(
                    move, decision.reason(), flight, state.airJumpsUsed(), state.airDashesUsed()));
            return decision;
        }
        player.resetFallDistance();
        if (move == MobilityMove.DOUBLE_JUMP) {
            AnimNetwork.show(player, MobilityClips.DOUBLE_JUMP, false);
        } else {
            int push = ServerConfig.tuning().dashTicks();
            AnimNetwork.show(player, MobilityClips.dash(Heading.of(player.getYRot(), clean)), push,
                    MobilityClips.dashDuration(push));
        }
        // playSound(player, ...) excludes that player: they hear it from client prediction.
        // sendParticles reaches every nearby player, including this one.
        if (player.level() instanceof ServerLevel level) {
            if (move == MobilityMove.DOUBLE_JUMP) {
                level.playSound(player, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.PHANTOM_FLAP, SoundSource.PLAYERS, 0.4F, 1.5F);
                level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY(), player.getZ(),
                        6, 0.2, 0.05, 0.2, 0.02);
            } else {
                level.playSound(player, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.6F, 1.4F);
                level.sendParticles(ParticleTypes.POOF,
                        player.getX() - clean.x() * 0.6, player.getY() + 0.5, player.getZ() - clean.z() * 0.6,
                        8, 0.2, 0.3, 0.2, 0.02);
            }
        }
        return decision;
    }
}
