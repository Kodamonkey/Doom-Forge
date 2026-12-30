package dev.doomforge.story.core;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;

/**
 * What each of those who died in a scene had heard of it by then, as {@link ScenePlay#heard} counts it. What was said to the
 * others after their death, they have not heard.
 */
public record Heard(Map<UUID, Integer> upTo) {
    public static final Heard NOTHING = new Heard(Map.of());

    public Heard {
        upTo = Map.copyOf(upTo);
    }

    /** Where to go on from for all of these: nobody misses a line because somebody else had heard it. */
    public int from(Collection<UUID> now) {
        return now.stream().mapToInt(who -> upTo.getOrDefault(who, 0)).min().orElse(0);
    }
}
