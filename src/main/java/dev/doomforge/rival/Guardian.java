package dev.doomforge.rival;

/**
 * A boss that belongs to a place. {@code ember_trap} calls {@link #settle} right after it appears. When it dies it
 * calls {@code EmberTraps.spend}; if everyone leaves it heals, and if it is ever gone without dying the trap makes
 * another one.
 */
public interface Guardian {
    void settle(Arena arena);
}
