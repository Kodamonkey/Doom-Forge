package dev.doomforge.playtest;

import java.util.List;

/** Monsters that warn, take turns and stagger. */
final class FoeScenes {
    private final Playtest t;

    FoeScenes(Playtest t) {
        this.t = t;
    }

    List<Scene> all() {
        return List.of();
    }
}
