package dev.doomforge.story.core;

import java.util.Set;

/** One row of the table that a scene is. Whoever needs another kind of row adds it here and to {@link ScenePlay}. */
public sealed interface Step {
    /** Somebody says something, and the next comes when it has been read. */
    record Say(Line line) implements Step {
    }

    /** Nothing for so long. */
    record Wait(int ticks) implements Step {
    }

    /** Something that is not words: a gesture, a door, enemies that come. Whoever stages the scene knows what it means. */
    record Cue(String name) implements Step {
    }

    /**
     * Until something happens, or so many ticks have gone by. What happened since the scene began counts as well: it does
     * not wait for a parry that has already been given.
     *
     * @param signals any of them; from then on it is a fact of the scene, and other rows may depend on it
     * @param atMost  0, without end
     */
    record Until(Set<String> signals, int atMost) implements Step {
        public Until {
            signals = Set.copyOf(signals);
        }
    }

    /** A mission goes this far for all who are here, and stays so whatever becomes of the scene. */
    record Reach(String mission, Mission stage) implements Step {
    }
}
