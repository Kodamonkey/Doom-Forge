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

    /** The key of its text. The same one until it has been {@link #said}. */
    public String next() { return "saga.doomforge.folk." + who.id() + "." + (next + 1); }

    public void said() { next = (next + 1) % who.sayings(); }
}
