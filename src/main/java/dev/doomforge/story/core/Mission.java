package dev.doomforge.story.core;

import dev.doomforge.saga.core.Story;
import java.util.Optional;

/**
 * How far a mission has gone for a player. It cannot be failed: there is no word for it here, and it never goes back.
 * Saved as a number, so the order is for ever.
 */
public enum Mission {
    HEARD,
    /** Whoever does it without having been asked skips this one. */
    ACCEPTED,
    DONE,
    /** They have told whoever asked. */
    TOLD;

    /** Nothing if it has not begun. */
    public static Optional<Mission> of(Story story, String name) {
        int stage = story.mission(name);
        // One of a later version is at least as far as the last of these.
        return stage < 0 ? Optional.empty() : Optional.of(values()[Math.min(stage, values().length - 1)]);
    }

    /** The same story if it had already gone this far. */
    public Story reach(Story story, String name) {
        return story.mission(name) >= ordinal() ? story : story.mission(name, ordinal());
    }

    public boolean reached(Story story, String name) {
        return story.mission(name) >= ordinal();
    }
}
