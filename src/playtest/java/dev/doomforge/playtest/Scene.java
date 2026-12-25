package dev.doomforge.playtest;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.BooleanSupplier;

/** One situation to play: what to do at which tick after the world was put back in order. */
final class Scene {
    final String name;
    final TreeMap<Integer, List<Runnable>> steps = new TreeMap<>();

    /** The world is looked at just as it was opened, not put in order first. */
    boolean asLoaded;
    boolean terrain;
    final Map<Integer, Wait> waits = new HashMap<>();

    Scene(String name) {
        this.name = name;
    }

    Scene at(int tick, Runnable step) {
        steps.computeIfAbsent(tick, t -> new ArrayList<>()).add(step);
        return this;
    }

    Scene during(int from, int to, Runnable step) {
        for (int t = from; t <= to; t++) {
            at(t, step);
        }
        return this;
    }

    Scene shots(Playtest play, int... ticks) {
        for (int t : ticks) {
            at(t, () -> play.shot("t" + (t < 10 ? "0" : "") + t));
        }
        return this;
    }

    Scene asLoaded() {
        asLoaded = true;
        return this;
    }

    /**
     * Plays in a real landscape instead of on the flat world: only with {@code -Pterrain=<seed>}, and then only those
     * that say so. The world has its own mountains, trees and structures, nothing is cleared at the start, and it
     * takes time to appear: use {@link #until} after going anywhere.
     */
    Scene inTerrain() {
        terrain = true;
        return this;
    }

    /** At this tick the clock of the scene stops until something happens. It is a failed check if it never does. */
    Scene until(int tick, String what, int atMostTicks, BooleanSupplier happened) {
        waits.put(tick, new Wait(what, atMostTicks, happened));
        return this;
    }

    record Wait(String what, int atMostTicks, BooleanSupplier happened) {
    }

    int lastTick() {
        return steps.lastKey();
    }
}
