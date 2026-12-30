package dev.doomforge.playtest.core;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToLongFunction;

/** One of several parts of the scenes that take about as long, for as many games at once. "2/3" is the second of three. */
public record Share(int mine, int shares) {
    public Share {
        if (mine < 1 || mine > shares) {
            throw new IllegalArgumentException("There is no share " + mine + " of " + shares);
        }
    }

    /** From what was written after {@code -Pshare=}. Nothing means all of them. */
    public static Share of(String written) {
        if (written.isBlank()) {
            return new Share(1, 1);
        }
        String[] parts = written.strip().split("/", -1);
        if (parts.length != 2) {
            throw new IllegalArgumentException("'" + written + "' is no share: write 1/2 or 2/2");
        }
        return new Share(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]));
    }

    /** Each goes to the share where it begins, so all the shares together have every one of them once. */
    public <T> List<T> of(List<T> all, ToLongFunction<T> length) {
        long total = Math.max(1, all.stream().mapToLong(length).sum());
        List<T> kept = new ArrayList<>();
        long before = 0;
        for (T one : all) {
            if (before * shares / total == mine - 1) {
                kept.add(one);
            }
            before += length.applyAsLong(one);
        }
        return kept;
    }
}
