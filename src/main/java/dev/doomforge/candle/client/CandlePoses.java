package dev.doomforge.candle.client;

import static dev.doomforge.rival.client.RivalPoses.pose;

import dev.doomforge.rival.core.BodyPose;
import java.util.HashMap;
import java.util.Map;

/**
 * The key poses of the soldiers of the candle, by the id of each blow. {@code tools/art/candle.py} reads them out of the source
 * to draw them, so keep them as calls to {@code pose} with plain numbers.
 */
final class CandlePoses {
    /** @param raised while it warns; {@code struck}, once it has landed */
    record Strike(BodyPose raised, BodyPose struck) {}

    private static final Map<String, Strike> STRIKES = new HashMap<>();

    static {
        // The common one.
        register("candle_slash", // Over the right shoulder, and down to the left hip.
                pose(-8, 36, 0, 0,   -128, 10, 0, 48,   -30, 10, -12, 40,   120, -60, 0,   -4, 4, 3, 1.2F),
                pose(20, -42, 0, 4,   -62, -58, 0, 12,   18, 0, -22, 30,   100, -60, 0,   -5, 6, 3, 2.4F));
        register("candle_backhand", // Level with the chest, from its left and back.
                pose(6, -40, 0, 0,   -84, -62, 0, 34,   10, 0, -26, 40,   92, -40, 0,   -4, 5, 3, 1.5F),
                pose(4, 46, 0, 0,   -88, 40, 0, 6,   22, 0, -30, 34,   92, 10, 0,   -5, 6, 3, 1.5F));
        register("candle_stub", // The free hand far back, and out.
                pose(-14, -34, 0, -10,   -20, 0, 14, 50,   -150, 24, 0, 60,   47, -20, 0,   4, -5, 3, 1),
                pose(22, 34, 0, -6,   10, 0, 22, 40,   -84, 10, 0, 6,   47, -20, 0,   6, -5, 3, 2));
        register("candle_elbow", // Doubled over itself, and the elbow straight back.
                pose(14, -40, 0, 0,   -74, -30, 0, 118,   -40, 20, 0, 70,   60, -60, 0,   -3, 3, 3, 2),
                pose(-4, 58, 0, 0,   58, 0, 18, 104,   -20, 0, -20, 40,   60, -20, 0,   -5, 4, 3.4F, 2.4F));
        register("candle_feint", // The hand goes out at the hip and stops there.
                pose(8, 16, 0, 0,   -34, 14, 22, 30,   -30, 10, -8, 50,   74, -10, 0,   -3, 4, 3, 1.6F),
                pose(8, 16, 0, 0,   -34, 14, 22, 30,   -30, 10, -8, 50,   74, -10, 0,   -3, 4, 3, 1.6F));
        register("candle_duel", // The whole arm behind and high, almost with its back turned.
                pose(-12, 68, 0, 0,   -150, 40, 16, 22,   -74, -10, 0, 20,   76, -10, 0,   -7, 6, 4, 2.6F),
                pose(30, -54, 0, 0,   -58, -50, 0, 4,   24, 0, -40, 30,   84, -20, 0,   -7, 8, 4, 4));

        // The archer.
        register("bow", // Side on, the bow straight at them and the hand beside the cheek.
                pose(-2, 66, 0, 0,   -90, -40, 0, 132,   -90, -62, 0, 0,   0, 0, 0,   -5, 5, 3, 1),
                pose(-4, 66, 0, 0,   -84, 20, 0, 96,   -88, -62, 0, 4,   0, 0, 0,   -5, 5, 3, 1));
        register("archer_knife",
                pose(-4, 40, 0, 0,   -40, 24, 10, 92,   -50, 20, 0, 50,   76, 0, 0,   -4, 4, 3, 1.6F),
                pose(20, -40, 0, 0,   -88, -30, 0, 0,   24, 0, -30, 40,   76, 0, 0,   -5, 7, 3, 2.6F));

        // The sergeant.
        register("sergeant_staff_high", // The staff level with its chest, all out to its right, and across.
                pose(-4, 62, 0, 0,   -86, 46, 0, 16,   -76, 30, 0, 66,   92, 20, 0,   -5, 5, 4, 1.5F),
                pose(8, -52, 0, 0,   -88, -54, 0, 6,   -60, -10, 0, 60,   90, -30, 0,   -6, 7, 4, 1.8F));
        register("sergeant_staff_low", // From there, along the floor and back.
                pose(30, -56, 0, -16,   -52, -50, 0, 14,   -40, -20, 0, 50,   64, -40, 0,   -5, 7, 4, 4.5F),
                pose(34, 50, 0, -16,   -38, 40, 0, 6,   -48, 40, 0, 50,   62, 40, 0,   -6, 7, 4.4F, 5));
        register("sergeant_thrust", // Drawn back at the hip, the free hand along the shaft, and out.
                pose(14, 62, 0, 0,   30, 0, 14, 74,   -70, -30, 0, 20,   10, -56, 0,   -7, 7, 3, 3.6F),
                pose(24, -40, 0, -8,   -112, 40, 0, 0,   -70, 34, 0, 50,   88, 0, 0,   -8, 9, 3, 4));
        register("sergeant_bell", // Held as high as it can be.
                pose(-10, 12, 0, -16,   -14, 0, 14, 40,   -172, 0, -8, 6,   40, 0, 0,   -3, 3, 3.4F, 0.6F),
                pose(4, -8, 0, -6,   -14, 0, 14, 40,   -140, 0, -16, 34,   40, 0, 0,   -3, 3, 3.4F, 1.2F));
        register("sergeant_order", // An arm that points.
                pose(4, -30, 0, -6,   -14, 0, 14, 40,   -112, 26, 0, 0,   40, 0, 0,   3, -4, 3.4F, 0.8F),
                pose(4, -30, 0, -6,   -14, 0, 14, 40,   -112, 26, 0, 0,   40, 0, 0,   3, -4, 3.4F, 0.8F));
        register("sergeant_feint", // The staff goes out at the hip and stops there.
                pose(8, 24, 0, 0,   -30, 20, 20, 24,   -46, 24, 0, 70,   70, -10, 0,   -4, 4, 3.6F, 2),
                pose(8, 24, 0, 0,   -30, 20, 20, 24,   -46, 24, 0, 70,   70, -10, 0,   -4, 4, 3.6F, 2));
        register("sergeant_duel", // Over its head and behind, with both hands.
                pose(-16, 40, 0, 0,   -164, 10, 0, 34,   -150, 40, 0, 50,   108, 0, 0,   -6, 6, 4, 2),
                pose(34, -20, 0, -8,   -78, 14, 0, 6,   -64, 30, 0, 20,   72, 10, 0,   -7, 8, 4, 4.4F));
    }

