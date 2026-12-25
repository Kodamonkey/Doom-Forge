package dev.doomforge.rival.core;

/** How much of a blow goes through the crust of slag that covers him. */
public final class GormCrust {
    /** Beyond this angle from where he looks, it comes from behind. */
    private static final double BEHIND = 110;

    /** What the blow came with. */
    public enum Way { PLAIN, CRITICAL, PLUNGE }

    private GormCrust() {}

    /** Share of the blow that he takes, after his armour. */
    public static float share(GormTuning t, boolean open, Way way, boolean behind) {
        float share = behind ? Math.max(t.behindShare(), t.shutShare()) : t.shutShare();
        share = switch (way) {
            case CRITICAL -> Math.max(share, t.criticalShare());
            case PLUNGE -> Math.max(share, t.plungeShare());
            case PLAIN -> share;
        };
        return open ? Math.max(share, t.openShare()) : share;
    }

    /** @param ahead,aside where it comes from, seen from where he looks */
    public static boolean behind(double ahead, double aside) {
        return Math.hypot(ahead, aside) > 0.01 && Math.toDegrees(Math.atan2(Math.abs(aside), ahead)) > BEHIND;
    }
}
