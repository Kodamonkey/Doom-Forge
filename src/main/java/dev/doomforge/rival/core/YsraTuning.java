package dev.doomforge.rival.core;

/**
 * The numbers of Ysra (first version design, section 12) on top of those of an arcanist. Times in ticks.
 *
 * @param veil share of a hit that goes through her veils while her hands are free; casting or staggered she takes it whole
 */
public record YsraTuning(ArcanistTuning arcanist, Fan fan, Blink blink, Dark dark, float veil) {
    /**
     * How much lighter on her feet than the other rivals. As quick as them, somebody who only runs at her and strikes
     * wins four duels in ten.
     */
    public static final double LIGHTNESS = 1.15;

    /**
     * Three bolts at once, wide enough to pass between two of them.
     *
     * @param turn degrees from the middle one to each side
     */
    public record Fan(float damage, float turn, int windup, int recovery, int everyMin, int everyMax) {}

    /**
     * From one pillar to another.
     *
     * @param ticks    folded, while a light says where she is going to be
     * @param clear    blocks around the place without anybody, or she does not choose it
     * @param taken    whoever stands this close to it when she is about to come out keeps her from it
     * @param lost     ticks she reels after that
     */
    public record Blink(int ticks, int everyMin, int everyMax, double clear, double taken, int lost) {}

    /** @param from share of her health at which she puts out the light */
    public record Dark(double from, int windup, int recovery) {}

    public static YsraTuning defaults() {
        ArcanistTuning a = ArcanistTuning.defaults();
        ArcanistTuning.Bolts b = a.bolts();
        ArcanistTuning.Repulsion r = a.repulsion();
        return new YsraTuning(a.withBody(new RivalBody(110, 6, 4, 4.2))
                .withBolts(new ArcanistTuning.Bolts(6, 11, b.speed(), 7f, 12, 8, 54, 12, 24, 14, 200, 280))
                // Harder than any other: whoever fights her with their back near the rim goes over it.
                .withRepulsion(new ArcanistTuning.Repulsion(r.damage(), r.windup(), r.recovery(), r.every(), r.within(),
                        r.patience(), r.radius(), 2.2, 0.7))
                .withEscape(new ArcanistTuning.Escape(3, 60, 0.25, 60)),
                new Fan(6.5f, 18, 18, 16, 120, 200), new Blink(14, 300, 420, 5, 2, 24), new Dark(0.5, 36, 16), 0.6f);
    }
}
