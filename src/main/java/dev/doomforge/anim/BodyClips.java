package dev.doomforge.anim;

import dev.doomforge.anim.core.Blend;
import dev.doomforge.anim.core.BodyHalf;
import dev.doomforge.combat.CombatClips;
import dev.doomforge.mobility.MobilityClips;
import dev.doomforge.twinblades.TwinBladesClips;

/** What each animation is for, by its name: both sides know it without reading the file. */
public final class BodyClips {
    private BodyClips() {
    }

    /** Whose clip it is. A plunge is one for the feet: the hands have nothing of their own while it lasts. */
    public static BodyHalf half(String clip) {
        return MobilityClips.isFeet(clip) || clip.equals(CombatClips.PLUNGE) || clip.equals(CombatClips.PLUNGE_LANDING)
                ? BodyHalf.FEET : BodyHalf.HANDS;
    }

    /** How the body goes from whatever it was doing to this clip. */
    public static Blend blend(String clip) {
        if (clip.equals(MobilityClips.GLIDE) || MobilityClips.isSlide(clip) || clip.equals(MobilityClips.LEDGE)
                || clip.equals(MobilityClips.CLIMB_UP)) return Blend.STANCE;
        if (half(clip) == BodyHalf.FEET) return Blend.LEAP;
        if (clip.equals(CombatClips.REELING) || clip.equals(CombatClips.BOUNCE)) return Blend.REACTION;
        for (int hit = 0; hit < 3; hit++) {
            if (clip.equals(TwinBladesClips.twin(hit))) return Blend.LIGHT_STRIKE;
        }
        return CombatClips.isStrike(clip) ? Blend.STRIKE : Blend.DEFENSE;
    }
}
