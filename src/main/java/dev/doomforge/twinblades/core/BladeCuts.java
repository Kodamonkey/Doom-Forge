package dev.doomforge.twinblades.core;

import dev.doomforge.anim.core.ClipPlayback;
import dev.doomforge.combat.core.WeaponKind;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** When each blade cuts in the clips of the blows, to draw its trail then and not as the hand comes back. */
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

    /** The blows of any weapon. They have one cut, that of the hand that strikes; a second blade in one's own view does the same. */
    private static final Map<String, Cut> PLAIN = Map.ofEntries(
            Map.entry("sword_slash_1", right(1.9f, 4.8f)),
            Map.entry("sword_slash_2", right(1.9f, 4.8f)),
            Map.entry("sword_slash_3", right(3.9f, 7)),
            Map.entry("sword_critical", right(4.9f, 8)),
            Map.entry("sword_cut_1", right(1.9f, 4.8f)),
            Map.entry("sword_cut_2", right(1.9f, 4.8f)),
            Map.entry("sword_cut_3", right(3.9f, 7)),
            Map.entry("sword_answer", right(1, 3.8f)),
            Map.entry("wall_hit", right(1.8f, 4.8f)),
            Map.entry("silent_behind", right(2.9f, 5.2f)),
            Map.entry("silent_above", right(2.9f, 5)),
            Map.entry("silent_ledge", right(2.9f, 6.2f)),
            Map.entry("silent_trail", right(2.7f, 5.8f)),
            Map.entry("dash_hit", right(1.8f, 5)),
            Map.entry("roll_hit", right(1.8f, 4.4f)),
            Map.entry("slide_hit", right(0.9f, 4)),
            Map.entry("launch", right(2.6f, 6.6f)),
            Map.entry("air_slash_1", right(1.8f, 4.6f)),
            Map.entry("air_slash_2", right(1.8f, 4.6f)),
            Map.entry("slam", right(2.8f, 5.8f)));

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
                most = Math.max(most, strength(cut, tick));
            }
        }
        return Math.clamp(most, 0f, 1f);
    }

    /** The same for a blow of any weapon, with whatever hand makes it. */
    public static float plain(String clip, float tick) {
        Cut cut = PLAIN.get(clip);
        return cut == null ? 0 : Math.clamp(strength(cut, tick), 0f, 1f);
    }

    /**
     * How brightly the trail of a blow shines where the blade was {@code age} ticks ago. A blow that something cut short, like a
     * change of weapon, leaves none: its drawing stands still in the middle of the cut while the hand goes back.
     */
    public static float plain(String name, ClipPlayback clip, double now, double age) {
        return clip.ending(now) ? 0 : plain(name, clip.drawnTick(now - age));
    }

    /** The same for the twin blades. */
    public static float strength(String name, ClipPlayback clip, boolean left, double now, double age) {
        return clip.ending(now) ? 0 : strength(name, left, clip.drawnTick(now - age));
    }

    /**
     * Whether what is in the main hand leaves a trail in this clip: a movement by itself has nothing to leave one with.
     *
     * @param armed it is a weapon of the combo
     */
    public static boolean leaves(String clip, boolean armed, WeaponKind kind) {
        return armed && (isPlain(clip) || known(clip) && kind == WeaponKind.LIGHT);
    }

    /** One of the clips of the twin blades branch. */
    public static boolean known(String clip) {
        return CUTS.containsKey(clip);
    }

    /** A blow of any weapon. */
    public static boolean isPlain(String clip) {
        return PLAIN.containsKey(clip);
    }

    private static float strength(Cut cut, float tick) {
        return Math.min((tick - cut.from) / EDGE, (cut.to - tick) / EDGE);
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
