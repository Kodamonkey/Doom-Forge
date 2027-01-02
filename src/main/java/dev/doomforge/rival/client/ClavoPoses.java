package dev.doomforge.rival.client;

import static dev.doomforge.rival.client.RivalPoses.pose;
import static dev.doomforge.rival.client.RivalPoses.register;

import dev.doomforge.rival.core.BodyPose;
import dev.doomforge.rival.core.ClavoBlows;

/** How Clavo stands and strikes: as a knight would if everybody were looking. {@code tools/art/clavo.py} reads them. */
final class ClavoPoses {
    /** The sword on his shoulder, for it is heavy and he has all day. */
    static final BodyPose READY =
            pose(-8, 16, 0, -8,   -30, 0, 24, 116,   -8, 0, -44, 92,   34, 26, 0,   -2.5F, 3.5F, 3.4F, 1.2F);
    /** Fists on his hips and his belly first. */
    static final BodyPose IDLE =
            pose(-10, 0, 0, -8,   10, 0, 42, 92,   10, 0, -42, 92,   0, 0, 0,   -0.5F, 0.5F, 3.2F, 0.4F);
    static final BodyPose DRAWING =
            pose(8, -30, 0, -4,   -44, -56, 0, 62,   -4, 0, -40, 90,   20, 0, 0,   -3, 4, 3.4F, 1.5F);
    /** The sword to the sky, for the applause. */
    static final BodyPose BOASTING =
            pose(-16, -14, 0, -14,   -168, 0, -22, 6,   10, 0, -44, 94,   86, 0, 0,   -1.5F, 2.5F, 3.4F, 0.6F);
    /** On one knee, with his hand on the other as if he had chosen it. */
    static final BodyPose BROKEN =
            pose(26, 0, 0, 26,   -58, -16, 0, 14,   -52, 26, 0, 40,   128, -15, 0,   -6, 4, 3.4F, 7.2F);
    /** On the ground, his legs out before him and the sword across them. */
    static final BodyPose SITTING =
            pose(12, 0, 0, 6,   -36, -14, 0, 44,   -30, 20, 0, 34,   62, 64, 0,   8.5F, 9.5F, 4.6F, 9.2F);
    /** The point down and a hand out: he waits. */
    static final BodyPose COURTESY =
            pose(4, 10, 0, 8,   -30, -12, 0, 18,   -72, -20, 0, 24,   136, 0, 0,   -2, 3, 3.2F, 0.8F);

    private ClavoPoses() {
    }

    static void teach() {
        register(ClavoBlows.HIGH, // All of him wound up behind the big shoulder, and level at the height of a head.
                pose(-14, 78, 0, -4,   -96, 66, 0, 34,   -84, 30, 0, 40,   72, -20, 0,   -5, 6, 4, 1),
                pose(4, -66, 0, 0,   -104, -56, 0, 4,   10, 0, -66, 30,   62, 70, 0,   -6, 7, 4, 1.4F));
        register(ClavoBlows.GREEN, // On his toes, all of the blade over his helmet, and held there; then into the ground, and there it stays.
                pose(-26, 8, 0, 2,   -172, -16, 0, 26,   -170, 20, 0, 30,   116, -60, 0,   -3, 3, 3.4F, 0),
                pose(48, 0, 0, -20,   -40, -22, 0, 6,   -42, 30, 0, 10,   50, 26, 0,   -7, 7, 3.6F, 5));
        register(ClavoBlows.SLASH_1,
                pose(-14, 50, 0, -4,   -134, 20, 0, 48,   -40, 0, -46, 40,   122, -84, 0,   -5, 4, 3.4F, 1),
                pose(22, -52, 0, 4,   -62, -62, 0, 12,   18, 0, -50, 30,   154, -90, 0,   -5, 7, 3.4F, 2.5F));
        register(ClavoBlows.SLASH_2,
                pose(6, -46, 0, 0,   -76, -62, 0, 30,   -10, 0, -56, 50,   90, -40, 0,   -4, 5, 3.4F, 2),
                pose(4, 54, 0, 0,   -94, 50, 0, 6,   20, 0, -58, 34,   60, -66, 0,   -5, 7, 3.4F, 2));
        register(ClavoBlows.SLASH_3,
                pose(-16, 8, 0, 4,   -150, -16, -20, 24,   -164, 20, 0, 36,   100, -60, 0,   -4, 4, 3.4F, 0.6F),
                pose(40, -4, 0, -12,   -50, -22, 0, 8,   -52, 30, 0, 12,   46, 32, 0,   -6, 7, 3.4F, 4.5F));
    }
}
