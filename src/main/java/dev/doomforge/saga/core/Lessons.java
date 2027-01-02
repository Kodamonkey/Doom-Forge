package dev.doomforge.saga.core;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * The section {@code lessons}, by their names.
 *
 * @param offered the one that waits for an answer, and those that got one
 * @param steps   the step at which each one was left half done
 * @param times   how many times each one has been offered
 * @param used    those whose move they have already used well, outside a lesson
 * @param deaths  to each kind of enemy, since a lesson was last offered because of it
 */
public record Lessons(Set<String> done, Set<String> offered, Set<String> skipped, Map<String, Integer> steps,
        Map<String, Integer> times, Set<String> used, Map<String, Integer> deaths) {
    public static final Lessons NONE =
            new Lessons(Set.of(), Set.of(), Set.of(), Map.of(), Map.of(), Set.of(), Map.of());

    public Lessons {
        done = Collections.unmodifiableSet(new LinkedHashSet<>(done));
        offered = Collections.unmodifiableSet(new LinkedHashSet<>(offered));
        skipped = Collections.unmodifiableSet(new LinkedHashSet<>(skipped));
        steps = Collections.unmodifiableMap(new LinkedHashMap<>(steps));
        times = Collections.unmodifiableMap(new LinkedHashMap<>(times));
        used = Collections.unmodifiableSet(new LinkedHashSet<>(used));
        deaths = Collections.unmodifiableMap(new LinkedHashMap<>(deaths));
    }

    /** Nothing that was offered to them is still waiting. */
    public boolean caughtUp() {
        return offered.stream().allMatch(this::answered);
    }

    private boolean answered(String lesson) {
        return done.contains(lesson) || skipped.contains(lesson);
    }

    public Lessons offering(String lesson) {
        Map<String, Integer> more = new LinkedHashMap<>(times);
        more.merge(lesson, 1, Integer::sum);
        return new Lessons(done, plus(offered, Set.of(lesson)), skipped, steps, more, used, deaths);
    }

    /** Whoever does not answer is not asked again for now. */
    public Lessons withdrawing() {
        Set<String> answered = new LinkedHashSet<>(offered);
        answered.removeIf(lesson -> !answered(lesson));
        return new Lessons(done, answered, skipped, steps, times, used, deaths);
    }

    public Lessons skipping(String lesson) {
        return new Lessons(done, offered, plus(skipped, Set.of(lesson)), steps, times, used, deaths);
    }

    public Lessons leaving(String lesson, int step) {
        Map<String, Integer> more = new LinkedHashMap<>(steps);
        more.put(lesson, step);
        return new Lessons(done, offered, skipped, more, times, used, deaths);
    }

    public Lessons finishing(String lesson) {
        Map<String, Integer> fewer = new LinkedHashMap<>(steps);
        fewer.remove(lesson);
        return new Lessons(plus(done, Set.of(lesson)), offered, skipped, fewer, times, used, deaths);
    }

    public Lessons using(Collection<String> lessons) {
        return new Lessons(done, offered, skipped, steps, times, plus(used, lessons), deaths);
    }

    public Lessons dying(String foe) {
        Map<String, Integer> more = new LinkedHashMap<>(deaths);
        more.merge(foe, 1, Integer::sum);
        return new Lessons(done, offered, skipped, steps, times, used, more);
    }

    public Lessons forgettingDeaths() {
        return new Lessons(done, offered, skipped, steps, times, used, Map.of());
    }

    private static Set<String> plus(Set<String> some, Collection<String> others) {
        Set<String> more = new LinkedHashSet<>(some);
        more.addAll(others);
        return more;
    }

    static Lessons read(Page page) {
        return new Lessons(new LinkedHashSet<>(page.names("done")), new LinkedHashSet<>(page.names("offered")),
                new LinkedHashSet<>(page.names("skipped")), page.numbers("steps"), page.numbers("times"),
                new LinkedHashSet<>(page.names("used")), page.numbers("deaths"));
    }

    Page write(Page before) {
        return before.with("done", done).with("offered", offered).with("skipped", skipped).with("steps", steps)
                .with("times", times).with("used", used).with("deaths", deaths);
    }
}
