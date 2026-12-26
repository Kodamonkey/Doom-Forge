package dev.doomforge.progress.core;

import java.util.EnumMap;
import java.util.Map;

/**
 * Where each ability is drawn, with the forge at the centre: movement to the left, the sword above, the twin blades
 * branch between the two, magic to the right and fire below. In pixels of the drawing; the screen spreads
 * them when it has room.
 */
public final class TreeLayout {
    public record Spot(int x, int y) {}

    public enum Way {
        LEFT(-1, 0), RIGHT(1, 0), UP(0, -1), DOWN(0, 1);

        final int dx;
        final int dy;

        Way(int dx, int dy) {
            this.dx = dx;
            this.dy = dy;
        }
    }

    public static final Spot CENTRE = new Spot(0, 0);
    private static final Map<Ability, Spot> SPOTS = new EnumMap<>(Ability.class);

    static {
        put(Ability.DOUBLE_JUMP, -56, -4);
        put(Ability.AIR_DASH, -94, -22);
        put(Ability.WALL_JUMP, -132, -4);
        put(Ability.ASH_GLIDE, -170, -22);
        put(Ability.LONG_BREATH, -82, 34);
        put(Ability.FIRM_GUARD, -14, -44);
        put(Ability.STEADY_PULSE, 16, -70);
        put(Ability.PLUNGE, -16, -96);
        put(Ability.DEEP_FINISH, 16, -122);
        put(Ability.ARCANE_EDGE, -14, -148);
        put(Ability.BOLT, 56, -4);
        put(Ability.REPULSION, 94, -22);
        put(Ability.AEGIS, 132, -4);
        put(Ability.FARNESS, 170, -22);
        put(Ability.CONVERGENCE, 208, -4);
        put(Ability.ESSENCE_WELL, 82, 34);
        put(Ability.DEEP_FLASK, 0, 50);
        put(Ability.DOUBLE_EDGE, -58, -58);
        put(Ability.WIND_BLADE, -84, -86);
        put(Ability.STEEL_CROSS, -120, -112);
        put(Ability.COUNTER_EDGE, -104, -146);
        put(Ability.EDGE_STORM, -150, -148);
    }

    public static final int LEFT = -190;
    public static final int RIGHT = 228;
    public static final int TOP = -168;
    public static final int BOTTOM = 70;

    /** How far the screen may close the drawing on each axis: closer, the rhombuses would cover one another. */
    public static final float TIGHTEST_X = 0.72F;
    public static final float TIGHTEST_Y = 0.61F;

    private TreeLayout() {}

    private static void put(Ability ability, int x, int y) {
        SPOTS.put(ability, new Spot(x, y));
    }

    public static Spot spot(Ability ability) {
        return SPOTS.get(ability);
    }

    /** The end the branch comes from: another ability or the forge. */
    public static Spot origin(Ability ability) {
        Ability needs = AbilityTree.node(ability).needs();
        return needs == null ? CENTRE : spot(needs);
    }

    /** The ability an arrow key goes to: the nearest one more or less straight that way, or else to a side. Null if none is. */
    public static Ability towards(Ability from, Way way) {
        Ability straight = nearest(from, way, 1.2);
        return straight != null ? straight : nearest(from, way, 2.5);
    }

    private static Ability nearest(Ability from, Way way, double cone) {
        Spot a = spot(from);
        Ability best = null;
        double least = Double.MAX_VALUE;
        for (AbilityTree.Node node : AbilityTree.nodes()) {
            Spot b = spot(node.ability());
            double ahead = (b.x - a.x) * way.dx + (b.y - a.y) * way.dy;
            double aside = Math.abs((b.x - a.x) * way.dy + (b.y - a.y) * way.dx);
            double score = Math.hypot(ahead, aside) + aside * 2;
            if (ahead > 0 && aside <= ahead * cone && score < least) {
                least = score;
                best = node.ability();
            }
        }
        return best;
    }
}
