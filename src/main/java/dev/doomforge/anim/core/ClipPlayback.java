package dev.doomforge.anim.core;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

/**
 * One clip being played: where it is, and how strongly it shows while it fades in and out. Times are
 * ticks plus the partial tick, as doubles: after many hours a float cannot hold the fraction.
 */
public final class ClipPlayback {
    public static final int FADE_IN_TICKS = 1;
    public static final int FADE_OUT_TICKS = 3;
    /** A clip that owns the whole body gives the legs back to a moving player in this long, after its contact. */
    private static final float RECOVERY_TICKS = 3;

    private final Clip clip;
    private final double startTick;
    private final int targetContact;
    private final int targetDuration;
    /** Ticks of a loop that went by before it was resumed. */
    private final float skipped;
    /** What the previous clip was showing when this one started; the fade-in leaves from there. */
    private final Map<Part, Sample> from = new EnumMap<>(Part.class);
    private final Map<FpPart, Sample> fromFirstPerson = new EnumMap<>(FpPart.class);
    /** How much of the legs the previous clip owned when this one started, or -1 if nothing was showing. */
    private final float fromLegs;
    /** Ticks after the start at which the pose freezes and the fade-out begins. */
    private float endElapsed;

    /** How a part looks now; {@code weight} goes from 0 (the game's pose) to 1 (the clip's). */
    public record Sample(PartPose pose, Mode mode, float weight) {}

    /**
     * @param targetContact  tick after the start on which the clip's contact must fall
     * @param targetDuration ticks the clip must take; ignored by a loop, which lasts until {@link #stop}
     * @param previous       the clip this one replaces, or null; its pose blends into the new one
     */
    public ClipPlayback(Clip clip, double startTick, int targetContact, int targetDuration, ClipPlayback previous) {
        this(clip, startTick, targetContact, targetDuration, previous, false, 0f);
    }

    /** Like the constructor, for a clip made by the opposite hand of the one that made {@code previous}. */
    public static ClipPlayback onTheOtherSide(Clip clip, double startTick, int targetContact, int targetDuration,
            ClipPlayback previous) {
        return new ClipPlayback(clip, startTick, targetContact, targetDuration, previous, true, 0f);
    }

    private ClipPlayback(Clip clip, double startTick, int targetContact, int targetDuration, ClipPlayback previous,
            boolean otherSide, float skipped) {
        this.skipped = skipped;
        this.clip = clip;
        this.startTick = startTick;
        this.targetContact = targetContact;
        this.targetDuration = targetDuration;
        this.endElapsed = clip.loop() ? Float.POSITIVE_INFINITY : targetDuration;
        this.fromLegs = previous == null || previous.finished(startTick) ? -1 : previous.ownedLegs(startTick);
        if (previous != null) {
            for (Part part : Part.values()) {
                // A clip shown in a mirror has to leave from the mirror image of what is on screen.
                previous.sample(otherSide ? part.mirror() : part, startTick).ifPresent(s -> from.put(part,
                        otherSide ? new Sample(s.pose().mirrored(), s.mode(), s.weight()) : s));
            }
            if (!otherSide) { // In first person it is another hand, with nothing to blend from.
                takeFirstPerson(previous, startTick);
            }
        }
    }

    /** Makes the first-person view leave from what this other clip shows there, and not from the clip replaced. */
    public void takeFirstPerson(ClipPlayback previous, double now) {
        fromFirstPerson.clear();
        for (FpPart part : FpPart.values()) {
            previous.sampleFirstPerson(part, now).ifPresent(s -> fromFirstPerson.put(part, s));
        }
    }

    public Clip clip() { return clip; }

    /**
     * This loop again after another clip cut in, as far along as if it had gone on all the time. The first-person
     * view kept showing it meanwhile, unless what cut in was a gesture too, so there it does not fade in again.
     *
     * @param otherSide the interruption was made by the opposite hand
     */
    public ClipPlayback resumed(double now, ClipPlayback interruption, boolean otherSide) {
        ClipPlayback again = new ClipPlayback(clip, now, targetContact, targetDuration, interruption, otherSide,
                skipped + elapsed(now));
        if (interruption == null || otherSide || !interruption.clip.gesture()) {
            again.takeFirstPerson(this, now);
        }
        return again;
    }

