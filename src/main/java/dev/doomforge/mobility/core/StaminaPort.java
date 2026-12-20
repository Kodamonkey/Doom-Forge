package dev.doomforge.mobility.core;

/** Consumes stamina on the server; returns false if the player could not pay. */
@FunctionalInterface
public interface StaminaPort {
    boolean consume(float amount);
}
