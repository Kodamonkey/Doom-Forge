package dev.doomforge.bestiary.core;

import java.util.List;

/** Whom the wraith protects with its thread of light. */
public final class Tether {
    /** It ties somebody this close, and loses them past {@link #SNAPS}. */
    public static final double REACH = 12;
    public static final double SNAPS = 16;
    /** Of every blow, how much the thread takes away. */
    public static final float SHARE = 0.4f;
    public static final int NOBODY = 0;

    /**
     * @param toughness its health and armour: how much there is to protect
     * @param fighting  it fights the same enemy as the wraith
     * @param tied      another wraith protects it already
     */
    public record Ally(int id, double distance, double toughness, boolean fighting, boolean tied) {}

    private Tether() {}

    /** The one it has, while it can; or else whoever fights, and among those the toughest. {@link #NOBODY} if none. */
    public static int choose(int current, List<Ally> allies) {
        Ally best = null;
        for (Ally ally : allies) {
            if (ally.id() == current && ally.distance() <= SNAPS) return current;
            if (ally.tied() || ally.distance() > REACH) continue;
            if (best == null || merit(ally) > merit(best)) best = ally;
        }
        return best == null ? NOBODY : best.id();
    }

    private static double merit(Ally ally) {
        return ally.toughness() - ally.distance() * 0.5 + (ally.fighting() ? 1000 : 0);
    }
}
