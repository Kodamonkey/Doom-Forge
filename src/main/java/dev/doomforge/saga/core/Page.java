package dev.doomforge.saga.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * A piece of what the saga saves, as it is on the disk: names with a number, a text, a list or another page. Asking for
 * something that is not there, or is not what it should be, is never an error: it answers as if it had never been
 * written. Whatever this version does not know stays in it untouched and is written again, so that opening a world of a
 * later version loses nothing. Immutable.
 */
public record Page(Map<String, Object> values) {
    public static final Page EMPTY = new Page(Map.of());

    public Page {
        values = Collections.unmodifiableMap(new LinkedHashMap<>(values));
    }

    /** Nothing if it is missing or damaged. */
    public Optional<Page> page(String name) {
        return values.get(name) instanceof Page page ? Optional.of(page) : Optional.empty();
    }

    public int number(String name, int otherwise) {
        return values.get(name) instanceof Number number ? number.intValue() : otherwise;
    }

    public boolean flag(String name) {
        return number(name, 0) != 0;
    }

    /** Empty if there is none. */
    public String text(String name) {
        return values.get(name) instanceof String text ? text : "";
    }

    public boolean hasList(String name) {
        return values.get(name) instanceof List<?>;
    }

    /** The texts of a list, in their order. Anything else in it is left out. */
    public List<String> names(String name) {
        List<String> names = new ArrayList<>();
        if (values.get(name) instanceof List<?> list) {
            for (Object each : list) {
                if (each instanceof String text) {
                    names.add(text);
                }
            }
        }
        return names;
    }

    /** The numbers of a page inside this one, by their names. */
    public Map<String, Integer> numbers(String name) {
        Map<String, Integer> numbers = new LinkedHashMap<>();
        page(name).ifPresent(page -> page.values.forEach((key, value) -> {
            if (value instanceof Number number) {
                numbers.put(key, number.intValue());
            }
        }));
        return numbers;
    }

    public Page with(String name, Page page) {
        return put(name, page);
    }

    public Page with(String name, int number) {
        return put(name, number);
    }

    public Page with(String name, boolean flag) {
        return put(name, (byte) (flag ? 1 : 0));
    }

    /** An empty text is as good as none, and takes the name away. */
    public Page with(String name, String text) {
        return text.isEmpty() ? without(name) : put(name, text);
    }

    public Page with(String name, Collection<String> names) {
        return put(name, List.copyOf(names));
    }

    public Page with(String name, Map<String, Integer> numbers) {
        return put(name, new Page(new LinkedHashMap<>(numbers)));
    }

    public Page without(String name) {
        Map<String, Object> fewer = new LinkedHashMap<>(values);
        fewer.remove(name);
        return new Page(fewer);
    }

    private Page put(String name, Object value) {
        Map<String, Object> more = new LinkedHashMap<>(values);
        more.put(name, value);
        return new Page(more);
    }
}
