package dev.doomforge.place.core;

import java.util.Locale;

/** The places of the held days. Saved by name: new ones go at the end. */
public enum PlaceId {
    /** Eight small rooms inside the fire, each for one player alone: to learn and to try things out. */
    SMALL_ANVIL(5);

    private final int cell;

    PlaceId(int cell) {
        this.cell = cell;
    }

    /** Which of the {@link Cells} is its own. */
    public int cell() { return cell; }

    /** Its name on the disk and in the texts. */
    public String id() { return name().toLowerCase(Locale.ROOT); }
}
