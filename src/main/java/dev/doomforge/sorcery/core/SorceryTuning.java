package dev.doomforge.sorcery.core;

/** Tunable numbers for sorcery; the config layer builds one of these. */
public record SorceryTuning(boolean enabled, float maxEssence, float regenPerSecond, int regenDelayTicks,
        float boltMinCost, float boltMaxCost, float boltMinDamage, float boltMaxDamage,
        int boltChargeTicks, int boltCancelTicks, int boltCooldownTicks, double boltSpeed, double boltRange,
        float aegisCost, int aegisTicks, int aegisCooldownTicks, double aegisConeDegrees,
        float repulsionCost, int repulsionCooldownTicks, double repulsionRadius,
        double repulsionHorizontal, double repulsionVertical, float repulsionDamage,
        double aimToleranceDegrees, int chargeSlackTicks,
        FarnessTuning farness, ConvergenceTuning convergence, EdgeTuning edge) {

    public static SorceryTuning defaults() {
        return new SorceryTuning(true, 100, 4, 30, 15, 35, 5, 12, 20, 60, 10, 2.5, 40,
                25, 20, 80, 120, 30, 120, 5, 1.5, 0.4, 2, 60, 2,
                FarnessTuning.defaults(), ConvergenceTuning.defaults(), EdgeTuning.defaults());
    }

    public SorceryTuning withEnabled(boolean value) {
        return new SorceryTuning(value, maxEssence, regenPerSecond, regenDelayTicks, boltMinCost, boltMaxCost,
                boltMinDamage, boltMaxDamage, boltChargeTicks, boltCancelTicks, boltCooldownTicks, boltSpeed,
                boltRange, aegisCost, aegisTicks, aegisCooldownTicks, aegisConeDegrees, repulsionCost,
                repulsionCooldownTicks, repulsionRadius, repulsionHorizontal, repulsionVertical, repulsionDamage,
                aimToleranceDegrees, chargeSlackTicks, farness, convergence, edge);
    }

    public SorceryTuning withMaxEssence(float value) {
        return new SorceryTuning(enabled, value, regenPerSecond, regenDelayTicks, boltMinCost, boltMaxCost,
                boltMinDamage, boltMaxDamage, boltChargeTicks, boltCancelTicks, boltCooldownTicks, boltSpeed,
                boltRange, aegisCost, aegisTicks, aegisCooldownTicks, aegisConeDegrees, repulsionCost,
                repulsionCooldownTicks, repulsionRadius, repulsionHorizontal, repulsionVertical, repulsionDamage,
                aimToleranceDegrees, chargeSlackTicks, farness, convergence, edge);
    }

    public SorceryTuning withRegenPerSecond(float value) {
        return new SorceryTuning(enabled, maxEssence, value, regenDelayTicks, boltMinCost, boltMaxCost,
                boltMinDamage, boltMaxDamage, boltChargeTicks, boltCancelTicks, boltCooldownTicks, boltSpeed,
                boltRange, aegisCost, aegisTicks, aegisCooldownTicks, aegisConeDegrees, repulsionCost,
                repulsionCooldownTicks, repulsionRadius, repulsionHorizontal, repulsionVertical, repulsionDamage,
                aimToleranceDegrees, chargeSlackTicks, farness, convergence, edge);
    }

    /** For the bolts of somebody who is not a player: as fast and as strong as they say. */
    public SorceryTuning withBolt(double speed, double range, float fullDamage) {
        return new SorceryTuning(enabled, maxEssence, regenPerSecond, regenDelayTicks, boltMinCost, boltMaxCost,
                boltMinDamage, fullDamage, boltChargeTicks, boltCancelTicks, boltCooldownTicks, speed,
                range, aegisCost, aegisTicks, aegisCooldownTicks, aegisConeDegrees, repulsionCost,
                repulsionCooldownTicks, repulsionRadius, repulsionHorizontal, repulsionVertical, repulsionDamage,
                aimToleranceDegrees, chargeSlackTicks, farness, convergence, edge);
    }

    /** The same for their repulsion. */
    public SorceryTuning withRepulsion(double radius, double horizontal, double vertical, float damage) {
        return new SorceryTuning(enabled, maxEssence, regenPerSecond, regenDelayTicks, boltMinCost, boltMaxCost,
                boltMinDamage, boltMaxDamage, boltChargeTicks, boltCancelTicks, boltCooldownTicks, boltSpeed,
                boltRange, aegisCost, aegisTicks, aegisCooldownTicks, aegisConeDegrees, repulsionCost,
                repulsionCooldownTicks, radius, horizontal, vertical, damage,
                aimToleranceDegrees, chargeSlackTicks, farness, convergence, edge);
    }

    /** Essence cost of a cast; only the bolt depends on its charge. */
    public float cost(Spell spell, int chargeTicks) {
        return switch (spell) {
            case BOLT -> BoltMath.cost(chargeTicks, this);
            case AEGIS -> aegisCost;
            case REPULSION -> repulsionCost;
            case FARNESS -> farness.startCost();
            case CONVERGENCE -> convergence.cost();
            case ARCANE_EDGE -> edge.cost();
        };
    }

    /** Ticks before the same spell can be cast again. */
    public int cooldownTicks(Spell spell) {
        return switch (spell) {
            case BOLT -> boltCooldownTicks;
            case AEGIS -> aegisCooldownTicks;
            case REPULSION -> repulsionCooldownTicks;
            case FARNESS -> farness.cooldownTicks();
            case CONVERGENCE -> convergence.cooldownTicks();
            case ARCANE_EDGE -> edge.cooldownTicks();
        };
    }
}
