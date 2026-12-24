package dev.doomforge.anim.core;

import java.util.List;

/** The keyframes of one part: at least one, with strictly increasing ticks. */
public record Track(Mode mode, List<Keyframe> keyframes) {
    public Track {
        keyframes = List.copyOf(keyframes);
        if (keyframes.isEmpty()) throw new IllegalArgumentException("a track needs at least one keyframe");
        for (int i = 1; i < keyframes.size(); i++) {
            if (!(keyframes.get(i).tick() > keyframes.get(i - 1).tick())) {
                throw new IllegalArgumentException("keyframe ticks must increase, at index " + i);
            }
        }
    }
}
