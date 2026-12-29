package dev.doomforge.playtest.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * What a scene is about: one system, one chapter (c0 is what the mod already does, c1 on what the saga adds) and
 * perhaps some marks. AGENTS.md says what goes under each. The names are those of the plan of the saga.
 */
public final class SceneTags {
    public static final List<String> SYSTEMS = List.of("core", "cuerpo", "altura", "sombra", "poder", "enemigos", "jefes",
            "gente", "mundo", "historia", "red");
    public static final List<String> CHAPTERS = List.of("c0", "c1", "c2", "c3", "c4", "c5", "c6");
    public static final List<String> MARKS = List.of("base", "pair");
    private static final List<List<String>> KINDS = List.of(SYSTEMS, CHAPTERS, MARKS);

    private final Set<String> tags = new TreeSet<>(Comparator.comparingInt(SceneTags::place));

    /** Refuses what is no tag, and a second system or chapter. */
    public void add(String tag) {
        List<String> kind = kind(tag);
        if (kind != MARKS && !tags.contains(tag) && has(kind)) {
            throw new IllegalArgumentException("'" + tag + "' besides '" + this + "': a scene has one system and one chapter");
        }
        tags.add(tag);
    }

    /** Like {@link #add}, unless it already has one of that kind. */
    public void fillIn(String tag) {
        if (!has(kind(tag))) {
            tags.add(tag);
        }
    }

    public boolean has(String tag) {
        kind(tag);
        return tags.contains(tag);
    }

    /** What it cannot be played without. */
    public List<String> missing() {
        List<String> missing = new ArrayList<>();
        if (!has(SYSTEMS)) {
            missing.add("a system");
        }
        if (!has(CHAPTERS)) {
            missing.add("a chapter");
        }
        return missing;
    }

    /** "altura,sombra,c1" are the scenes of c1 about one of the two: any of those of a kind, and one of every kind. */
    public boolean fit(Set<String> asked) {
        for (List<String> kind : KINDS) {
            List<String> some = asked.stream().filter(kind::contains).toList();
            if (!some.isEmpty() && some.stream().noneMatch(tags::contains)) {
                return false;
            }
        }
        return true;
    }

    /** From what was written after {@code -Ptags=}. Nothing asks for nothing. */
    public static Set<String> asked(String written) {
        Set<String> asked = new LinkedHashSet<>();
        if (!written.isBlank()) {
            for (String tag : written.split(",", -1)) {
                kind(tag.strip());
                asked.add(tag.strip());
            }
        }
        return asked;
    }

    @Override
    public String toString() {
        return String.join(" ", tags);
    }

    private boolean has(List<String> kind) {
        return tags.stream().anyMatch(kind::contains);
    }

    private static List<String> kind(String tag) {
        return KINDS.stream().filter(k -> k.contains(tag)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("'" + tag + "' is no tag. There are " + KINDS));
    }

    private static int place(String tag) {
        return KINDS.stream().flatMap(List::stream).toList().indexOf(tag);
    }
}
