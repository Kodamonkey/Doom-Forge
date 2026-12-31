package dev.doomforge.foe;

/** A creature whose death is loud, unless it is killed in silence. */
public interface DiesQuietly {
    /** Whether the blow that comes now does it. */
    void dieQuietly(boolean quietly);
}
