package dev.doomforge.sorcery;

import dev.doomforge.sorcery.core.ConvergenceMath;
import dev.doomforge.sorcery.core.ConvergenceMath.Phase;
import dev.doomforge.sorcery.core.ConvergenceTuning;
import java.util.List;
import javax.annotation.Nullable;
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

    /** Raising the aegis: a low metallic hum, pitched up. */
    public static final SoundEvent AEGIS_RAISE = SoundEvents.BEACON_ACTIVATE;
    public static final float AEGIS_RAISE_VOLUME = 0.8F;
    public static final float AEGIS_RAISE_PITCH = 1.6F;

    /** The aegis stopping a hit or turning a projectile back: a sharp shield clang. */
    public static final SoundEvent AEGIS_BLOCK = SoundEvents.SHIELD_BLOCK;
    public static final float AEGIS_BLOCK_VOLUME = 1.0F;
    public static final float AEGIS_BLOCK_PITCH = 1.4F;

    /** Raising and dropping Farness: the same breath, in and out. */
    public static final SoundEvent FARNESS_RAISE = SoundEvents.CONDUIT_ACTIVATE;
    public static final float FARNESS_RAISE_VOLUME = 0.5F;
    public static final float FARNESS_RAISE_PITCH = 0.6F;

    public static final SoundEvent FARNESS_DROP = SoundEvents.CONDUIT_DEACTIVATE;
    public static final float FARNESS_DROP_VOLUME = 0.5F;
    public static final float FARNESS_DROP_PITCH = 0.7F;

    /** Convergence leaving the hand: a dry crack. */
    public static final SoundEvent CONVERGENCE_CAST = SoundEvents.WARDEN_SONIC_BOOM;
    public static final float CONVERGENCE_CAST_VOLUME = 0.6F;
    public static final float CONVERGENCE_CAST_PITCH = 1.7F;

    public static final SoundEvent CONVERGENCE_PIERCE = SoundEvents.LIGHTNING_BOLT_IMPACT;
    public static final float CONVERGENCE_PIERCE_VOLUME = 0.5F;
    public static final float CONVERGENCE_PIERCE_PITCH = 1.8F;

    public static final SoundEvent CONVERGENCE_COLLAPSE = SoundEvents.WITHER_BREAK_BLOCK;
    public static final float CONVERGENCE_COLLAPSE_VOLUME = 0.7F;
    public static final float CONVERGENCE_COLLAPSE_PITCH = 0.6F;

    private static final Cue BLUE_LIGHT = new Cue(SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, 1.5F);
    private static final Cue RED_LIGHT = new Cue(SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, 0.75F);
    private static final Cue FUSION = new Cue(SoundEvents.BEACON_POWER_SELECT, 0.7F, 1.4F);
    private static final Cue FULL = new Cue(SoundEvents.BEACON_ACTIVATE, 0.6F, 1.9F);

    /** The light running up the blade, and leaving it: both low. */
    public static final Cue EDGE_LIGHT = new Cue(SoundEvents.RESPAWN_ANCHOR_CHARGE, 0.7F, 0.6F);
    public static final Cue EDGE_OUT = new Cue(SoundEvents.BEACON_DEACTIVATE, 0.5F, 0.7F);
    /** The cut leaving the blade, and going through somebody. */
    public static final List<Cue> CUT = List.of(new Cue(SoundEvents.TRIDENT_THROW.value(), 0.9F, 0.7F),
            new Cue(SoundEvents.AMETHYST_BLOCK_RESONATE, 0.8F, 1.3F));
    public static final Cue CUT_HIT = new Cue(SoundEvents.AMETHYST_CLUSTER_BREAK, 0.8F, 0.8F);

    /** A sound with its loudness and pitch. */
    public record Cue(SoundEvent sound, float volume, float pitch) {}

    /** What is heard at this tick of the charge, or null. */
    @Nullable
    public static Cue convergenceCue(int heldTicks, ConvergenceTuning t) {
        if (heldTicks == 0) {
            return BLUE_LIGHT;
        }
        if (heldTicks == t.fullTicks()) {
            return FULL;
        }
        if (heldTicks == t.fuseTicks()) {
            return FUSION;
        }
        return ConvergenceMath.phase(heldTicks, t) == Phase.SECOND_LIGHT
                && ConvergenceMath.phase(heldTicks - 1, t) == Phase.FIRST_LIGHT ? RED_LIGHT : null;
    }

    private SorcerySounds() {
    }
}
