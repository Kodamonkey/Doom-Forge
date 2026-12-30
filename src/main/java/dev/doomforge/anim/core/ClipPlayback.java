package dev.doomforge.anim.core;

import java.util.EnumMap;
import java.util.List;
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
    /** Upside down when it was cut. */
    static final float OVER = 90;
    /** How much nearer the ground than at both ends of the turn the hips are when the body lies on its back, in pixels. */
    private static final float LYING = 8;
    /** Between the two moments that tell how fast something moves, in ticks. */
    private static final float STEP = 0.5f;
    /** Slower than this, in degrees per tick, a hand is only being held out. */
    private static final float HOMEWARD = 6;

    private final Clip clip;
    private final double startTick;
    private final int targetContact;
    private final int targetDuration;
    /** Ticks of a loop that went by before it was resumed. */
    private final float skipped;
    /** What the previous clip was showing when this one started; the fade-in leaves from there. */
    private final Map<Part, Sample> from = new EnumMap<>(Part.class);
    private final Map<FpPart, Sample> fromFirstPerson = new EnumMap<>(FpPart.class);
    /** The same for the hand of a second weapon, by the names of the first one. */
    private final Map<FpPart, Sample> fromSecondHand = new EnumMap<>(FpPart.class);
    /** How much of the legs the previous clip owned when this one started, or -1 if nothing was showing. */
    private final float fromLegs;
    /** How late it is drawn after an impact. The clip that comes next starts on time. */
    private final DrawClock clock = new DrawClock();
    private final Map<Part, Turns> turns = new EnumMap<>(Part.class);
    /** The tick of the clip at which its hands set out for their rest: {@link #homewards}. Below 0 until somebody asks. */
    private float homeFrom = -1;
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
                previous.sample(otherSide ? part.mirror() : part, startTick)
                        .ifPresent(s -> from.put(part, otherSide ? new Sample(s.pose().mirrored(), s.mode(), s.weight()) : s));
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
        fromSecondHand.clear();
        for (FpPart part : List.of(FpPart.RIGHT_ARM, FpPart.ITEM)) {
            previous.sampleSecondHand(part, now).ifPresent(s -> fromSecondHand.put(part, s));
        }
    }

    public Clip clip() { return clip; }

    /** An impact now: the pose all but stops for so many ticks and then catches up. The clip ends when it would have. */
    public void hold(double now, float ticks) { clock.hold(now, ticks); }

    /** Before the contact, which nothing may delay. */
    public boolean warning(double now) { return clip.contactTick() >= 0 && elapsed(now) < targetContact; }

    /** Degrees per tick that the hips are turning at this moment, to the right if above 0. */
    public float turning(double now) {
        Track hips = clip.parts().get(Part.ROOT);
        if (hips == null) return 0;
        float tick = clipTick(now);
        return (ClipSampler.sample(hips, tick).rotY() - ClipSampler.sample(hips, tick - STEP).rotY()) / STEP;
    }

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
            owned = Math.clamp(1f - ((float) (now - startTick) - targetContact) / RECOVERY_TICKS, 0f, 1f);
        }
        return fromLegs < 0 ? owned : fromLegs + (owned - fromLegs) * fadeIn(now);
    }

    /** Stopped before its end. One that goes on until it is let go has no other end. */
    boolean cut() { return !clip.loop() && endElapsed < targetDuration; }

    /** Over or stopped, from that very tick on: a new gesture may take over. */
    public boolean ending(double now) { return elapsed(now) >= endElapsed; }

    /** Taken at the end tick once the clip is over, so stopping during the fade-in never jumps up. */
    private float fadeIn(double now) {
        return Math.clamp(Math.min(elapsed(now), endElapsed) / clip.blendTicks(), 0f, 1f);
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

    /**
     * What the hand of a second weapon does in first person: what the clip has for it, or else the same as the first one.
     *
     * @param part {@link FpPart#RIGHT_ARM} for its arm or {@link FpPart#ITEM} for its weapon
     */
    public Optional<Sample> sampleSecondHand(FpPart part, double now) {
        FpPart own = !clip.twoHanded() ? part : part == FpPart.ITEM ? FpPart.LEFT_ITEM : FpPart.LEFT_ARM;
        Track track = clip.firstPerson().get(own);
        Sample before = fromSecondHand.get(part);
        return track == null ? leftOver(before, now) : sample(track, Mode.ADD, before, now);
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

    /**
     * What the clip itself does to a part, without fading in or out: for whoever joins clips in another way. Every part in
     * its usual {@link Mode}.
     */
    Seen plain(Part part, double now) {
        Track track = clip.parts().get(part);
        if (track == null) return Seen.nothing(part.defaultMode());
        float tick = clipTick(now);
        PartPose pose = ClipSampler.sample(track, tick);
        return part.defaultMode() == Mode.ADD ? Seen.of(pose, Mode.ADD)
                : Seen.of(pose, turns.computeIfAbsent(part, p -> new Turns(track)).at(tick, pose));
    }

    /** The same for the first-person view: {@link #sampleFirstPerson}, or {@link #sampleSecondHand} for a second weapon. */
    Seen plainFirstPerson(FpPart part, boolean second, double now) {
        FpPart own = !second || !clip.twoHanded() ? part : part == FpPart.ITEM ? FpPart.LEFT_ITEM : FpPart.LEFT_ARM;
        Track track = clip.firstPerson().get(own);
        return track == null ? Seen.NOTHING : Seen.of(ClipSampler.sample(track, clipTick(now)), Mode.ADD);
    }

    /** Whether the hand has only the way back to where it rests before it. Whoever joins clips can take longer for that. */
    boolean homewards(double now) {
        if (homeFrom < 0) homeFrom = !clip.loop() && clip.firstPerson().containsKey(FpPart.RIGHT_ARM) ? homeFrom(clip.firstPerson().get(FpPart.RIGHT_ARM)) : Float.MAX_VALUE;
        return clipTick(now) >= homeFrom;
    }

    /** Where the last movement of a hand that ends at rest begins. */
    private float homeFrom(Track hand) {
        float tick = clip.lengthTicks();
        Quat after = Quat.of(ClipSampler.sample(hand, tick));
        if (after.from(Quat.of(PartPose.ZERO)) > 1) return Float.MAX_VALUE;
        for (boolean moved = false; tick > clip.contactTick(); tick -= STEP) {
            Quat before = Quat.of(ClipSampler.sample(hand, tick - STEP));
            boolean moves = before.from(after) / STEP > HOMEWARD;
            if (moved && !moves) return tick;
            moved |= moves;
            after = before;
        }
        return Float.MAX_VALUE;
    }

    /** How much of the legs it keeps from a player who walks: all, and none from a moment after its contact on. */
    float keepsLegs(double now) {
        if (clip.layer() != Layer.FULL) return 0;
        if (clip.contactTick() < 0) return 1;
        float back = Math.clamp(((float) (now - startTick) - targetContact) / RECOVERY_TICKS, 0f, 1f);
        return 1 - back * back * (3 - 2 * back);
    }

    /** Ticks left until its contact; 0 or less once it is over, and without end if it has none. */
    float untilContact(double now) {
        return clip.contactTick() < 0 ? Float.POSITIVE_INFINITY : targetContact - elapsed(now);
    }

    /**
     * How much lower than at both ends of the turn the hips are with the body turned like this: it passes over its back, or
     * over its knees if it goes backwards, and would do it in the air.
     */
    static float lower(float rotX) {
        float flat = (float) -Math.sin(Math.toRadians(rotX));
        return LYING * flat * flat * flat;
    }

    /** The tick of the drawing that is seen at this moment. */
    public float drawnTick(double now) { return clipTick(now); }

    private float clipTick(double now) {
        float elapsed = Math.min(elapsed(now), endElapsed);
        return clip.loop() ? ClipSampler.localTick(clip, skipped + elapsed)
                : TimeWarp.map(elapsed, clip.contactTick(), clip.lengthTicks(), targetContact, targetDuration);
    }

    private float elapsed(double now) { return (float) (now - startTick) - clock.delay(now); }
}
