package dev.doomforge.combat;

import dev.doomforge.combat.core.WeaponKind;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/** The slash heard on every combo hit, whether or not it connects. */
public final class CombatSounds {
    public static final SoundEvent SLASH = SoundEvents.PLAYER_ATTACK_SWEEP;
    public static final float SLASH_VOLUME = 0.6F;
    private static final float[] SLASH_PITCH = {1.0F, 1.1F, 0.9F};

    private CombatSounds() {
    }

    /** Each hit of the combo has its own pitch; a heavy blade sounds deeper and a light one sharper. */
    public static float slashPitch(int hit, WeaponKind kind) {
        float weight = switch (kind) {
            case NORMAL -> 1.0F;
            case HEAVY -> 0.7F;
            case LIGHT -> 1.35F;
        };
        return weight * SLASH_PITCH[Math.floorMod(hit, SLASH_PITCH.length)];
    }
}
