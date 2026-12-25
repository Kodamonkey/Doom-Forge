package dev.doomforge.murk.core;

import java.util.List;
import java.util.function.Predicate;

/** Some of one kind of mob, by its identifier: it may not exist. */
public record Band(String type, int count) {
    private static final int MOST_STAND_INS = 4;

    /** Those that exist; if none does, as many of {@code standIn} as were asked for, within reason. */
    public static List<Band> present(List<Band> wanted, Predicate<String> exists, String standIn) {
        List<Band> found = wanted.stream().filter(b -> b.count > 0 && exists.test(b.type)).toList();
        if (!found.isEmpty()) {
            return found;
        }
        int total = wanted.stream().mapToInt(Band::count).sum();
        return List.of(new Band(standIn, Math.max(1, Math.min(MOST_STAND_INS, total))));
    }
}