    static final BodyPose CANDLE_IDLE =
            pose(2, 0, 0, 2,   -4, 0, 6, 14,   2, 0, -6, 12,   62, 0, 0,   -1, 1, 2.6F, 0.3F);
    static final BodyPose CANDLE_READY =
            pose(6, 18, 0, -4,   -34, 0, 10, 48,   -28, 10, 0, 60,   40, -24, 0,   -3, 3.5F, 3, 1.4F);
    static final BodyPose ARCHER_IDLE =
            pose(4, 0, 0, 4,   0, 0, 5, 10,   -10, 0, -8, 18,   30, 0, 0,   -0.6F, 0.8F, 2, 0.2F);
    static final BodyPose ARCHER_READY =
            pose(4, 30, 0, 0,   -40, -10, 0, 80,   -46, -20, 0, 30,   30, 0, 0,   -3, 3.5F, 2.6F, 0.8F);
    /** Leaning on the staff. */
    static final BodyPose SERGEANT_IDLE =
            pose(0, 0, 0, 0,   -34, 0, 20, 62,   0, 0, -10, 20,   6, 20, 0,   -1.4F, 1.4F, 3.2F, 0.3F);
    static final BodyPose SERGEANT_READY =
            pose(6, 26, 0, -4,   -26, 0, 12, 50,   -60, 26, 0, 50,   58, -34, 0,   -3.5F, 4, 3.4F, 1.8F);
    /** On one knee, held up by the staff. */
    static final BodyPose SERGEANT_BROKEN =
            pose(16, 0, 0, 20,   -64, -10, 0, 20,   10, 0, -14, 14,   0, 0, 0,   -6, 4, 3, 7.2F);
    static final BodyPose STAGGERED =
            pose(-20, -16, 6, 24,   12, 0, 34, 20,   -16, 0, -40, 26,   70, 40, 0,   -6, 3, 3.4F, 2.6F);

    private CandlePoses() {
    }

    private static void register(String blow, BodyPose raised, BodyPose struck) {
        STRIKES.put(blow, new Strike(raised, struck));
    }

    static Strike of(String blow) {
        return STRIKES.getOrDefault(blow, STRIKES.get("candle_slash"));
    }
}
