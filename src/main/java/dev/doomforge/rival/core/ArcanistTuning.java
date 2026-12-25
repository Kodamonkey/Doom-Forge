package dev.doomforge.rival.core;

/** The numbers of an arcanist (fights design, 10.4); the config layer builds one of these. Times in ticks. */
public record ArcanistTuning(RivalBody body, Bolts bolts, Aegis aegis, Repulsion repulsion, Escape escape, Palm palm) {
    /**
     * @param near  the distance it keeps, at least; {@code far}, at most
     * @param speed blocks per tick: slower than the player's
     */
    public record Bolts(double near, double far, double speed, float damage, int windup, int recovery, int every,
            float chargedDamage, int chargedWindup, int chargedRecovery, int chargedEveryMin, int chargedEveryMax) {
    }

    /** @param within blocks at which a blow that begins makes it raise the shield */
    public record Aegis(int ticks, int every, double within) {
    }

    /**
     * @param within   somebody closer than this for {@code patience} ticks is thrown away
     * @param radius   how far it reaches
     */
    public record Repulsion(float damage, int windup, int recovery, int every, double within, int patience,
            double radius, double push, double lift) {
    }

    /**
     * @param hits       taken in a row that make it leap back, once every {@code every}
     * @param stepChance of stepping aside from a blow, once every {@code stepEvery}
     */
    public record Escape(int hits, int every, double stepChance, int stepEvery) {
    }

    /** Its bare hand: the only blow of its own that steel answers. */
    public record Palm(float damage, int windup, int recovery, double reach) {
    }

    public static ArcanistTuning defaults() {
        return new ArcanistTuning(new RivalBody(80, 4, 4, 4),
                new Bolts(8, 14, 1.2, 7, 12, 8, 50, 10, 24, 14, 200, 280),
                new Aegis(20, 80, 3),
                new Repulsion(3, 12, 14, 70, 3, 10, 5, 1.5, 0.4),
                new Escape(3, 35, 0.5, 40),
                new Palm(2, 10, 14, 2.2));
    }

    public ArcanistTuning withBody(RivalBody value) {
        return new ArcanistTuning(value, bolts, aegis, repulsion, escape, palm);
    }

    public ArcanistTuning withBolts(Bolts value) {
        return new ArcanistTuning(body, value, aegis, repulsion, escape, palm);
    }

    public ArcanistTuning withAegis(Aegis value) {
        return new ArcanistTuning(body, bolts, value, repulsion, escape, palm);
    }

    public ArcanistTuning withRepulsion(Repulsion value) {
        return new ArcanistTuning(body, bolts, aegis, value, escape, palm);
    }

    public ArcanistTuning withEscape(Escape value) {
        return new ArcanistTuning(body, bolts, aegis, repulsion, value, palm);
    }
}
