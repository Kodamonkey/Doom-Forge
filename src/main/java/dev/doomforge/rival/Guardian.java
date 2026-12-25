package dev.doomforge.rival;

import javax.annotation.Nullable;

/**
 * A boss that belongs to a place. {@code ember_trap} calls {@link #settle} right after it appears. When it dies it
 * calls {@code EmberTraps.spend}; if everyone leaves it heals, and if it is ever gone without dying the trap makes
 * another one. One that is a {@link Rival} only has to answer {@link Rival#onDefeat} with {@link Vigil#fallen}: the
 * tombstones of whoever it kills already go to the entrance, with its name.
 */
public interface Guardian {
    void settle(Arena arena);

    /** Its place, or null for one that came out of an egg or a command. */
    @Nullable
    Arena arena();
}
