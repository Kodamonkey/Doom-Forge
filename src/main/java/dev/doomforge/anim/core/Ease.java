package dev.doomforge.anim.core;

import java.util.Locale;

/** Timing curves between two keyframes. All go from 0 at 0 to 1 at 1. */
public enum Ease {
    LINEAR, EASE_IN, EASE_OUT, EASE_IN_OUT;

    public float apply(float t) {
        return switch (this) {
            case LINEAR -> t;
            case EASE_IN -> t * t;
            case EASE_OUT -> 1f - (1f - t) * (1f - t);
            case EASE_IN_OUT -> t < 0.5f ? 2f * t * t : 1f - (2f - 2f * t) * (2f - 2f * t) / 2f;
        };
    }

    /** The curve with this file name (such as {@code ease_in}), or null. */
    public static Ease byName(String name) {
        for (Ease e : values()) {
            if (e.name().toLowerCase(Locale.ROOT).equals(name)) return e;
        }
        return null;
    }
}
