package dev.doomforge.deep;

import dev.doomforge.config.DeepConfig;
import dev.doomforge.progress.DeepGate;
import java.util.Optional;
import java.util.Set;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;

/** Down to the hall and back. */
final class DeepDoor implements DeepGate {
    @Override
    public Component invitation(Player player) {
        int echo = DeepConfig.echo().level(DeepAttachments.of(player).victories());
        return echo == 0 ? Component.translatable("screen.doomforge.descend.vhal")
                : Component.translatable("screen.doomforge.descend.echo", Math.round((DeepConfig.echo().health(echo) - 1) * 100),
                        Math.round((DeepConfig.echo().harm(echo) - 1) * 100));
    }

    @Override
    public Optional<Component> refusal(ServerPlayer player) {
        if (!DeepConfig.enabled() || player.server.getLevel(Hall.DEEP) == null) {
            return DeepGate.super.refusal(player);
        }
        if (player.level().getDifficulty() == Difficulty.PEACEFUL) {
            return Optional.of(Component.translatable("refused.doomforge.deep_peaceful"));
        }
        if (DeepHall.busy()) {
            return Optional.of(Component.translatable("refused.doomforge.deep_busy"));
        }
        return Optional.empty();
    }

    @Override
    public void descend(ServerPlayer player) {
        ServerLevel deep = player.server.getLevel(Hall.DEEP);
        if (deep == null) {
            return;
        }
        DeepHall.makeRoom(player);
        DeepAttachments.of(player).cameFrom(player);
        player.stopRiding();
        player.stopFallFlying();
        player.resetFallDistance();
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_DEACTIVATE,
                SoundSource.PLAYERS, 1, 0.5F);
        // The floor has to be there before anybody stands on it.
        Hall.build(deep);
        toEdge(player, deep);
    }

    /** Where everybody comes in, looking at the anvil. */
    static void toEdge(ServerPlayer player, ServerLevel deep) {
        player.stopRiding();
        player.setDeltaMovement(Vec3.ZERO);
        player.resetFallDistance();
        player.teleportTo(deep, Hall.ARRIVAL.x, Hall.ARRIVAL.y, Hall.ARRIVAL.z, Set.of(), 180, 0);
        deep.playSound(null, Hall.ARRIVAL.x, Hall.ARRIVAL.y, Hall.ARRIVAL.z, SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(),
                SoundSource.PLAYERS, 1, 0.6F);
    }

    /** To the forge they came from; or, if they came some other way, to where they would wake up after dying. */
    static void goBack(ServerPlayer player) {
        DeepDeeds deeds = DeepAttachments.of(player);
        ServerLevel to = deeds.fromLevel() == null ? null : player.server.getLevel(deeds.fromLevel());
        player.resetFallDistance();
        if (to != null && !Hall.is(to)) {
            Vec3 at = deeds.from();
            player.teleportTo(to, at.x, at.y, at.z, Set.of(), deeds.fromYaw(), 0);
        } else {
            DimensionTransition home = player.findRespawnPositionAndUseSpawnBlock(true, DimensionTransition.DO_NOTHING);
            if (Hall.is(home.newLevel())) {
                home = new DimensionTransition(player.server.overworld(), player.server.overworld().getSharedSpawnPos().getBottomCenter(),
                        Vec3.ZERO, 0, 0, DimensionTransition.DO_NOTHING);
            }
            player.teleportTo(home.newLevel(), home.pos().x, home.pos().y, home.pos().z, Set.of(), home.yRot(), home.xRot());
        }
        Entity there = player;
        there.level().playSound(null, there.getX(), there.getY(), there.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.8F, 1);
    }
}
