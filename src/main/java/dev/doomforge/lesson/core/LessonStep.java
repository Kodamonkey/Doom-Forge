package dev.doomforge.lesson.core;

/**
 * A row of the table of a lesson.
 *
 * @param warning ticks that the blow of the Mould warns
 * @param gap     blocks of the hole between the player and the Mould, or 0
 */
public record LessonStep(Goal goal, Swing swing, int warning, int gap, Need need) {
    static LessonStep step(Goal goal) { return new LessonStep(goal, Swing.NONE, 0, 0, Need.NONE); }

    static LessonStep step(Goal goal, Swing swing, int warning) { return new LessonStep(goal, swing, warning, 0, Need.NONE); }

    /** The same with another warning. */
    public LessonStep warned(int ticks) { return new LessonStep(goal, swing, ticks, gap, need); }

    LessonStep over(int blocks) { return new LessonStep(goal, swing, warning, blocks, need); }

    LessonStep with(Need what) { return new LessonStep(goal, swing, warning, gap, what); }
}
