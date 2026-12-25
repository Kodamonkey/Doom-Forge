package dev.doomforge.deep.core;

/**
 * Numbers of the last smith; the config layer builds one of these.
 *
 * @param harm       multiplies the damage of everything he does
 * @param openShare  part of a blow that he takes while the furnace in his chest stands open
 * @param shutShare  the same the rest of the time
 * @param mostPerHit health that one blow can take from him at most
 */
public record VhalTuning(double health, double armor, float harm, float posture, double wakeWithin,
        float openShare, float shutShare, float mostPerHit) {
    public static VhalTuning defaults() {
        return new VhalTuning(500, 10, 1, 200, 14, 0.7f, 0.25f, 40);
    }
}
