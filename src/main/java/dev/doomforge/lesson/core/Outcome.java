package dev.doomforge.lesson.core;

import javax.annotation.Nullable;

/**
 * What a {@link Sign} means for the step.
 *
 * @param cause of a failure, if it can be said in a word
 */
record Outcome(Kind kind, @Nullable Cause cause) {
    enum Kind { NOTHING, CLOSER, MET, FAILED }

    static final Outcome NOTHING = new Outcome(Kind.NOTHING, null);
    static final Outcome CLOSER = new Outcome(Kind.CLOSER, null);
    static final Outcome MET = new Outcome(Kind.MET, null);

    static Outcome failed(@Nullable Cause cause) { return new Outcome(Kind.FAILED, cause); }
}
