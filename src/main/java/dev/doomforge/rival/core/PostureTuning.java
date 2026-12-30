package dev.doomforge.rival.core;

/**
 * What wears a rival's posture down (fights design, 10.2). Times in ticks.
 *
 * @param regenDelay  ticks without losing any before it comes back
 * @param brokenTicks how long it is helpless once it has none
 * @param hit         a blocked hit of the combo; {@code lastHit}, its third
 * @param light       times that for daggers; {@code heavy}, for a greatsword
 * @param parried     a parry of one of its blows
 * @param guardedCritical a critical against its guard, that goes through
 * @param critical    a critical against its open body
 * @param convergence that spell against its guard; {@code bareConvergence}, against its open body
 */
public record PostureTuning(float max, float regenPerSecond, int regenDelay, int brokenTicks, float hit, float lastHit,
        float light, float heavy, float parried, float guardedCritical, float critical, float repulsion, float bolt,
        float chargedBolt, float convergence, float bareConvergence) {
    /** Without the new core that spell takes nothing from whoever is not covered. */
    public PostureTuning(float max, float regenPerSecond, int regenDelay, int brokenTicks, float hit, float lastHit,
            float light, float heavy, float parried, float guardedCritical, float critical, float repulsion, float bolt,
            float chargedBolt, float convergence) {
        this(max, regenPerSecond, regenDelay, brokenTicks, hit, lastHit, light, heavy, parried, guardedCritical, critical,
                repulsion, bolt, chargedBolt, convergence, 0);
    }

    public static PostureTuning defaults() {
        return new PostureTuning(100, 15, 40, 60, 8, 12, 0.5f, 1.25f, 35, 60, 30, 20, 10, 25, 100);
    }

    /** The same, with another toll for each parry. */
    public PostureTuning withParried(float value) {
        return new PostureTuning(max, regenPerSecond, regenDelay, brokenTicks, hit, lastHit, light, heavy, value,
                guardedCritical, critical, repulsion, bolt, chargedBolt, convergence, bareConvergence);
    }

    public PostureTuning withMax(float value) {
        return new PostureTuning(value, regenPerSecond, regenDelay, brokenTicks, hit, lastHit, light, heavy, parried,
                guardedCritical, critical, repulsion, bolt, chargedBolt, convergence, bareConvergence);
    }

    public PostureTuning withBareConvergence(float value) {
        return new PostureTuning(max, regenPerSecond, regenDelay, brokenTicks, hit, lastHit, light, heavy, parried,
                guardedCritical, critical, repulsion, bolt, chargedBolt, convergence, value);
    }
}
