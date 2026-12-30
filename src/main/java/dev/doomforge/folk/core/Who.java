package dev.doomforge.folk.core;

import java.util.Locale;
import java.util.Optional;

/** The people who come back. Saved by name: new ones go at the end. */
public enum Who {
    ZARZA(4, "saga.doomforge.folk.zarza.alert"),
    YESCA(4, "saga.doomforge.folk.there");

    private final int sayings;
    private final String shout;

    Who(int sayings, String shout) {
        this.sayings = sayings;
        this.shout = shout;
    }

    /** Their name on the disk, in the scenes and in the texts. */
    public String id() { return name().toLowerCase(Locale.ROOT); }

    /** How many things they have to say while nothing happens. */
    public int sayings() { return sayings; }

    /** What they call out when an enemy comes: six words at most. */
    public String shout() { return shout; }

    public static Optional<Who> of(String id) {
        for (Who who : values()) {
            if (who.id().equals(id)) {
                return Optional.of(who);
            }
        }
        return Optional.empty();
    }
}
