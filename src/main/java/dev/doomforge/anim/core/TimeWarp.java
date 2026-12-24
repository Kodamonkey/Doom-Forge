package dev.doomforge.anim.core;

/** Stretches a clip so its contact lands on the configured impact and its end on the configured duration. */
public final class TimeWarp {
    private TimeWarp() {}

    /** Clip tick to show {@code elapsed} ticks after the start. A negative contact means there is none. */
    public static float map(float elapsed, int clipContact, int clipLength, int targetContact, int targetDuration) {
        float tick;
        if (clipContact < 0 || targetContact < 0) {
            tick = targetDuration <= 0 ? clipLength : elapsed * clipLength / targetDuration;
        } else if (elapsed <= targetContact) {
            tick = targetContact == 0 ? clipContact : elapsed * clipContact / targetContact;
        } else if (targetDuration <= targetContact) {
            tick = clipLength;
        } else {
            tick = clipContact
                    + (elapsed - targetContact) * (clipLength - clipContact) / (targetDuration - targetContact);
        }
        return Math.clamp(tick, 0f, (float) clipLength);
    }
}
