package dev.doomforge.lesson.core;

import dev.doomforge.combat.core.Move;
import javax.annotation.Nullable;

/** What the server sees of an attempt, one thing after another. */
public sealed interface Sign {
    int NEVER = Integer.MAX_VALUE;

    /** What came of a blow of the Mould. */
    enum Answer {
        HURT, BLOCKED, PARRIED, JUST_PARRIED,
        /** They were there, and nothing could touch them. */
        THROUGH,
        /** It went over them. */
        UNDER,
        /** They were somewhere else. */
        AWAY
    }

    /**
     * One of the player's, once nothing else can come of it.
     *
     * @param place  in the combo, from 0; 0 for any other
     * @param off    if it was not on the beat, on which side of it. Nothing for the first of a combo
     * @param landed on the Mould
     */
    record Strike(Move move, int place, boolean onBeat, @Nullable Cause off, boolean landed) implements Sign {}

    /** @param why what was wrong with the answer, as far as it can be known */
    record Blow(Answer answer, @Nullable Cause why) implements Sign {}

    /** At the hole, once they are on the other side or down in it. */
    record Leap(boolean over, @Nullable Cause why) implements Sign {}

    /**
     * A dash or a roll begins.
     *
     * @param since ticks since a strike of theirs landed, or {@link #NEVER}
     */
    record Step(boolean roll, int since) implements Sign {}

    /** So many marks for a critical are lit. */
    record Lit(int marks) implements Sign {}

    /** One more tick. */
    record Tick() implements Sign {}
}
