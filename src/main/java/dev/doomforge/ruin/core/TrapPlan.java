package dev.doomforge.ruin.core;

import java.util.List;

/**
 * What an {@code ember_trap} holds. Kinds that do not exist are skipped when it wakes.
 *
 * @param groups what comes out, all at once
 * @param wake   blocks at which a player who can be seen wakes it
 */
public record TrapPlan(List<Group> groups, int wake) {
    /** @param kind id of the entity type, such as {@code doomforge:cinderling} */
    public record Group(String kind, int count) {}

    public TrapPlan {
        groups = List.copyOf(groups);
    }

    public static TrapPlan of(int wake, Group... groups) {
        return new TrapPlan(List.of(groups), wake);
    }
}
