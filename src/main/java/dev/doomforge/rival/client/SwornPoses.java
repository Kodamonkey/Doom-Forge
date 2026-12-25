package dev.doomforge.rival.client;

import static dev.doomforge.rival.client.RivalPoses.pose;
import static dev.doomforge.rival.client.RivalPoses.register;

import dev.doomforge.rival.core.BodyPose;
import dev.doomforge.rival.core.OrenBlows;
import dev.doomforge.rival.core.YsraBlows;

/** The poses of Oren and Ysra that no other rival has. Read by {@code tools/art/sworn.py}: keep them as plain numbers. */
final class SwornPoses {
    // Of Oren.

    /** Both hands on the grip and the point resting on the stones before him. */
    static final BodyPose OREN_IDLE =
            pose(6, 0, 0, 14,   -38, -34, 0, 18,   -44, 36, 0, 14,   92, 0, 0,   -1.5F, 1.5F, 3.2F, 0.4F);
    /** The blade upright before his face. */
    static final BodyPose OREN_SALUTE =
            pose(-4, 0, 0, 8,   -52, -38, 0, 88,   -52, 38, 0, 88,   52, 0, 0,   -0.5F, 0.5F, 2.4F, 0);
    /** Side on, the sword low behind him. */
    static final BodyPose OREN_READY =
            pose(10, 36, 0, -4,   -6, 14, 10, 30,   -48, -8, 0, 62,   58, -58, 0,   -4, 4.5F, 3.4F, 2);
    static final BodyPose OREN_GUARD =
            pose(8, 12, 0, 4,   -56, -34, 0, 74,   -72, 42, 0, 58,   83, 8, -45,   -3, 4, 3.4F, 2.4F);
    /** Under his oath he carries it high, with both hands. */
    static final BodyPose OREN_SWORN =
            pose(8, 26, 0, 0,   -84, -4, 0, 78,   -78, 46, 0, 74,   64, -30, 0,   -4, 5, 3.6F, 2.4F);
    /** He steps back, lets the point down and waits for them to get up. */
    static final BodyPose OREN_COURTESY =
            pose(-2, 0, 0, 10,   -14, 0, 14, 12,   -34, 26, 0, 88,   76, 0, 0,   -1, 1, 3, 0.3F);
    static final BodyPose OREN_BROKEN =
            pose(34, 0, 0, 30,   -58, -22, 0, 24,   -52, 30, 0, 30,   128, 0, 0,   -6, 4, 3.2F, 7.2F);
    /** On his knee, with his head on his hands and his hands on the sword. */
    static final BodyPose OREN_DYING =
            pose(26, 0, 0, 40,   -62, -30, 0, 40,   -62, 32, 0, 40,   160, 0, 0,   -6.5F, 4, 3.2F, 7.4F);

    // Of Ysra.

    /** Hands crossed low, and her head down. */
    static final BodyPose YSRA_IDLE =
            pose(4, 0, 0, 16,   -28, -26, 0, 34,   -28, 26, 0, 34,   0, 0, 0,   0, 0, 2, 0);
    static final BodyPose YSRA_WAKES =
            pose(-10, 0, 0, -10,   -34, 16, 46, 26,   -34, -16, -46, 26,   0, 0, 0,   0, 0, 2, 0);
    static final BodyPose YSRA_READY =
            pose(2, 10, 0, 4,   -30, 6, 26, 44,   -66, -6, -8, 30,   0, 0, 0,   0, 0, 2, 0);
    static final BodyPose YSRA_AEGIS =
            pose(8, 0, 0, 0,   -88, -10, 0, 6,   -88, 10, 0, 6,   0, 0, 0,   0, 0, 2, 0);
    /** Folded into her veils. */
    static final BodyPose YSRA_FADING =
            pose(26, 0, 0, 30,   -60, -44, 0, 96,   -60, 44, 0, 96,   0, 0, 0,   0, 0, 2, 0);
    static final BodyPose YSRA_DYING =
            pose(-24, 8, 0, -30,   -24, 20, 60, 10,   -24, -20, -60, 10,   0, 0, 0,   0, 0, 2, 0);

    private SwornPoses() {
    }

    /** Before anything is drawn. */
    static void teach() {
        register(OrenBlows.RISING, // The point behind him on the ground, and up through whoever is there.
                pose(24, 58, 0, -10,   20, 30, 16, 14,   -30, -30, 0, 60,   74, -70, 0,   -6, 6, 3.6F, 4.2F),
                pose(-14, -34, 0, -4,   -156, -30, 0, 8,   -120, 40, 0, 40,   96, -60, 0,   -5, 7, 3.4F, 1.4F));
        register(OrenBlows.LAST, // Both hands over his head, and held there.
                pose(-20, 10, 0, 8,   -166, -16, 0, 44,   -164, 20, 0, 46,   84, -10, 0,   -5, 5, 3.6F, 0.6F),
                pose(40, -6, 0, -14,   -50, -20, 0, 6,   -54, 28, 0, 10,   38, 20, 0,   -7, 8, 3.6F, 5));
        register(OrenBlows.OATH, // The sword up to the sky with both hands, the point down; then into the ground.
                pose(-12, 0, 0, -14,   -138, -26, 0, 40,   -138, 28, 0, 40,   262, 0, 0,   -2.5F, 2.5F, 3.4F, 0),
                pose(30, 0, 0, 26,   -52, -28, 0, 26,   -52, 30, 0, 26,   158, 0, 0,   -6.5F, 4, 3.4F, 7.2F));
        register(YsraBlows.FAN, // One arm drawn right across herself, and swept open.
                pose(0, 44, 0, 0,   -74, -56, 0, 66,   -20, 0, -34, 40,   0, 0, 0,   0, 0, 2, 0),
                pose(10, -40, 0, 0,   -88, 58, 0, 0,   -34, 0, -56, 20,   0, 0, 0,   0, 0, 2, 0));
        register(YsraBlows.DARK, // Everything gathered over her head, and shut in her hands.
                pose(-16, 0, 0, -18,   -166, 0, 28, 10,   -166, 0, -28, 10,   0, 0, 0,   0, 0, 2, 0),
                pose(22, 0, 0, 24,   -62, -34, 0, 62,   -62, 34, 0, 62,   0, 0, 0,   0, 0, 2, 0));
    }
}
