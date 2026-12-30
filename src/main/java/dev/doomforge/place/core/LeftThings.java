package dev.doomforge.place.core;

import dev.doomforge.saga.core.Page;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * What was a player's on the floor of a place when they were gone from it all at once, and did not fit in their pack. It is
 * on the travel page of their record until it can be given to them: on the floor, it would be for whoever comes next.
 */
public final class LeftThings {
    private static final String NAME = "left";

    private LeftThings() {
    }

    /** In the order in which they were left. Anything there that is not a thing is not told. */
    public static List<Page> of(Page travel) {
        List<Page> things = new ArrayList<>();
        travel.page(NAME).ifPresent(left -> left.values().values().forEach(each -> {
            if (each instanceof Page thing) {
                things.add(thing);
            }
        }));
        return things;
    }

    /** These, after those that were already waiting. */
    public static Page and(Page travel, List<Page> more) {
        List<Page> all = of(travel);
        all.addAll(more);
        return only(travel, all);
    }

    /** These and no others. */
    public static Page only(Page travel, List<Page> things) {
        if (things.isEmpty()) {
            return travel.without(NAME);
        }
        Map<String, Object> left = new LinkedHashMap<>();
        for (Page thing : things) {
            left.put(Integer.toString(left.size()), thing);
        }
        return travel.with(NAME, new Page(left));
    }
}
