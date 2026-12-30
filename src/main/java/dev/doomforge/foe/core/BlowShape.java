package dev.doomforge.foe.core;

/**
 * Where a blow lands, seen from whoever makes it. Distances go from the centre of the attacker to the centre
 * of a target as wide as a player; a wider target is reached from further away.
 *
 * @param reach  blocks
 * @param spread full degrees of a cone, or full width in blocks of a line
 * @param height how far above the attacker's feet it still hits, in blocks; {@link #WHOLE_BODY} for its own height
 * @param from   how far above the attacker's feet it begins to hit, in blocks
 */
public record BlowShape(Kind kind, double reach, double spread, double height, double from) {
    public static final double WHOLE_BODY = -1;
    /** Where the high sweeps begin: over a low body, and under everybody else's head. */
    public static final double HIGH_SWEEP = 1.2;
    /** Half the width of a player. */
    public static final double PLAYER_HALF_WIDTH = 0.3;
    /** Closer than this there is no telling on which side of the attacker somebody stands. */
    private static final double ON_TOP = 0.2;

    public enum Kind {
        /** In front, between two sides. */
        CONE,
        /** A straight strip ahead. */
        LINE,
        /** Whatever the attacker's body touches: a leap, a charge. */
        CONTACT,
        /** Nothing by itself: whoever makes it does the rest when it lands (a shot, a spell, a wave). */
        NONE
    }

    /** Where a target stands: {@code ahead} and {@code aside} of the direction of the blow, and its feet over the attacker's. */
    public record Spot(double ahead, double aside, double up, double height, double halfWidth) {}

    /** One that hits from the feet up. */
    public BlowShape(Kind kind, double reach, double spread, double height) { this(kind, reach, spread, height, 0); }

    public static BlowShape cone(double reach, double degrees) {
        return new BlowShape(Kind.CONE, reach, degrees, WHOLE_BODY);
    }

    public static BlowShape around(double reach) { return cone(reach, 360); }

    public static BlowShape line(double reach, double width) {
        return new BlowShape(Kind.LINE, reach, width, WHOLE_BODY);
    }

    /** @param margin blocks around the body that count as touching */
    public static BlowShape contact(double margin) { return new BlowShape(Kind.CONTACT, margin, 0, WHOLE_BODY); }

    public static BlowShape none() { return new BlowShape(Kind.NONE, 0, 0, WHOLE_BODY); }

    /** Low enough to jump over: only what is less than this high above the attacker's feet is hit. */
    public BlowShape upTo(double blocks) { return new BlowShape(kind, reach, spread, blocks, from); }

    /** High enough to roll under: whoever is no taller than this over the attacker's feet is missed. */
    public BlowShape above(double blocks) { return new BlowShape(kind, reach, spread, height, blocks); }

    public BlowShape withReach(double blocks) { return new BlowShape(kind, blocks, spread, height, from); }

    /** How far above the attacker's feet it still hits. */
    public double top(double attackerHeight) { return height == WHOLE_BODY ? attackerHeight : height; }

    /** It misses this one only for being low: standing up they would have been hit. */
    public boolean goesOver(Spot at, double attackerHeight, double standing) {
        return !catches(at, attackerHeight)
                && catches(new Spot(at.ahead(), at.aside(), at.up(), standing, at.halfWidth()), attackerHeight);
    }

    /** Whether it lands there. {@link Kind#CONTACT} is a matter of bodies and is not decided here. */
    public boolean catches(Spot at, double attackerHeight) {
        if (at.up() >= top(attackerHeight) || at.up() + at.height() <= from) return false;
        double wider = at.halfWidth() - PLAYER_HALF_WIDTH;
        return switch (kind) {
            case CONE -> {
                double distance = Math.hypot(at.ahead(), at.aside());
                yield distance <= reach + wider && (distance < ON_TOP
                        || Math.toDegrees(Math.atan2(Math.abs(at.aside()), at.ahead())) <= spread / 2 + 1e-6);
            }
            case LINE -> at.ahead() >= 0 && at.ahead() <= reach + wider
                    && Math.abs(at.aside()) <= spread / 2 + at.halfWidth();
            case CONTACT, NONE -> false;
        };
    }
}
