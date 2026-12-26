package dev.doomforge.guide.core;

import java.util.Locale;

/** The chapters of the quick guide, in the order they are listed. */
public enum Chapter {
    NEXT, CONTROLS, FIGHT, ABILITIES, MATERIALS, MURK;

    public String id() { return name().toLowerCase(Locale.ROOT); }
}
