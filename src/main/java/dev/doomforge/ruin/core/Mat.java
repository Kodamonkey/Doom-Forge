package dev.doomforge.ruin.core;

/** What a cell of a ruin is made of. The game side gives each one its block. */
public enum Mat {
    AIR(Shape.OPEN),
    /** The ground of the place, whatever it is there. */
    SOIL(Shape.FULL),
    /** Trodden earth in a floor, where no tree can grow. */
    EARTH(Shape.FULL),
    BRICK(Shape.FULL), CRACKED(Shape.FULL), ROUGH(Shape.FULL),
    TILE(Shape.FULL), TILE_CRACKED(Shape.FULL),
    POLISHED(Shape.FULL), CHISELED(Shape.FULL), IRON(Shape.FULL),
    /** Letters of ember, or of sorcery. */
    RUNE(Shape.FULL), GREEN_RUNE(Shape.FULL),
    /** What still burns behind a grate, in a flue or in a high window. */
    FIRE(Shape.FULL),
    PILLAR(Shape.FULL), GRAVEL(Shape.FULL), COAL(Shape.FULL), ASH(Shape.FULL), ROOT(Shape.FULL), BARREL(Shape.FULL),
    STAIR(Shape.STEP), TILE_STAIR(Shape.STEP), ROUGH_STAIR(Shape.STEP),
    SLAB(Shape.HALF), TILE_SLAB(Shape.HALF), ROUGH_SLAB(Shape.HALF),
    WALL(Shape.BLOCKED), BARS(Shape.BLOCKED), CHAIN(Shape.BLOCKED), ANVIL(Shape.BLOCKED), CAULDRON(Shape.BLOCKED),
    GRINDSTONE(Shape.BLOCKED), BRAZIER(Shape.BLOCKED),
    VEIL(Shape.OPEN);

    /** How a body meets it. */
    public enum Shape {
        /** Nothing in the way. */
        OPEN,
        /** Fills its cell and can be stood on. */
        FULL,
        /** A slab: the bottom half, or the top half if turned over. */
        HALF,
        /** A stair. */
        STEP,
        /** In the way, and nothing to stand on. */
        BLOCKED
    }

    private final Shape shape;

    Mat(Shape shape) {
        this.shape = shape;
    }

    public Shape shape() {
        return shape;
    }

    public boolean solid() {
        return shape != Shape.OPEN;
    }
}
