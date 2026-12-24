package dev.doomforge.combat;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/** The slash heard on every combo hit, whether or not it connects. */
public final class CombatSounds {
    public static final SoundEvent SLASH = SoundEvents.PLAYER_ATTACK_SWEEP;
    public static final float SLASH_VOLUME = 0.6F;
    private static final float[] SLASH_PITCH = {1.0F, 1.1F, 0.9F};

    private CombatSounds() {
    }

    /** Each hit of the combo has its own pitch. */
    public static float slashPitch(int hit) {
        return SLASH_PITCH[Math.floorMod(hit, SLASH_PITCH.length)];
    }
}
