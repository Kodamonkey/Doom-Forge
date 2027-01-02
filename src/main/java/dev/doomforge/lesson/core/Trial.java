package dev.doomforge.lesson.core;

import java.util.List;

/** One attempt after another at what a step asks for. It starts over by itself after each failure. */
interface Trial {
    Outcome see(Sign sign, long now);

    List<Mark> marks();

    /** What was half done is not any more. What was whole stays. */
    void again();
}
