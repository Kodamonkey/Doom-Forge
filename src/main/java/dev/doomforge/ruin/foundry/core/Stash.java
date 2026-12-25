package dev.doomforge.ruin.foundry.core;

/** What is inside a chest: {@code doomforge:chests/foundry_<name>}. */
public enum Stash {
    STORES, ARMOURY, TREASURE;

    public String id() {
        return "foundry_" + name().toLowerCase(java.util.Locale.ROOT);
    }
}
