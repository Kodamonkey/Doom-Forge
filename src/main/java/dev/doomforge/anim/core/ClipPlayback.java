package dev.doomforge.anim.core;

import java.util.Optional;

/**
 * One clip being played: where it is, and how strongly it shows while it fades in and out. Times are
 * game time plus the partial tick, as doubles: in an old world a float cannot hold the fraction.
 */
public final class ClipPlayback {
    public static final int FADE_IN_TICKS = 1;
    public static final int FADE_OUT_TICKS = 3;

    private final Clip clip;
    private final double startTick;
    private final int targetContact;
    private final int targetDuration;
    private final boolean chained;
    /** Ticks after the start at which the pose freezes and the fade-out begins. */
    private float endElapsed;

    /** How a part looks now; {@code weight} goes from 0 (the game's pose) to 1 (the clip's). */
    public record Sample(PartPose pose, Mode mode, float weight) {}

    /**
     * @param targetContact  tick after the start on which the clip's contact must fall
     * @param targetDuration ticks the clip must take; ignored by a loop, which lasts until {@link #stop}
     * @param chained        true to skip the fade-in because another clip was already showing
     */
    public ClipPlayback(Clip clip, double startTick, int targetContact, int targetDuration, boolean chained) {
        this.clip = clip;
        this.startTick = startTick;
        this.targetContact = targetContact;
        this.targetDuration = targetDuration;
        this.chained = chained;
        this.endElapsed = clip.loop() ? Float.POSITIVE_INFINITY : targetDuration;
    }

    /** Freezes the pose and starts fading out, unless that already happened. */
    public void stop(double now) {
        endElapsed = Math.min(endElapsed, Math.max(0f, elapsed(now)));
    }

    public boolean finished(double now) { return elapsed(now) >= endElapsed + FADE_OUT_TICKS; }

    public float weight(double now) {
        float elapsed = elapsed(now);
        if (elapsed < 0 || finished(now)) return 0f;
        // Taken at the end tick once it is over, so stopping during the fade-in never jumps up.
        float in = chained ? 1f : Math.clamp(Math.min(elapsed, endElapsed) / FADE_IN_TICKS, 0f, 1f);
        float out = elapsed <= endElapsed ? 1f : 1f - (elapsed - endElapsed) / FADE_OUT_TICKS;
        return in * out;
    }

    /** Empty if the clip does not move this part or has finished. */
    public Optional<Sample> sample(Part part, double now) {
        Track track = clip.parts().get(part);
        return track == null ? Optional.empty() : sample(track, track.mode(), now);
    }

    /** Like {@link #sample}, for the first-person view, where clips always add to the game's pose. */
    public Optional<Sample> sampleFirstPerson(FpPart part, double now) {
        Track track = clip.firstPerson().get(part);
        return track == null ? Optional.empty() : sample(track, Mode.ADD, now);
    }

    private Optional<Sample> sample(Track track, Mode mode, double now) {
        if (finished(now)) return Optional.empty();
        return Optional.of(new Sample(ClipSampler.sample(track, clipTick(now)), mode, weight(now)));
    }

    private float clipTick(double now) {
        float elapsed = Math.min(elapsed(now), endElapsed);
        return clip.loop() ? ClipSampler.localTick(clip, elapsed)
                : TimeWarp.map(elapsed, clip.contactTick(), clip.lengthTicks(), targetContact, targetDuration);
    }

    private float elapsed(double now) { return (float) (now - startTick); }
}
