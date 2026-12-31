package dev.doomforge.story.core;

import dev.doomforge.story.core.SceneScript.Row;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;

/**
 * A {@link SceneScript} being played, tick by tick. Lines wait for calm and are cut short by danger; a scene that everybody
 * leaves is over without having been seen, and whoever began it may begin it again from the start.
 */
public final class ScenePlay {
    /** Without anybody for so long, it is left. */
    public static final int LEFT_AFTER = 20;
    /** So long after the last danger, somebody speaks again. */
    public static final int CALM = 40;

    public enum State { PLAYING, LEFT, OVER }

    private final SceneScript script;
    private final Words words;
    private final Set<String> facts;
    /** The lines before this row have already been heard. */
    private final int from;
    private State state = State.PLAYING;
    private int row;
    /** Ticks in this row. */
    private int since;
    private int calm = CALM;
    private int alone;
    private boolean speaking;
    private boolean held;
    private int spoken;
    private int heard;
    /** Said while it waits for something. */
    private Line aside;
    private int asideSince;

    public ScenePlay(SceneScript script, Words words, Set<String> facts) {
        this(script, words, facts, 0);
    }

    /**
     * @param from what {@link #heard} was when they died in the middle of it: everything happens again, but nobody says twice
     *             what they have already said
     */
    public ScenePlay(SceneScript script, Words words, Set<String> facts, int from) {
        this.script = script;
        this.words = words;
        this.facts = new HashSet<>(facts);
        this.from = from;
        this.heard = from;
    }

    /**
     * @param attended somebody is there, alive
     * @param danger   one of them is in a fight right now
     * @param act      gets the cues and the missions whose turn has come
     */
    public State tick(boolean attended, boolean danger, Consumer<Step> act) {
        if (state != State.PLAYING) {
            return state;
        }
        calm = danger ? 0 : Math.min(CALM, calm + 1);
        held = false;
        if (!attended) {
            hush();
            if (++alone >= LEFT_AFTER) {
                state = State.LEFT;
            }
            return state;
        }
        alone = 0;
        if (aside != null && ++asideSince >= words.ticks(aside)) {
            aside = null;
        }
        while (row < script.rows().size()) {
            Row now = script.rows().get(row);
            if (now.holds(facts) && !passed(now.step(), act)) {
                return state;
            }
            next();
        }
        state = State.OVER;
        return state;
    }

    /** Whether this row is over, after giving it this tick if it is not. */
    private boolean passed(Step step, Consumer<Step> act) {
        switch (step) {
            case Step.Say say -> {
                if (row < from) {
                    return true;
                }
                if (calm < CALM && !(script.isFight() && words.brief(say.line()))) {
                    hush();
                    held = true;
                    return false;
                }
                if (since >= words.ticks(say.line())) {
                    heard = row + 1;
                    return true;
                }
                if (!speaking) {
                    speaking = true;
                    spoken++;
                }
            }
            case Step.Wait wait -> {
                if (since >= wait.ticks()) {
                    return true;
                }
            }
            case Step.Until until -> {
                if (until.signals().stream().anyMatch(facts::contains) || until.atMost() > 0 && since >= until.atMost()) {
                    return true;
                }
            }
            case Step.Cue cue -> {
                act.accept(cue);
                return true;
            }
            case Step.Reach reach -> {
                act.accept(reach);
                return true;
            }
        }
        since++;
        return false;
    }

    private void next() {
        row++;
        since = 0;
        aside = null;
        speaking = false;
    }

    /** A line that is cut short is said again whole. */
    private void hush() {
        aside = null;
        if (speaking) {
            speaking = false;
            since = 0;
        }
    }

    /** Something has happened. It stays a fact until the scene ends. */
    public void signal(String signal) {
        facts.add(signal);
    }

    /**
     * Something short that somebody says while it waits for what the players do. It is not a row: it is dropped if they leave, and
     * as soon as what was waited for comes.
     *
     * @return whether it is said: not while somebody speaks, nor to whoever fights if it is too long for that
     */
    public boolean aside(Line line) {
        if (aside != null || row >= script.rows().size() || awaited().isEmpty() || calm < CALM && !words.brief(line)) {
            return false;
        }
        aside = line;
        asideSince = 0;
        spoken++;
        return true;
    }

    /** They have read it and do not want to wait. */
    public void pass() {
        if (speaking) {
            heard = row + 1;
            next();
        }
    }

    /** What is being said now. */
    public Optional<Line> saying() {
        if (aside != null) {
            return Optional.of(aside);
        }
        return speaking && script.rows().get(row).step() instanceof Step.Say say ? Optional.of(say.line()) : Optional.empty();
    }

    /** Ticks for which what is being said now will still be said. */
    public int left() {
        return saying().map(line -> words.ticks(line) - (aside != null ? asideSince : since - 1)).orElse(0);
    }

    /** Changes each time that somebody begins to speak, also if it is to say the same again. */
    public int spoken() { return spoken; }

    /** What it waits for now; empty if for nothing. */
    public Set<String> awaited() {
        return state == State.PLAYING && row < script.rows().size()
                && script.rows().get(row).step() instanceof Step.Until until ? until.signals() : Set.of();
    }

    /** Somebody has something to say and waits for the danger to be over. */
    public boolean held() { return held; }

    /**
     * Nothing hurts whoever is in a scene without a fight, while it goes on. While it waits for them, or for the danger to be
     * over, they are on their own: nobody fights without being hurt.
     */
    public boolean shelters() {
        return state == State.PLAYING && !script.isFight() && alone == 0 && calm >= CALM && awaited().isEmpty();
    }

    /** The row after the last line that was heard whole: see the constructor. */
    public int heard() { return heard; }
}
