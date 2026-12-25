package dev.doomforge.ruin.core;

import java.util.List;

/** Where the guardian of a ruin fights, in the coordinates of its drawing. */
public record Stage(Spot centre, int radius, Spot entrance, List<Spot> pillars) {
    public Stage {
        pillars = List.copyOf(pillars);
    }

    Stage turned(int quarters) {
        return new Stage(centre.turned(quarters), radius, entrance.turned(quarters),
                pillars.stream().map(p -> p.turned(quarters)).toList());
    }
}
