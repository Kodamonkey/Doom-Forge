package dev.doomforge.saga.core;

import java.util.List;
import java.util.Locale;

/** What is decided once in a world, and for all who play in it. Saved by name: new ones go at the end. */
public enum Choice {
    /** Whether somebody pulled her up. */
    KESHNA("raised", "dropped"),
    /** Whether somebody stayed with him until the dawn. */
    TOVREL("stayed", "left"),
    BETRAYED("yes"),
    /** The two that are for ever. The quiet afternoon decides nothing: they wake up and may choose again. */
    ENDING("tomorrow", "tomorrow_without_her"),
    /** The name that Calamo takes: any. */
    CALAMO_NAME;

    private final List<String> answers;

    Choice(String... answers) {
        this.answers = List.of(answers);
    }

    /** Empty if anything will do. */
    public List<String> answers() { return answers; }

    public boolean allows(String answer) {
        return !answer.isEmpty() && (answers.isEmpty() || answers.contains(answer));
    }

    /** Its name on the disk. */
    public String id() { return name().toLowerCase(Locale.ROOT); }
}
