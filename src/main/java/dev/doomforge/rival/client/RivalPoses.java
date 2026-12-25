package dev.doomforge.rival.client;

import dev.doomforge.rival.core.ArcanistBlows;
import dev.doomforge.rival.core.BodyPose;
import dev.doomforge.rival.core.KnightBlows;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The key poses of every blow of a rival. {@code tools/art/rival.py} reads them out of the source to draw them, so
 * keep them as calls to {@link #pose} with plain numbers.
 */
public final class RivalPoses {
    /** @param raised while it warns; {@code struck}, once it has landed */
    public record Strike(BodyPose raised, BodyPose struck) {}

    private static final Map<String, Strike> STRIKES = new ConcurrentHashMap<>();

    static {
        register(KnightBlows.SLASH_1, // Over the right shoulder, and down to the left hip.
                pose(-10, 42, 0, 0,   -122, 14, 0, 52,   -48, 26, 0, 60,   129, -94, 0,   -4, 4, 3, 1.5F),
                pose(20, -46, 0, 4,   -62, -62, 0, 12,   18, 0, -22, 30,   154, -90, 0,   -5, 6, 3, 2.5F));
        register(KnightBlows.SLASH_2, // From the left hip, level and back to the right. The whole blade out to its left.
                pose(8, -34, 0, 0,   -66, -58, 0, 30,   -20, 10, -20, 60,   90, -40, 0,   -4, 5, 3, 2),
                pose(8, 44, 0, 0,   -84, 44, 0, 8,   22, 0, -30, 34,   60, -66, 0,   -5, 6, 3, 2));
        register(KnightBlows.SLASH_3, // Both hands high, and straight down.
                pose(-18, 6, 0, 6,   -158, -18, 0, 34,   -156, 22, 0, 38,   79, -16, 0,   -4, 4, 3, 1),
                pose(34, -4, 0, -8,   -54, -22, 0, 10,   -56, 30, 0, 14,   43, 35, 0,   -6, 7, 3, 4));
        register(KnightBlows.STRONG, // Wound up far behind, almost with its back turned.
                pose(12, 74, 0, 0,   -58, 62, 0, 20,   -70, 40, 0, 74,   62, -11, 0,   -6, 6, 4, 4),
                pose(16, -58, 0, 0,   -84, -58, 0, 6,   24, 0, -40, 30,   31, 78, 0,   -7, 8, 4, 4));
        register(KnightBlows.THRUST, // The point low beside the hip, the free hand measuring the distance.
                pose(14, 62, 0, 0,   34, 0, 14, 84,   -86, -34, 0, 6,   2, -60, 0,   -7, 7, 3, 4),
                pose(30, -40, 0, -10,   -96, -30, 0, 0,   30, 0, -28, 34,   18, 71, 0,   -8, 9, 3, 4.5F));
        register(KnightBlows.JAB, // The pommel to the chest and out, with nothing behind it.
                pose(-4, 26, 0, 0,   -34, -20, 0, 104,   -50, 24, 0, 60,   71, -148, 0,   -3, 3, 3, 1),
                pose(16, -28, 0, 0,   -84, -24, 0, 4,   0, 0, -20, 50,   146, -112, 0,   -4, 6, 3, 2));
        register(KnightBlows.REPLY, // From below, with the edge up.
                pose(18, 50, 0, -6,   14, 18, 40, 20,   -60, 30, 0, 70,   118, -145, 0,   -5, 5, 3, 4),
                pose(-12, -30, 0, 0,   -150, -34, 0, 10,   20, 0, -30, 30,   113, -76, 0,   -4, 6, 3, 1));
        register(ArcanistBlows.BOLT, // One hand back beside the head with the circle in it, the other one aiming.
                pose(-6, 34, 0, 0,   -118, 40, 0, 74,   -84, -18, 0, 10,   0, 0, 0,   -3, 3, 2.5F, 1),
                pose(16, -30, 0, 0,   -90, -24, 0, 0,   16, 0, -26, 50,   0, 0, 0,   -4, 5, 2.5F, 1.5F));
        register(ArcanistBlows.CHARGED, // Both hands above, holding something heavy.
                pose(-12, 0, 0, -6,   -172, 0, 12, 8,   -172, 0, -12, 8,   0, 0, 0,   -3, 3, 3, 1),
                pose(28, 0, 0, -12,   -92, -14, 0, 0,   -92, 14, 0, 0,   0, 0, 0,   -5, 6, 3, 3));
        register(ArcanistBlows.REPULSION, // Folded over its own chest, and wide open.
                pose(24, 0, 0, 10,   -58, -42, 0, 108,   -58, 42, 0, 108,   0, 0, 0,   -2, 2, 3, 3),
                pose(-14, 0, 0, -8,   -70, 62, 10, 6,   -70, -62, -10, 6,   0, 0, 0,   -4, 4, 4, 1.5F));
        register(ArcanistBlows.PALM,
                pose(-6, 40, 0, 0,   -40, 24, 0, 108,   -60, -10, 0, 40,   0, 0, 0,   -3, 3, 3, 1),
                pose(18, -38, 0, 0,   -90, -26, 0, 0,   20, 0, -20, 60,   0, 0, 0,   -4, 7, 3, 2.5F));
    }

    // Of a knight.

    static final BodyPose KNIGHT_IDLE =
            pose(0, 0, 0, 2,   4, 0, 6, 10,   -14, 0, -10, 46,   0, 0, 0,   -1, 1, 2.6F, 0.3F);
    /** The hand on the hilt. */
    static final BodyPose KNIGHT_DRAWING =
            pose(8, -24, 0, 4,   -44, -52, 0, 58,   -8, 0, -14, 30,   20, 0, 0,   -3, 4, 3, 1.5F);
    static final BodyPose KNIGHT_READY =
            pose(6, 22, 0, -4,   -10, 0, 16, 44,   -36, 14, 0, 68,   47, -52, 0,   -3, 3.5F, 3, 1.4F);
    /** The blade across its body, from the hip up to the left. */
    static final BodyPose KNIGHT_GUARD =
            pose(8, 12, 0, 4,   -56, -34, 0, 74,   -72, 42, 0, 58,   83, 8, -45,   -3, 4, 3.2F, 2.4F);
    /** The blade upright before its face, held with both hands. */
    static final BodyPose KNIGHT_SHINING =
            pose(-2, 0, 0, 0,   -62, -40, 0, 66,   -62, 40, 0, 66,   42, 4, 0,   -3, 3, 3, 1.6F);
    /** On one knee, held up by its sword. */
    static final BodyPose KNIGHT_BROKEN =
            pose(30, 0, 0, 34,   -70, -18, 0, 10,   10, 0, -14, 14,   136, -15, 0,   -6, 4, 3, 7.2F);

    // Of an arcanist.

    static final BodyPose ARCANIST_IDLE =
            pose(4, 0, 0, 8,   -38, -30, 0, 74,   -38, 30, 0, 74,   0, 0, 0,   -0.5F, 0.5F, 2, 0.2F);
    static final BodyPose ARCANIST_READY =
            pose(4, 14, 0, 0,   -34, 10, 0, 62,   -64, 4, 0, 34,   0, 0, 0,   -2.5F, 2.5F, 2.5F, 1);
    /** Both palms against whatever comes. */
    static final BodyPose ARCANIST_AEGIS =
            pose(12, 0, 0, 0,   -86, -8, 0, 14,   -86, 8, 0, 14,   0, 0, 0,   -4, 4, 3, 2);
    static final BodyPose ARCANIST_LEAP =
            pose(22, 0, 0, -10,   -70, 30, 0, 20,   -70, -30, 0, 20,   0, 0, 0,   4, 6, 2.5F, 2);

    // Of both.

    static final BodyPose STEP =
            pose(16, 30, -14, 0,   -30, 0, 26, 60,   -46, 20, 0, 70,   92, -139, 0,   -5, 5, 5, 3.4F);
    /** Thrown back, with its arms loose. */
    static final BodyPose STAGGERED =
            pose(-20, -16, 6, 24,   12, 0, 34, 20,   -16, 0, -40, 26,   80, 46, 0,   -6, 3, 3.4F, 2.6F);

    private RivalPoses() {
    }

    /**
     * Trunk: lean, twist, side, nod. Right arm and left arm: x, y, z, elbow. Blade: x, y, z. Feet: right one ahead,
     * left one ahead, apart, drop. See {@link BodyPose}.
     */
    public static BodyPose pose(float lean, float twist, float side, float nod,
            float rightX, float rightY, float rightZ, float rightElbow, float leftX, float leftY, float leftZ, float leftElbow,
            float bladeX, float bladeY, float bladeZ, float rightFoot, float leftFoot, float apart, float drop) {
        return new BodyPose(new BodyPose.Trunk(lean, twist, side, nod), new BodyPose.Arm(rightX, rightY, rightZ, rightElbow),
                new BodyPose.Arm(leftX, leftY, leftZ, leftElbow), new BodyPose.Blade(bladeX, bladeY, bladeZ),
                new BodyPose.Feet(rightFoot, leftFoot, apart, drop));
    }

    /** For a new blow, by the id of its {@code Blow}. */
    public static void register(String blowId, BodyPose raised, BodyPose struck) {
        STRIKES.put(blowId, new Strike(raised, struck));
    }

    static Strike of(String blowId) {
        Strike strike = STRIKES.get(blowId);
        return strike != null ? strike : STRIKES.get(KnightBlows.SLASH_1);
    }
}
