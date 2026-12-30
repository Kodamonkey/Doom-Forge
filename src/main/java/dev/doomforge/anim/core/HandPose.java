package dev.doomforge.anim.core;

import java.util.EnumMap;
import java.util.Map;

/** How the hand that makes a gesture is held at one moment. Angles as {@link FpPart} explains. */
public final class HandPose {
    /** The curl of a hand that does nothing: more and more towards the pinky. */
    private static final Map<FpPart, PartPose> REST = new EnumMap<>(Map.of(
            FpPart.THUMB, curl(20), FpPart.INDEX, curl(16), FpPart.MIDDLE, curl(22), FpPart.RING, curl(28),
            FpPart.PINKY, curl(34)));

    private final PartPose arm;
    private final Map<FpPart, PartPose> parts = new EnumMap<>(FpPart.class);

    private HandPose(PartPose arm) { this.arm = arm; }

    /**
     * What the clip shows now, whole from its first moment: the hand comes in from out of view, so there is
     * no earlier pose to blend from.
     *
     * @param side the arm track to take: the right one, or the left one for the other hand
     */
    public static HandPose at(ClipPlayback clip, FpPart side, double now) {
        HandPose hand = new HandPose(pose(clip, side, now));
        for (FpPart part : FpPart.values()) {
            if (part.ordinal() >= FpPart.WRIST.ordinal()) hand.parts.put(part, pose(clip, part, now));
        }
        return hand;
    }

    /** The same of a hand that goes from one clip to the next: {@link HandView}. */
    public static HandPose at(HandView view, FpPart side, double now) {
        Seen arm = view.of(side, now);
        // On its way out of view it goes with the pose it has, and not towards none.
        HandPose hand = new HandPose(arm.share() <= 0 ? PartPose.ZERO : PartPose.ZERO.plus(arm.add(), 1 / arm.share()));
        for (FpPart part : FpPart.values()) {
            if (part.ordinal() < FpPart.WRIST.ordinal()) continue;
            Seen shown = view.of(part, now);
            hand.parts.put(part, shown.add().plus(REST.getOrDefault(part, PartPose.ZERO), 1 - shown.share()));
        }
        return hand;
    }

    private static PartPose pose(ClipPlayback clip, FpPart part, double now) {
        return clip.sampleFirstPerson(part, now).map(ClipPlayback.Sample::pose)
                .orElse(REST.getOrDefault(part, PartPose.ZERO));
    }

    public PartPose arm() { return arm; }

    /** The wrist or a finger. */
    public PartPose get(FpPart part) { return parts.get(part); }

    private static PartPose curl(float degrees) { return new PartPose(degrees, 0, 0, 0, 0, 0); }
}
