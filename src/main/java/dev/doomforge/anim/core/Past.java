package dev.doomforge.anim.core;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * What was drawn between one change and the next, for whoever asks where something has just been: the trail of a blade goes
 * on over a change of the feet. Only of the last moments.
 *
 * @param <T> all that has to be known to draw it again
 */
final class Past<T> {
    /** In ticks: longer than any trail. */
    private static final double KEPT = 3;

    private record Stretch<T>(T drawn, double from, double to) {}

    private final Deque<Stretch<T>> stretches = new ArrayDeque<>();

    /** Something changes now, and this is what was drawn since the change before. */
    void add(T drawn, double from, double now) {
        stretches.removeIf(s -> s.to < now - KEPT);
        if (from < now) stretches.addLast(new Stretch<>(drawn, from, now));
    }

    /** The first moment that can be asked for, if the last change was then. */
    double since(double changed) { return stretches.isEmpty() ? changed : stretches.getFirst().from; }

    /** What was drawn at a moment before the last change, or null if that is not known. */
    T at(double when) {
        for (Stretch<T> s : stretches) {
            if (when >= s.from && when < s.to) return s.drawn;
        }
        return null;
    }
}
