package dev.doomforge.rival.core;

import dev.doomforge.foe.core.Against;
import dev.doomforge.foe.core.Attack;

/**
 * An attack of its own that a rival knows on top of those of its kind. Whatever is special about it happens when
 * the blow lands, which the body is told about.
 *
 * @param nearest  blocks from which it is worth making
 * @param furthest and up to which
 * @param everyMin ticks from one to the next, at least; {@code everyMax}, at most
 * @param against  whom it is for
 */
public record Trick(String name, Attack attack, double nearest, double furthest, int everyMin, int everyMax,
        Against against) {
    public Trick(String name, Attack attack, double nearest, double furthest, int everyMin, int everyMax) {
        this(name, attack, nearest, furthest, everyMin, everyMax, Against.ANY);
    }
}
