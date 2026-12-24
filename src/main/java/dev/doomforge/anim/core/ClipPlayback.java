package dev.doomforge.anim.core;

import java.util.Optional;

/** One clip being played: where it is, and how strongly it shows while it fades in and out. */
public final class ClipPlayback {
    public static final int FADE_IN_TICKS = 1;
    public static final int FADE_OUT_TICKS = 3;

    private final Clip clip;
    private final float startTick;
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
    public ClipPlayback(Clip clip, float startTick, int targetContact, int targetDuration, boolean chained) {
        this.clip = clip;
        this.startTick = startTick;
        this.targetContact = targetContact;
        this.targetDuration = targetDuration;
        this.chained = chained;
        this.endElapsed = clip.loop() ? Float.POSITIVE_INFINITY : targetDuration;
    }

    /** Freezes the pose and starts fading out, unless that already happened. */
    public void stop(float now) {
        endElapsed = Math.min(endElapsed, Math.max(0f, now - startTick));
    }

    public boolean finished(float now) { return now - startTick >= endElapsed + FADE_OUT_TICKS; }

    public float weight(float now) {
        float elapsed = now - startTick;
        if (elapsed < 0 || finished(now)) return 0f;
        // Taken at the end tick once it is over, so stopping during the fade-in never jumps up.
        float in = chained ? 1f : Math.clamp(Math.min(elapsed, endElapsed) / FADE_IN_TICKS, 0f, 1f);
        float out = elapsed <= endElapsed ? 1f : 1f - (elapsed - endElapsed) / FADE_OUT_TICKS;
        return in * out;
    }

    /** Empty if the clip does not move this part or has finished. */
    public Optional<Sample> sample(Part part, float now) {
        Track track = clip.parts().get(part);
        return track == null ? Optional.empty() : sample(track, track.mode(), now);
    }

    /** Like {@link #sample}, for the first-person view, where clips always add to the game's pose. */
    public Optional<Sample> sampleFirstPerson(FpPart part, float now) {
        Track track = clip.firstPerson().get(part);
        return track == null ? Optional.empty() : sample(track, Mode.ADD, now);
    }

    private Optional<Sample> sample(Track track, Mode mode, float now) {
        if (finished(now)) return Optional.empty();
        return Optional.of(new Sample(ClipSampler.sample(track, clipTick(now)), mode, weight(now)));
    }

    private float clipTick(float now) {
        float elapsed = Math.min(now - startTick, endElapsed);
        return clip.loop() ? ClipSampler.localTick(clip, elapsed)
                : TimeWarp.map(elapsed, clip.contactTick(), clip.lengthTicks(), targetContact, targetDuration);
    }
}
