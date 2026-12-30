package dev.doomforge.saga.core;

import dev.doomforge.progress.core.ProgressState;

/** Whether somebody had already played in this world when the saga meets them. */
public final class Past {
    private Past() {
    }

    /**
     * Any trace is enough: each of them may be missing from a world that was copied by halves.
     *
     * @param forges how many they know
     * @param rivals how many they have beaten, of any kind
     * @param deep   how many times they have beaten the last smith
     * @param ticks  how long they have played here
     */
    public static boolean of(ProgressState state, int forges, int rivals, int deep, int ticks) {
        return ticks > 0 || forges > 0 || rivals > 0 || deep > 0 || state.earned() > 0 || !state.known().isEmpty()
                || !state.seals().isEmpty();
    }
}
