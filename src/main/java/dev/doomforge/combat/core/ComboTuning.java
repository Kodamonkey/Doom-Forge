package dev.doomforge.combat.core;

import java.util.List;

/** Tunable numbers for the weapon combo; the config layer builds one of these. */
public record ComboTuning(boolean enabled, List<HitSpec> hits, int chainWindowTicks, double reachBonus,
        double arcDegrees, float secondaryFraction, int serverSlackTicks) {
    private static final List<HitSpec> DEFAULT_HITS = List.of(
            new HitSpec(3, 8, 0.75f, 0.25f),
            new HitSpec(3, 8, 0.75f, 0.25f),
            new HitSpec(5, 12, 1.10f, 0.5f));

    public ComboTuning {
        hits = hits.isEmpty() ? DEFAULT_HITS : List.copyOf(hits);
    }

    public static ComboTuning defaults() {
        return new ComboTuning(true, DEFAULT_HITS, 10, 0.0, 100.0, 0.5f, 2);
    }

    /** The hit at {@code index}, wrapping around the end of the combo. */
    public HitSpec hit(int index) { return hits.get(Math.floorMod(index, hits.size())); }

    public int hitCount() { return hits.size(); }

    /** Ticks after a hit ends during which the next press still continues the combo. */
    public int chainWindow(boolean server) { return chainWindowTicks + (server ? serverSlackTicks : 0); }

    public ComboTuning withEnabled(boolean value) {
        return new ComboTuning(value, hits, chainWindowTicks, reachBonus, arcDegrees, secondaryFraction,
                serverSlackTicks);
    }
}
