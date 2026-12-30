package dev.doomforge.folk.core;

/** What somebody says in passing, one thing after another: nothing twice until all of it has been said. */
public final class Sayings {
    private final Who who;
    private int next;

    /** @param from where to begin, so that it is not always the same */
    public Sayings(Who who, int from) {
        this.who = who;
        next = Math.floorMod(from, who.sayings());
    }

    /** The key of its text. */
    public String next() {
        String key = "saga.doomforge.folk." + who.id() + "." + (next + 1);
        next = (next + 1) % who.sayings();
        return key;
    }
}
