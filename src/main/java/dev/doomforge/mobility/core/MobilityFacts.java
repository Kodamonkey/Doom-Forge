package dev.doomforge.mobility.core;

import java.util.Set;

/** Snapshot of everything the rules need to know about the player at one moment. */
public record MobilityFacts(Set<Flag> flags, float stamina, float costMultiplier, long gameTime) {
    public boolean has(Flag flag) {
        return flags.contains(flag);
    }
}
