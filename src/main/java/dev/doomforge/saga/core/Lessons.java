package dev.doomforge.saga.core;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * The section {@code lessons}, by their names.
 *
 * @param steps the step at which each one was left half done
 */
public record Lessons(Set<String> done, Set<String> offered, Set<String> skipped, Map<String, Integer> steps) {
    public static final Lessons NONE = new Lessons(Set.of(), Set.of(), Set.of(), Map.of());

    public Lessons {
        done = Collections.unmodifiableSet(new LinkedHashSet<>(done));
        offered = Collections.unmodifiableSet(new LinkedHashSet<>(offered));
        skipped = Collections.unmodifiableSet(new LinkedHashSet<>(skipped));
        steps = Collections.unmodifiableMap(new LinkedHashMap<>(steps));
    }

    /** Nothing that was offered to them is still waiting. */
    public boolean caughtUp() {
        return offered.stream().allMatch(lesson -> done.contains(lesson) || skipped.contains(lesson));
    }

    public Lessons offering(String lesson) {
        return new Lessons(done, plus(offered, lesson), skipped, steps);
    }

    public Lessons skipping(String lesson) {
        return new Lessons(done, offered, plus(skipped, lesson), steps);
    }

    public Lessons leaving(String lesson, int step) {
        Map<String, Integer> more = new LinkedHashMap<>(steps);
        more.put(lesson, step);
        return new Lessons(done, offered, skipped, more);
    }

    public Lessons finishing(String lesson) {
        Map<String, Integer> fewer = new LinkedHashMap<>(steps);
        fewer.remove(lesson);
        return new Lessons(plus(done, lesson), offered, skipped, fewer);
    }

    private static Set<String> plus(Set<String> some, String one) {
        Set<String> more = new LinkedHashSet<>(some);
        more.add(one);
        return more;
    }

    static Lessons read(Page page) {
        return new Lessons(new LinkedHashSet<>(page.names("done")), new LinkedHashSet<>(page.names("offered")),
                new LinkedHashSet<>(page.names("skipped")), page.numbers("steps"));
    }

    Page write(Page before) {
        return before.with("done", done).with("offered", offered).with("skipped", skipped).with("steps", steps);
    }
}
