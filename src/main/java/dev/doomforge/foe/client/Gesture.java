package dev.doomforge.foe.client;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The two key poses of a blow for a body with two arms and two legs: raised, while it warns, and struck. What goes in
 * between comes from {@code StrikeCurve}. Written for a right-handed one; the other is its mirror image.
 *
 * @param flat the weapon goes on where the arm ends, lying on its side, and not upright in the hand
 */
public record Gesture(Key raised, Key struck, boolean flat) {
    public Gesture(Key raised, Key struck) {
        this(raised, struck, false);
    }

    /**
     * Degrees. The arms are relative to the torso: 0 hangs, -90 points ahead, -180 up. With z the right arm goes
     * outwards when it hangs and inwards when it is up.
     *
     * @param lean   of the torso over the hips; positive bends forward
     * @param twist  of the torso; positive takes the right shoulder back
     * @param nod    of the head, on top of looking at the target; positive looks down
     * @param armX   the arm that strikes
     * @param offX   the other one
     * @param stride how far apart the legs are, the left one ahead
     */
    public record Key(float lean, float twist, float nod, float armX, float armY, float armZ, float offX, float offY,
            float offZ, float stride) {}

    /** For any blow without a gesture of its own: one arm above the head, and down. */
    static final Gesture OVERHEAD = new Gesture(
            new Key(-14, 20, 0, -168, 0, -34, -38, 0, -14, 12),
            new Key(26, -24, 0, -42, -28, 0, 18, 0, -14, 30));

    private static final Map<String, Gesture> ALL = new ConcurrentHashMap<>(Map.ofEntries(
            Map.entry("zombie_swing", OVERHEAD),
            // Level, with the arm as far back as it goes: whoever sees it that low rolls.
            Map.entry("zombie_wide", new Gesture(new Key(4, 52, 0, -88, 62, 0, -30, 0, -18, 20),
                    new Key(10, -48, 0, -86, -58, 0, 24, 0, -24, 34))),
            Map.entry("wither_sweep", new Gesture(new Key(8, 58, 0, -84, 66, 0, -48, 24, -10, 26),
                    new Key(12, -50, 0, -84, -62, 0, 34, 0, -30, 36), true)),
            // Drawn back over the shoulder, and across.
            Map.entry("skeleton_slash", new Gesture(new Key(-8, 38, 0, -146, 20, -26, -62, 10, -8, 16),
                    new Key(18, -36, 0, -72, -46, 0, 25, 0, -20, 28))),
            Map.entry("piglin_chop", new Gesture(new Key(-10, 30, 0, -172, 8, -22, -40, 0, -16, 14),
                    new Key(24, -30, 0, -50, -34, 0, 24, 0, -18, 30))),
            // Both hands on the axe.
            Map.entry("brute_smash", new Gesture(new Key(-20, 6, 0, -190, 0, 12, -186, 0, -12, 18),
                    new Key(36, -6, 0, -48, -16, 0, -48, 16, 0, 36))),
            Map.entry("vindicator_first", new Gesture(new Key(-8, 34, 0, -160, 14, -24, -40, 0, -14, 14),
                    new Key(22, -34, 0, -58, -48, 0, 22, 0, -18, 26))),
            // Back the way it came: from the left and outwards.
            Map.entry("vindicator_second", new Gesture(new Key(4, -40, 0, -104, -72, 0, 20, 0, -20, 22),
                    new Key(14, 34, 0, -84, 46, 10, 30, 0, -24, 30))),
            Map.entry("enderman_claw", new Gesture(new Key(-12, 0, 0, -158, 0, -24, -158, 0, 24, 10),
                    new Key(22, 0, 0, -52, -20, 0, -52, 20, 0, 24)))));

    /** For a mob of our own with a body of this kind. The id is the one of its {@code Blow}. */
    public static void register(String blowId, Gesture gesture) {
        ALL.put(blowId, gesture);
    }

    static Gesture of(String blowId) {
        return ALL.getOrDefault(blowId, OVERHEAD);
    }
}