    /** Freezes the pose and starts fading out, unless that already happened. */
    public void stop(double now) {
        endElapsed = Math.min(endElapsed, Math.max(0f, elapsed(now)));
    }

    public boolean finished(double now) { return elapsed(now) >= endElapsed + FADE_OUT_TICKS; }

    /** Ticks played since the start, counting those of a resumed loop. They stand still, like the pose, once the clip fades out. */
    public float elapsedTicks(double now) { return skipped + Math.max(0f, Math.min(elapsed(now), endElapsed)); }

    /** How strongly the clip shows when nothing was showing before it. */
    public float weight(double now) {
        return finished(now) ? 0f : fadeIn(now) * fadeOut(now);
    }

    /** How much of the clip's legs and hips to show at this walking amount (0 still, 1 sprinting). */
    public float legShare(double now, float walk) {
        float owned = ownedLegs(now);
        return owned + (1f - owned) * Layer.UPPER.legWeight(walk);
    }

    private float ownedLegs(double now) {
        float owned = clip.layer() == Layer.FULL ? 1f : 0f;
        if (owned > 0 && clip.contactTick() >= 0) {
            owned = Math.clamp(1f - (elapsed(now) - targetContact) / RECOVERY_TICKS, 0f, 1f);
        }
        return fromLegs < 0 ? owned : fromLegs + (owned - fromLegs) * fadeIn(now);
    }

    /** Over or stopped, from that very tick on: a new gesture may take over. */
    public boolean ending(double now) { return elapsed(now) >= endElapsed; }

    /** Taken at the end tick once the clip is over, so stopping during the fade-in never jumps up. */
    private float fadeIn(double now) {
        return Math.clamp(Math.min(elapsed(now), endElapsed) / FADE_IN_TICKS, 0f, 1f);
    }

    private float fadeOut(double now) {
        float elapsed = elapsed(now);
        return elapsed <= endElapsed ? 1f : 1f - (elapsed - endElapsed) / FADE_OUT_TICKS;
    }

    /** Empty if the clip does not move this part or has finished. */
    public Optional<Sample> sample(Part part, double now) {
        Track track = clip.parts().get(part);
        return track == null ? leftOver(from.get(part), now) : sample(track, track.mode(), from.get(part), now);
    }

    /** Like {@link #sample}, for the first-person view, where clips always add to the game's pose. */
    public Optional<Sample> sampleFirstPerson(FpPart part, double now) {
        Track track = clip.firstPerson().get(part);
        return track == null ? leftOver(fromFirstPerson.get(part), now)
                : sample(track, Mode.ADD, fromFirstPerson.get(part), now);
    }

    /** What the previous clip did with a part that this one leaves alone goes away during the fade-in. */
    private Optional<Sample> leftOver(Sample before, double now) {
        float in = fadeIn(now);
        return before == null || in >= 1f || finished(now) ? Optional.empty()
                : Optional.of(new Sample(before.pose(), before.mode(), before.weight() * (1f - in) * fadeOut(now)));
    }

    private Optional<Sample> sample(Track track, Mode mode, Sample before, double now) {
        if (finished(now)) return Optional.empty();
        PartPose pose = ClipSampler.sample(track, clipTick(now));
        if (before == null || before.mode() != mode) return Optional.of(new Sample(pose, mode, weight(now)));
        float in = fadeIn(now);
        float weight = (before.weight() + (1f - before.weight()) * in) * fadeOut(now);
        return Optional.of(new Sample(PartPose.lerp(before.pose(), pose, in), mode, weight));
    }

    private float clipTick(double now) {
        float elapsed = Math.min(elapsed(now), endElapsed);
        return clip.loop() ? ClipSampler.localTick(clip, skipped + elapsed)
                : TimeWarp.map(elapsed, clip.contactTick(), clip.lengthTicks(), targetContact, targetDuration);
    }

    private float elapsed(double now) { return (float) (now - startTick); }
}
