package dev.doomforge.mobility.core;

import dev.doomforge.progress.core.Ability;
import java.util.EnumSet;
import java.util.Set;

/**
 * Snapshot of everything the rules need to know about the player at one moment.
 *
 * @param known what the player has learned
 * @param wall  the wall to jump off, or null; only looked for when a wall jump is asked for
 */
public record MobilityFacts(Set<Flag> flags, float stamina, long gameTime, Set<Ability> known, Wall wall) {
    public boolean has(Flag flag) {
        return flags.contains(flag);
    }

    /** The same without whatever locks the player: for a move that comes out of it. */
    public MobilityFacts unlocked() {
        Set<Flag> free = EnumSet.noneOf(Flag.class);
        free.addAll(flags);
        free.remove(Flag.MOVEMENT_LOCKED);
        return new MobilityFacts(free, stamina, gameTime, known, wall);
    }

    public MobilityFacts withWall(Wall wall) {
        return new MobilityFacts(flags, stamina, gameTime, known, wall);
    }
}
