package dev.doomforge.rival.core;

/**
 * Numbers of the Anvilbreaker; the config layer builds one of these.
 *
 * @param harm          multiplies the damage of everything he does
 * @param openTicks     how long he stays on his knees after bringing a pillar down
 * @param openShare     part of a blow that he takes meanwhile
 * @param behindShare   the same from behind, at any time
 * @param criticalShare the same for a critical, from anywhere
 * @param plungeShare   the same for a plunge
 * @param shutShare     the same for everything else: his crust stops the rest
 * @param mostPerHit    health that one blow can take from him at most
 */
public record GormTuning(RivalBody body, float harm, int openTicks, float openShare, float behindShare, float criticalShare,
        float plungeShare, float shutShare, float mostPerHit) {
    public static GormTuning defaults() {
        return new GormTuning(new RivalBody(180, 14, 2.8, 4), 1, 80, 1, 0.6f, 0.5f, 0.8f, 0.15f, 30);
    }
}
