package dev.doomforge.mobility;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;

/** How a roll is heard: cloth, and the floor it goes over. */
public final class RollSounds {
    private static final float VOLUME = 0.35F;
    private static final float PITCH = 0.8F;
    /** What Minecraft plays its steps at. */
    private static final float STEP_VOLUME = 0.15F;

    private RollSounds() {
    }

    /** On the player's own client, for them; on the server, for everybody else. */
    public static void play(Player player) {
        Level level = player.level();
        BlockPos floor = player.getOnPos();
        SoundType step = level.getBlockState(floor).getSoundType(level, floor, player);
        play(player, SoundEvents.PLAYER_ATTACK_SWEEP, VOLUME, PITCH);
        play(player, step.getStepSound(), step.getVolume() * STEP_VOLUME, step.getPitch());
    }

    private static void play(Player player, SoundEvent sound, float volume, float pitch) {
        player.level().playSound(player, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }
}
