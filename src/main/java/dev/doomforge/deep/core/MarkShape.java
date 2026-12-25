package dev.doomforge.deep.core;

/** The piece of floor that a mark covers, seen from the mark: {@code ahead} of where it points and {@code aside}. */
public record MarkShape(Kind kind, double size, double width) {
    public enum Kind {
        /** A round spot of radius {@code size}. */
        DISC,
        /** A strip that begins at the mark and is {@code size} long. */
        STRIP,
        /** A third of the hall, whose middle is where the mark stands; {@code size} says which. */
        THIRD
    }

    /** Feet higher than this over the floor are over the flames. */
    public static final double HEIGHT = 0.9;

    public static MarkShape disc(double radius) { return new MarkShape(Kind.DISC, radius, radius * 2); }

    public static MarkShape strip(double length, double width) { return new MarkShape(Kind.STRIP, length, width); }

    public static MarkShape third(int which) { return new MarkShape(Kind.THIRD, which, 0); }

    /**
     * Whether feet there are on it. Thirds do not turn: for them it is the offset to the east and to the south.
     *
     * @param up of the feet over the floor
     */
    public boolean covers(double ahead, double aside, double up) {
        if (up >= HEIGHT || up < -1) return false;
        return switch (kind) {
            case DISC -> Math.hypot(ahead, aside) <= size;
            case STRIP -> ahead >= 0 && ahead <= size && Math.abs(aside) <= width / 2;
            case THIRD -> HallPlan.third(ahead, aside) == (int) size;
        };
    }
}
