package dev.doomforge.saga.core;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** What has served a player lately. */
public final class ActLog {
    private static final int TICKS = 6000;

    private final List<Act> served = new ArrayList<>();

    public void add(Act act, long now) {
        served.removeIf(old -> tooOld(old, now));
        if (act.useful()) served.add(act);
    }

    /** What has served them the most times, whoever and however many it reached each time. Of two alike, the latest. */
    public Optional<Act.Kind> favourite(long now) {
        Map<Act.Kind, Integer> times = new EnumMap<>(Act.Kind.class);
        Map<Act.Kind, Long> last = new EnumMap<>(Act.Kind.class);
        for (Act act : served) {
            if (!tooOld(act, now)) {
                times.merge(act.kind(), 1, Integer::sum);
                last.merge(act.kind(), act.tick(), Math::max);
            }
        }
        return times.keySet().stream().max((a, b) -> times.get(a).equals(times.get(b))
                ? Long.compare(last.get(a), last.get(b)) : Integer.compare(times.get(a), times.get(b)));
    }

    private static boolean tooOld(Act act, long now) { return now - act.tick() > TICKS; }

    int size() { return served.size(); }
}
