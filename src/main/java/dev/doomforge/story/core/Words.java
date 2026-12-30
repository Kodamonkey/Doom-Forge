package dev.doomforge.story.core;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * How long the texts are. A scene is the same for all who are in it, whatever language each reads, so what counts is the
 * longest translation.
 */
public final class Words {
    private record Size(int letters, int words) {
        Size longest(Size other) {
            return new Size(Math.max(letters, other.letters), Math.max(words, other.words));
        }
    }

    /** What is not known is taken for as long as it may be. */
    private static final Size UNKNOWN = new Size(Line.LETTERS, Integer.MAX_VALUE);
    public static final Words NONE = of(List.of());

    private final Map<String, Size> sizes;

    private Words(Map<String, Size> sizes) {
        this.sizes = sizes;
    }

    /** @param languages the texts of each by their key */
    public static Words of(List<Map<String, String>> languages) {
        Map<String, Size> sizes = new HashMap<>();
        for (Map<String, String> language : languages) {
            language.forEach((key, text) -> sizes.merge(key, new Size(text.length(), text.strip().split("\\s+").length), Size::longest));
        }
        return new Words(sizes);
    }

    public int ticks(Line line) {
        return Line.ticks(size(line).letters);
    }

    /** Short enough to be told to somebody who fights. */
    public boolean brief(Line line) {
        return size(line).words <= Line.WORDS_IN_A_FIGHT;
    }

    private Size size(Line line) {
        return sizes.getOrDefault(line.key(), UNKNOWN);
    }
}
