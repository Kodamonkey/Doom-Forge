package dev.doomforge.combat.core;

/** Something that happened to hit number {@code hit} (from 0), started by the press numbered {@code seq}. */
public record ComboEvent(Type type, int hit, int seq) {
    public enum Type { STARTED, IMPACT, ENDED, CANCELLED }
}
