package dev.doomforge.playtest.core;

import java.util.ArrayDeque;
import java.util.Queue;

/** A way on which everything takes a while and keeps its order. All of it happens on the thread of its clock. */
public final class LateWay {
    /** In whatever unit, as long as it is the same everywhere. */
    public interface Clock {
        long now();

        void after(long time, Runnable job);
    }

    private final Clock clock;
    private final Queue<Late> waiting = new ArrayDeque<>();

    public LateWay(Clock clock) {
        this.clock = clock;
    }

    /** They arrive in their order, also when the way gets shorter with some still on it. */
    public void travel(long late, Runnable arrival) {
        if (late == 0 && waiting.isEmpty()) {
            arrival.run();
            return;
        }
        waiting.add(new Late(arrival, clock.now() + late));
        if (waiting.size() == 1) {
            next();
        }
    }

    private void next() {
        clock.after(Math.max(0, waiting.element().arrives - clock.now()), () -> {
            try {
                waiting.element().arrival.run();
            } finally {
                waiting.remove(); // Not before: what it sends itself has to wait behind it and not call for the next.
                if (!waiting.isEmpty()) {
                    next();
                }
            }
        });
    }

    private record Late(Runnable arrival, long arrives) {
    }
}
