package dev.doomforge.ruin.core;

/** A cell of a drawing. */
public record Spot(int x, int y, int z) {
    /** Clockwise around the middle. */
    public Spot turned(int quarters) {
        Spot spot = this;
        for (int i = 0; i < (quarters & 3); i++) {
            spot = new Spot(-spot.z, y, spot.x);
        }
        return spot;
    }
}
