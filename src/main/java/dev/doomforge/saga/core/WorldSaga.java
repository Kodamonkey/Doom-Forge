package dev.doomforge.saga.core;

import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * What a world remembers of the saga, the same for all who play in it. Each thing is read by itself, and reading never
 * fails. Immutable.
 */
public final class WorldSaga {
    static final int VERSION = 1;
    /** Vhal has fallen and the fog no longer hurts: the first chapter is over. */
    private static final int GOLDEN = 2;
    public static final WorldSaga NEW = read(Page.EMPTY);

    private final Page whole;
    private final int chapter;
    private final Set<String> scenes;
    private final Map<Choice, String> choices;
    private final Map<Site, Spot> sites;

    private WorldSaga(Page whole, int chapter, Set<String> scenes, Map<Choice, String> choices, Map<Site, Spot> sites) {
        this.whole = whole;
        this.chapter = Math.clamp(chapter, Story.FIRST, Story.LAST);
        this.scenes = Collections.unmodifiableSet(scenes);
        this.choices = Collections.unmodifiableMap(choices);
        this.sites = Collections.unmodifiableMap(sites);
    }

    public static WorldSaga read(Page whole) {
        Map<Choice, String> choices = new EnumMap<>(Choice.class);
        for (Choice choice : Choice.values()) {
            String answer = whole.text(choice.id());
            if (!answer.isEmpty()) {
                choices.put(choice, answer);
            }
        }
        Map<Site, Spot> sites = new EnumMap<>(Site.class);
        for (Site site : Site.values()) {
            Spot.read(whole.text(site.id())).ifPresent(spot -> sites.put(site, spot));
        }
        return new WorldSaga(whole, whole.number("chapter", Story.FIRST), new LinkedHashSet<>(whole.names("scenes")),
                choices, sites);
    }

    public Page write() {
        Page page = whole.with("version", Math.max(VERSION, whole.number("version", 0))).with("chapter", chapter)
                .with("scenes", scenes);
        for (Map.Entry<Choice, String> choice : choices.entrySet()) {
            page = page.with(choice.getKey().id(), choice.getValue());
        }
        for (Map.Entry<Site, Spot> site : sites.entrySet()) {
            page = page.with(site.getKey().id(), site.getValue().write());
        }
        return page;
    }

    /**
     * From 1 to 7. The colour of the fog is a second witness: a world whose fog turned golden before there was a saga,
     * or whose record was lost, is not in the first chapter.
     */
    public int chapter(boolean golden) {
        return golden ? Math.max(GOLDEN, chapter) : chapter;
    }

    public boolean seen(String scene) {
        return scenes.contains(scene);
    }

    public Optional<String> choice(Choice choice) {
        return Optional.ofNullable(choices.get(choice));
    }

    public Optional<Spot> site(Site site) {
        return Optional.ofNullable(sites.get(site));
    }

    /** Never back. */
    public WorldSaga reaching(int now) {
        return new WorldSaga(whole, Math.max(chapter, now), scenes, choices, sites);
    }

    public WorldSaga seeing(String scene) {
        Set<String> more = new LinkedHashSet<>(scenes);
        more.add(scene);
        return new WorldSaga(whole, chapter, more, choices, sites);
    }

    /** The first answer is for ever: with any other after it, this same one. */
    public WorldSaga choosing(Choice choice, String answer) {
        if (!choice.allows(answer)) {
            throw new IllegalArgumentException(choice + ": " + answer);
        }
        if (choices.containsKey(choice)) {
            return this;
        }
        Map<Choice, String> more = new EnumMap<>(Choice.class);
        more.putAll(choices);
        more.put(choice, answer);
        return new WorldSaga(whole, chapter, scenes, more, sites);
    }

    public WorldSaga placing(Site site, Spot spot) {
        Map<Site, Spot> more = new EnumMap<>(Site.class);
        more.putAll(sites);
        more.put(site, spot);
        return new WorldSaga(whole, chapter, scenes, choices, more);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof WorldSaga saga && write().equals(saga.write());
    }

    @Override
    public int hashCode() {
        return write().hashCode();
    }

    @Override
    public String toString() {
        return "WorldSaga" + write().values();
    }
}
