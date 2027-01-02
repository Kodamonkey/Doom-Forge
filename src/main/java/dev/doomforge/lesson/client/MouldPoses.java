package dev.doomforge.lesson.client;

import static dev.doomforge.rival.client.RivalPoses.pose;

import dev.doomforge.rival.core.BodyPose;
import java.util.HashMap;
import java.util.Map;

/** The key poses of the Mould, by the id of each blow. {@code tools/art/mould.py} reads them from here, as those of the candle. */
final class MouldPoses {
    /** @param raised while it warns; {@code struck}, once it has landed */
    record Strike(BodyPose raised, BodyPose struck) {}

    private static final Map<String, Strike> STRIKES = new HashMap<>();

    static {
        register("mould_slash", // Over the right shoulder, and down to the left hip.
                pose(-10, 42, 0, 0,   -142, 14, 0, 40,   -40, 10, -12, 50,   112, -50, 0,   -4, 4, 3, 1.2F),
                pose(22, -44, 0, 4,   -58, -54, 0, 10,   22, 0, -24, 30,   98, -56, 0,   -5, 6, 3, 2.4F));
        register("mould_sweep", // The whole blade level with the heads, out to its right, and across.
                pose(0, 64, 0, 0,   -90, 58, 0, 8,   -70, -20, 0, 50,   92, 24, 0,   -4, 5, 3.4F, 1),
                pose(2, -58, 0, 0,   -94, -60, 0, 4,   20, 0, -30, 40,   92, -30, 0,   -5, 6, 3.4F, 1.2F));
    }

    static final BodyPose MOULD_READY =
            pose(4, 20, 0, -4,   -42, 0, 8, 44,   -18, 0, -10, 34,   46, -12, 0,   -3, 3.5F, 3, 1.2F);
    /** The arm out, for the sword to turn in its hand. */
    static final BodyPose MOULD_GREETS =
            pose(0, 10, 0, -2,   -64, -8, 4, 22,   2, 0, -8, 16,   70, 0, 0,   -1.5F, 2, 2.6F, 0.4F);
    static final BodyPose MOULD_STAGGERED =
            pose(-20, -16, 6, 24,   12, 0, 34, 20,   -16, 0, -40, 26,   70, 40, 0,   -6, 3, 3.4F, 2.6F);

    private MouldPoses() {
    }

    private static void register(String blow, BodyPose raised, BodyPose struck) {
        STRIKES.put(blow, new Strike(raised, struck));
    }

    static Strike of(String blow) {
        return STRIKES.getOrDefault(blow, STRIKES.get("mould_slash"));
    }
}
