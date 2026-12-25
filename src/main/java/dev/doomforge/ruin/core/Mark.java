package dev.doomforge.ruin.core;

/**
 * Something with contents that a ruin has at one place.
 *
 * @param side where it faces, as in {@link Cell}
 * @param text the words of a stele, the loot table of a chest, or empty
 * @param trap for a trap, what it holds; null for the rest
 * @param boss for a trap, whether what it holds is the guardian of the place
 */
public record Mark(Kind kind, int x, int y, int z, int side, String text, TrapPlan trap, boolean boss) {
    public enum Kind { FORGE, HEART, CHEST, STELE, KNIGHT, BROKEN_KNIGHT, TRAP }

    static Mark of(Kind kind, int x, int y, int z, int side) {
        return new Mark(kind, x, y, z, side, "", null, false);
    }

    static Mark of(Kind kind, int x, int y, int z, int side, String text) {
        return new Mark(kind, x, y, z, side, text, null, false);
    }

    static Mark trap(int x, int y, int z, TrapPlan plan, boolean boss) {
        return new Mark(Kind.TRAP, x, y, z, 0, "", plan, boss);
    }

    Mark turned(int quarters) {
        Spot at = new Spot(x, y, z).turned(quarters);
        return new Mark(kind, at.x(), y, at.z(), side + quarters & 3, text, trap, boss);
    }
}
