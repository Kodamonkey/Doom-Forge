package dev.doomforge.rival;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

/** What is heard of the rivals besides their blows: Minecraft's own sounds with another pitch. */
final class RivalSounds {
    private static final int NAME_COLOR = 0xCFC9D8;

    private RivalSounds() {
    }

    /** It has seen this player: a deep tone, and its name. */
    static void greet(Rival rival, ServerPlayer player) {
        // Not a title: it would cover the rival itself.
        player.displayClientMessage(rival.getDisplayName().copy().withColor(NAME_COLOR), true);
        player.playNotifySound(SoundEvents.BELL_RESONATE, SoundSource.HOSTILE, 1.4F, 0.5F);
        player.playNotifySound(SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.HOSTILE, 0.8F, 0.5F);
    }

    /** Its posture is gone. */
    static void broken(LivingEntity rival) {
        play(rival, SoundEvents.SHIELD_BREAK, 1.2F, 0.55F);
        play(rival, SoundEvents.ANVIL_LAND, 0.5F, 0.6F);
    }

    static void shine(LivingEntity rival) {
        play(rival, SoundEvents.TRIDENT_RETURN, 0.9F, 1.9F);
        play(rival, SoundEvents.AMETHYST_BLOCK_CHIME, 1.2F, 1.6F);
    }

    static void dodge(LivingEntity rival) {
        play(rival, SoundEvents.PLAYER_ATTACK_SWEEP, 0.5F, 1.7F);
    }

    static void drawSword(LivingEntity rival) {
        play(rival, SoundEvents.ARMOR_EQUIP_NETHERITE.value(), 1, 0.8F);
        play(rival, SoundEvents.TRIDENT_RIPTIDE_1.value(), 0.35F, 1.8F);
    }

    static void play(LivingEntity rival, SoundEvent sound, float volume, float pitch) {
        rival.level().playSound(null, rival, sound, rival.getSoundSource(), volume, pitch);
    }
}
