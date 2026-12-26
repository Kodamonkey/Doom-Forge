package dev.doomforge.bestiary.core;

import dev.doomforge.foe.core.BlowKind;
import dev.doomforge.foe.core.BlowResult;

/** What the sentinel's shield does with each blow. */
public final class SlagShield {
    /** Degrees to each side of its front that the shield covers. */
    public static final double COVERS = 75;
    /** How long it is held by its own shield breaking. */
    public static final int BROKEN_STAGGER = 45;

    private SlagShield() {}

    /**
     * @param angle degrees between where it faces and where the blow comes from
     * @param open  it has no shield, or cannot hold it up now
     */
    public static BlowResult answer(BlowKind kind, double angle, boolean open) {
        if (open || angle > COVERS) return BlowResult.LANDS;
        return switch (kind) {
            case CRITICAL, PLUNGE, CONVERGENCE -> BlowResult.LANDS;
            case COMBO, DASH_HIT, ROLL_HIT, FORM, SECOND_EDGE, REPULSION, BOLT, CHARGED_BOLT, ARCANE_CUT -> BlowResult.BLOCKED;
        };
    }

    public static boolean breaks(BlowKind kind) { return kind == BlowKind.PLUNGE; }

    /** Degrees between where somebody faces ({@code yaw}, as in Minecraft) and a point {@code dx}, {@code dz} away. */
    public static double angle(float yaw, double dx, double dz) {
        if (dx * dx + dz * dz < 1e-6) return 0;
        double towards = Math.toDegrees(Math.atan2(dz, dx)) - 90;
        double off = Math.abs(towards - yaw) % 360;
        return off > 180 ? 360 - off : off;
    }
}
