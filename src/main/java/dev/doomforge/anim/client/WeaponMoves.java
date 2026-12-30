package dev.doomforge.anim.client;

import dev.doomforge.anim.core.ClipPlayback;
import dev.doomforge.anim.core.FpPart;
import dev.doomforge.anim.core.HandView;
import dev.doomforge.anim.core.PartPose;
import dev.doomforge.anim.core.Seen;

/**
 * What moves a weapon and its arm in the player's own view: the clip being played, or with the new core whatever its
 * {@link HandView} shows on the way from one clip to the next.
 */
public interface WeaponMoves {
    /**
     * @param add   how far from where Minecraft holds it, as it is to be added
     * @param share how much a clip shows, 0 to 1
     */
    record Shown(PartPose add, float share) {
        static final Shown NOTHING = new Shown(PartPose.ZERO, 0);
    }

    /** @param part {@link FpPart#RIGHT_ARM} for the arm or {@link FpPart#ITEM} for the weapon, whichever hand it is */
    Shown at(FpPart part, double now);

    /** The clip being played, or null if only what is left of one shows. */
    ClipPlayback clip();

    /** No earlier moment can be asked for. */
    double since();

    /** @param second the hand of the other one of two weapons */
    static WeaponMoves of(ClipPlayback clip, boolean second) {
        return clip == null ? null : new WeaponMoves() {
            @Override
            public Shown at(FpPart part, double now) {
                return (second ? clip.sampleSecondHand(part, now) : clip.sampleFirstPerson(part, now))
                        .map(s -> new Shown(PartPose.ZERO.plus(s.pose(), s.weight()), s.weight())).orElse(Shown.NOTHING);
            }

            @Override
            public ClipPlayback clip() {
                return clip;
            }

            @Override
            public double since() {
                return Double.NEGATIVE_INFINITY;
            }
        };
    }

    /** Null if nothing is left of any clip at this moment. */
    static WeaponMoves of(HandView view, boolean second, double now) {
        return view.still(now) ? null : new WeaponMoves() {
            @Override
            public Shown at(FpPart part, double when) {
                Seen seen = second ? view.ofSecond(part, when) : view.of(part, when);
                return new Shown(seen.add(), seen.share());
            }

            @Override
            public ClipPlayback clip() {
                return view.playing().orElse(null);
            }

            @Override
            public double since() {
                return view.since();
            }
        };
    }
}
