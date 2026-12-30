package dev.doomforge.folk.core;

import dev.doomforge.saga.core.Spot;

/**
 * Where somebody lives: the block where they stand.
 *
 * @param facing where they look while they work, in degrees, as Minecraft turns a body
 */
public record Home(Spot at, int facing) {
}
