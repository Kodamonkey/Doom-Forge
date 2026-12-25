package dev.doomforge.murk.core;

/**
 * What the owner of a world can change about where the fog is.
 *
 * @param share      part of the map with fog over it, from 0 to 1
 * @param safeRadius blocks around the world's spawn with none
 * @param floor      height under which there is none
 * @param top        height its ceiling waves around
 */
public record FieldShape(double share, int safeRadius, int floor, int top) {
    public static FieldShape defaults() {
        return new FieldShape(0.25, 250, 45, 82);
    }
}
