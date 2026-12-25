package dev.doomforge.playtest;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;

/** One situation to play: what to do at which tick after the world was put back in order. */
final class Scene {
    final String name;
    final TreeMap<Integer, List<Runnable>> steps = new TreeMap<>();

    /** The world is looked at just as it was opened, not put in order first. */
    boolean asLoaded;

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

    int lastTick() {
        return steps.lastKey();
    }
}
