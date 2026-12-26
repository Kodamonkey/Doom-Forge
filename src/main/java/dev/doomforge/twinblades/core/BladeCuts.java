package dev.doomforge.twinblades.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** When each blade cuts in the clips of the twin blades branch, to draw its trail then and not as the hand comes back. */
public final class BladeCuts {
    /** Ticks to light up and to go out, within the cut. */
    private static final float EDGE = 0.5f;

    /** From one tick of the drawing to another, with the blade of the left hand or of the right one. */
    private record Cut(boolean left, float from, float to) {}

    private static final Map<String, List<Cut>> CUTS = Map.of(
            "wind_blade", List.of(right(3.8f, 6.3f), left(3.1f, 6)),
            "steel_cross", List.of(right(3.7f, 6.2f), left(4, 6.6f)),
            "back_edge", List.of(right(3, 5.2f), left(4.3f, 6.8f)),
            "blade_storm", storm(),
            "twin_slash_1", List.of(right(0.9f, 3), left(2.7f, 5)),
            "twin_slash_2", List.of(right(0.9f, 3), left(2.7f, 5)),
            "twin_slash_3", List.of(right(1.7f, 4.2f), left(3.5f, 6.2f)));

    private BladeCuts() {
    }

    /**
     * How brightly a blade shines at this tick of the drawing, 0 to 1.
     *
     * @param clip its file name, without the mod's
     */
    public static float strength(String clip, boolean left, float tick) {
        float most = 0;
        for (Cut cut : CUTS.getOrDefault(clip, List.of())) {
            if (cut.left == left) {
                most = Math.max(most, Math.min((tick - cut.from) / EDGE, (cut.to - tick) / EDGE));
            }
        }
        return Math.clamp(most, 0f, 1f);
    }

    public static boolean known(String clip) {
        return CUTS.containsKey(clip);
    }

    private static List<Cut> storm() {
        List<Cut> cuts = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            int contact = 4 + 3 * i;
            cuts.add(new Cut(i % 2 == 1, contact - 1.1f, contact + 1.2f));
        }
        cuts.add(right(31, 33.2f));
        cuts.add(left(31, 33.2f));
        return List.copyOf(cuts);
    }

    private static Cut right(float from, float to) {
        return new Cut(false, from, to);
    }

    private static Cut left(float from, float to) {
        return new Cut(true, from, to);
    }
}
