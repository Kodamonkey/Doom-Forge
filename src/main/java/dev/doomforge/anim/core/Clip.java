package dev.doomforge.anim.core;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/**
 * An animation.
 *
 * @param contactTick when the weapon lands, or -1 if the clip has no such mark
 */
public record Clip(int lengthTicks, int contactTick, Layer layer, boolean loop, Map<Part, Track> parts,
        Map<FpPart, Track> firstPerson) {
    public Clip {
        parts = copy(Part.class, parts);
        firstPerson = copy(FpPart.class, firstPerson);
    }

    private static <K extends Enum<K>> Map<K, Track> copy(Class<K> type, Map<K, Track> from) {
        Map<K, Track> out = new EnumMap<>(type);
        out.putAll(from);
        return Collections.unmodifiableMap(out);
    }
}
