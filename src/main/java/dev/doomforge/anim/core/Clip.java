package dev.doomforge.anim.core;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/**
 * An animation.
 *
 * @param contactTick when the weapon lands, or -1 if the clip has no such mark
 * @param loopFrom    tick a loop goes back to when it ends; what comes before plays only once, as an entry
 * @param blendTicks  how long it takes to leave the pose of the clip before it
 */
public record Clip(int lengthTicks, int contactTick, Layer layer, boolean loop, int loopFrom, float blendTicks,
        Map<Part, Track> parts, Map<FpPart, Track> firstPerson) {
    public Clip {
        parts = copy(Part.class, parts);
        firstPerson = copy(FpPart.class, firstPerson);
    }

    /** Blends as fast as they do unless they say otherwise. */
    public Clip(int lengthTicks, int contactTick, Layer layer, boolean loop, int loopFrom, Map<Part, Track> parts,
            Map<FpPart, Track> firstPerson) {
        this(lengthTicks, contactTick, layer, loop, loopFrom, ClipPlayback.FADE_IN_TICKS, parts, firstPerson);
    }

    /** Without an entry. */
    public Clip(int lengthTicks, int contactTick, Layer layer, boolean loop, Map<Part, Track> parts,
            Map<FpPart, Track> firstPerson) {
        this(lengthTicks, contactTick, layer, loop, 0, parts, firstPerson);
    }

    /** Has fingers: the first-person view draws the hand that makes it. */
    public boolean gesture() {
        for (FpPart part : firstPerson.keySet()) {
            if (part.ordinal() >= FpPart.THUMB.ordinal()) return true;
        }
        return false;
    }

    /** Each hand has a weapon and a movement of its own, also in first person. */
    public boolean twoHanded() {
        return firstPerson.containsKey(FpPart.LEFT_ARM) && !gesture();
    }

    private static <K extends Enum<K>> Map<K, Track> copy(Class<K> type, Map<K, Track> from) {
        Map<K, Track> out = new EnumMap<>(type);
        out.putAll(from);
        return Collections.unmodifiableMap(out);
    }
}
