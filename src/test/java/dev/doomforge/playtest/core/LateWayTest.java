package dev.doomforge.playtest.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.junit.jupiter.api.Test;

class LateWayTest {
    private record Job(long at, Runnable what) {
    }

    /** What an event loop does, by a clock that moves only when told. */
    private final class Clock implements LateWay.Clock {
        private final List<Job> jobs = new ArrayList<>();
        private long now;

        @Override
        public long now() {
            return now;
        }

        @Override
        public void after(long time, Runnable job) {
            jobs.add(new Job(now + time, job));
        }

        void until(long end) {
            while (true) {
                Job next = jobs.stream().filter(j -> j.at <= end).min(Comparator.comparingLong(Job::at)).orElse(null);
                if (next == null) {
                    now = end;
                    return;
                }
                jobs.remove(next);
                now = next.at;
                next.what.run();
            }
        }
    }

    private final Clock clock = new Clock();
    private final LateWay way = new LateWay(clock);
    private final List<String> arrived = new ArrayList<>();

    private void send(String what, long late) {
        way.travel(late, () -> arrived.add(what + "@" + clock.now));
    }

    @Test
    void withoutDelayItIsThereAtOnce() {
        send("a", 0);
        assertEquals(List.of("a@0"), arrived);
    }

    @Test
    void eachIsAsLateAsTheOthers() {
        send("a", 100);
        clock.until(30);
        send("b", 100);
        send("c", 100);
        clock.until(99);
        assertEquals(List.of(), arrived);
        clock.until(500);
        assertEquals(List.of("a@100", "b@130", "c@130"), arrived);
    }

    @Test
    void nobodyOvertakesWhenTheWayGetsShorter() {
        send("a", 100);
        clock.until(10);
        send("b", 0);
        assertEquals(List.of(), arrived);
        clock.until(100);
        send("c", 0);
        assertEquals(List.of("a@100", "b@100", "c@100"), arrived);
    }

    /** As when the end of one message sends the next. */
    @Test
    void whatAnArrivalSendsIsAsLateAndDelaysNobody() {
        way.travel(100, () -> {
            arrived.add("a@" + clock.now);
            send("answer", 100);
        });
        clock.until(150);
        send("b", 100);
        clock.until(500);
        assertEquals(List.of("a@100", "answer@200", "b@250"), arrived);
    }

    @Test
    void oneThatFailsDoesNotStopTheOthers() {
        way.travel(100, () -> {
            throw new IllegalStateException("on purpose");
        });
        send("b", 100);
        try {
            clock.until(100);
        } catch (IllegalStateException e) {
            clock.until(100);
        }
        assertEquals(List.of("b@100"), arrived);
    }
}
