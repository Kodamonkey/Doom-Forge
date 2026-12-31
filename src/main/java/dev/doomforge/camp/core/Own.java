package dev.doomforge.camp.core;

import dev.doomforge.ruin.core.Spot;

/** A block that they brought: it goes with them. */
public record Own(Thing thing, Spot at) {
    public enum Thing { BELL, BOX, VEIL, BALE }

    Own turned(int quarters) { return new Own(thing, at.turned(quarters)); }
}
