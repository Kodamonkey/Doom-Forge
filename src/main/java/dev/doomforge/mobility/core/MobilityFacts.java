package dev.doomforge.mobility.core;

import dev.doomforge.progress.core.Ability;
import java.util.EnumSet;
import java.util.Set;

/**
 * Snapshot of everything the rules need to know about the player at one moment.
 *
 * @param known what the player has learned
 * @param wall  the wall to jump off, or null; only looked for when a wall jump is asked for
 * @param ledge the edge to hang from, or null; only looked for when that is asked for
 * @param vault what to go over, in the same way
 */
public record MobilityFacts(Set<Flag> flags, float stamina, long gameTime, Set<Ability> known, Wall wall, Ledge ledge, Vault vault) {
    public MobilityFacts(Set<Flag> flags, float stamina, long gameTime, Set<Ability> known, Wall wall) {
        this(flags, stamina, gameTime, known, wall, null, null);
    }

    public boolean has(Flag flag) {
        return flags.contains(flag);
    }

    /** The same without whatever locks the player: for a move that comes out of it. */
    public MobilityFacts unlocked() {
        Set<Flag> free = EnumSet.noneOf(Flag.class);
        free.addAll(flags);
        free.remove(Flag.MOVEMENT_LOCKED);
        return new MobilityFacts(free, stamina, gameTime, known, wall, ledge, vault);
    }

    public MobilityFacts withWall(Wall wall) {
        return new MobilityFacts(flags, stamina, gameTime, known, wall, ledge, vault);
    }

    /** @param smooth nobody can hold on to it */
    public MobilityFacts withLedge(Ledge ledge, boolean smooth) {
        Set<Flag> all = EnumSet.noneOf(Flag.class);
        all.addAll(flags);
        if (smooth) all.add(Flag.SMOOTH_EDGE);
        return new MobilityFacts(all, stamina, gameTime, known, wall, ledge, vault);
    }

    public MobilityFacts withVault(Vault vault) {
        return new MobilityFacts(flags, stamina, gameTime, known, wall, ledge, vault);
    }
}
