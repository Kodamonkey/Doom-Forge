package dev.doomforge.sorcery;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/**
 * Spell sounds, shared by both sides: the caster's client plays the cast sound at once and the
 * server plays the same one for everyone else.
 */
public final class SorcerySounds {
    public static final SoundEvent REPULSION = SoundEvents.EVOKER_CAST_SPELL;
    public static final float REPULSION_VOLUME = 1.0F;
    public static final float REPULSION_PITCH = 0.6F;

    public static final SoundEvent BOLT_CAST = SoundEvents.ILLUSIONER_CAST_SPELL;
    public static final float BOLT_CAST_VOLUME = 0.8F;
    public static final float BOLT_CAST_PITCH = 1.5F;

    public static final SoundEvent BOLT_IMPACT = SoundEvents.SHULKER_BULLET_HIT;
    public static final float BOLT_IMPACT_VOLUME = 0.8F;
    public static final float BOLT_IMPACT_PITCH = 1.3F;

    private SorcerySounds() {
    }
}
