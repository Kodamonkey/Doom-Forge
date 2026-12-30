package dev.doomforge.saga.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** Sets of things that are saved by their names. */
final class Names {
    private Names() {
    }

    static <E extends Enum<E>> Set<E> read(Page page, String list, Class<E> kind) {
        Set<E> known = EnumSet.noneOf(kind);
        List<String> names = page.names(list);
        for (E each : kind.getEnumConstants()) {
            if (names.contains(each.name())) {
                known.add(each);
            }
        }
        return known;
    }

    /** All of {@code now}, and those of the page that no version up to this one has ever heard of. */
    static <E extends Enum<E>> Page write(Page page, String list, Class<E> kind, Set<E> now) {
        List<String> names = new ArrayList<>();
        for (E each : kind.getEnumConstants()) {
            if (now.contains(each)) {
                names.add(each.name());
            }
        }
        for (String name : page.names(list)) {
            if (!names.contains(name) && !exists(kind, name)) {
                names.add(name);
            }
        }
        return page.with(list, names);
    }

    private static <E extends Enum<E>> boolean exists(Class<E> kind, String name) {
        for (E each : kind.getEnumConstants()) {
            if (each.name().equals(name)) return true;
        }
        return false;
    }

    static <E extends Enum<E>> Set<E> copy(Collection<E> some, Class<E> kind) {
        Set<E> copy = EnumSet.noneOf(kind);
        copy.addAll(some);
        return Collections.unmodifiableSet(copy);
    }
}
