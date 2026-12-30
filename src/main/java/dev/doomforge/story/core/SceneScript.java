package dev.doomforge.story.core;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.UnaryOperator;

/**
 * A scene: a table of {@link Step steps}. It is only words and names; who has a body and what a cue does is told by whoever
 * stages it. Immutable: each call gives another one with something more.
 *
 * <pre>{@code
 * SceneScript.of(1, "smoke").within(32).fight()
 *         .say("zarza", 1)
 *         .cue("zombies")
 *         .until("won")
 *         .only("parried", s -> s.cue("zarza_steps_back").say("zarza", 2))
 *         .reach("smoke", Mission.DONE);
 * }</pre>
 */
public final class SceneScript {
    /** Blocks from the middle of a scene at which somebody still is in it. */
    public static final double WITHIN = 16;
    private static final String KEY = "saga.doomforge.";
    private static final String TOUCH = "touch:";

    /** A step and the facts on which it depends. */
    record Row(Step step, Set<String> only, Set<String> except) {
        boolean holds(Set<String> facts) {
            return facts.containsAll(only) && except.stream().noneMatch(facts::contains);
        }
    }

    private final int chapter;
    private final String name;
    private final double within;
    private final boolean fight;
    private final List<Row> rows;

    private SceneScript(int chapter, String name, double within, boolean fight, List<Row> rows) {
        this.chapter = chapter;
        this.name = name;
        this.within = within;
        this.fight = fight;
        this.rows = List.copyOf(rows);
    }

    /**
     * @param chapter from 1 to 7, as in its texts
     * @param name    unique in the whole saga, and for ever: it is what is saved
     */
    public static SceneScript of(int chapter, String name) {
        if (name.isBlank()) {
            throw new IllegalArgumentException("a scene needs a name");
        }
        return new SceneScript(chapter, name, WITHIN, false, List.of());
    }

    /** Something said in passing: a single line that belongs to no scene. Nobody remembers it. */
    public static SceneScript remark(Line line) {
        return new SceneScript(1, "", WITHIN, true, List.of(new Row(new Step.Say(line), Set.of(), Set.of())));
    }

    /** What is a fact once somebody has clicked on this person while the scene waited for it. */
    public static String touch(String who) {
        return TOUCH + who;
    }

    /** Whom this signal waits to be clicked on. */
    public static Optional<String> touched(String signal) {
        return signal.startsWith(TOUCH) ? Optional.of(signal.substring(TOUCH.length())) : Optional.empty();
    }

    /** For a scene that needs more room than a talk. */
    public SceneScript within(double blocks) {
        return new SceneScript(chapter, name, blocks, fight, rows);
    }

    /** There is a fight in it: whoever is here can be hurt, short lines do not wait for calm, and it is not told twice. */
    public SceneScript fight() {
        return new SceneScript(chapter, name, within, true, rows);
    }

    /** The text {@code saga.doomforge.<chapter>.<name>.<n>}. */
    public SceneScript say(String speaker, int n) {
        return say(speaker, KEY + chapter + "." + name + "." + n);
    }

    /** One that several scenes share, by its whole key. */
    public SceneScript say(String speaker, String key) {
        return and(new Step.Say(new Line(speaker, key)));
    }

    public SceneScript hold(int ticks) {
        return and(new Step.Wait(ticks));
    }

    public SceneScript cue(String cue) {
        return and(new Step.Cue(cue));
    }

    public SceneScript until(String... signals) {
        return until(0, signals);
    }

    /** @param atMost ticks; then it goes on without it */
    public SceneScript until(int atMost, String... signals) {
        if (signals.length == 0) {
            throw new IllegalArgumentException(name + " waits for nothing");
        }
        return and(new Step.Until(Set.of(signals), atMost));
    }

    public SceneScript reach(String mission, Mission stage) {
        return and(new Step.Reach(mission, stage));
    }

    /** Some rows that are there only if this is a fact when their turn comes. */
    public SceneScript only(String fact, UnaryOperator<SceneScript> rows) {
        return some(rows, fact, true);
    }

    /** Some rows that are there unless it is. */
    public SceneScript except(String fact, UnaryOperator<SceneScript> rows) {
        return some(rows, fact, false);
    }

    private SceneScript some(UnaryOperator<SceneScript> some, String fact, boolean wanted) {
        List<Row> all = new ArrayList<>(rows);
        for (Row row : some.apply(new SceneScript(chapter, name, within, fight, List.of())).rows) {
            Set<String> set = new HashSet<>(wanted ? row.only : row.except);
            set.add(fact);
            all.add(wanted ? new Row(row.step, Set.copyOf(set), row.except) : new Row(row.step, row.only, Set.copyOf(set)));
        }
        return checked(all);
    }

    private SceneScript and(Step step) {
        List<Row> all = new ArrayList<>(rows);
        all.add(new Row(step, Set.of(), Set.of()));
        return checked(all);
    }

    private SceneScript checked(List<Row> all) {
        // Without any fact, and with those that each row asks for.
        Set<Set<String>> ways = new LinkedHashSet<>();
        ways.add(Set.of());
        all.forEach(row -> ways.add(row.only));
        for (Set<String> facts : ways) {
            int inARow = 0;
            for (Row row : all) {
                if (row.holds(facts)) {
                    inARow = row.step instanceof Step.Say ? inARow + 1 : 0;
                    if (inARow > Line.IN_A_ROW) {
                        throw new IllegalArgumentException(name + " says more than " + Line.IN_A_ROW + " lines in a row: " + row.step);
                    }
                }
            }
        }
        return new SceneScript(chapter, name, within, fight, all);
    }

    /** What is left of it for whoever has already seen it: its last line. Nothing at all of a fight. */
    public Optional<SceneScript> again(Set<String> facts) {
        if (fight) {
            return Optional.empty();
        }
        for (int i = rows.size() - 1; i >= 0; i--) {
            if (rows.get(i).step instanceof Step.Say && rows.get(i).holds(facts)) {
                return Optional.of(new SceneScript(chapter, name, within, false,
                        List.of(new Row(rows.get(i).step, Set.of(), Set.of()))));
            }
        }
        return Optional.empty();
    }

    /** Every line that may be said in it. */
    public List<Line> lines() {
        return rows.stream().filter(row -> row.step instanceof Step.Say).map(row -> ((Step.Say) row.step).line()).toList();
    }

    List<Row> rows() { return rows; }

    /** Empty for a {@link #remark}. */
    public String name() { return name; }

    public double within() { return within; }

    public boolean isFight() { return fight; }
}
