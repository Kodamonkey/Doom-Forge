package dev.doomforge.combat.core;

import java.util.List;

/** Who a hit reaches: the target aimed at and the others caught in the arc, by id. */
public record ArcResult(int principal, List<Integer> secondaries) {
    public static final ArcResult NONE = new ArcResult(-1, List.of());

    public ArcResult {
        secondaries = List.copyOf(secondaries);
    }

    public boolean hitsAnything() { return !equals(NONE); }
}
