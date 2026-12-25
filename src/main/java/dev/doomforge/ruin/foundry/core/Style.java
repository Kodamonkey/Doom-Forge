package dev.doomforge.ruin.foundry.core;

/** The stone of a room, so that each kind is told from the others at a glance. */
enum Style {
    /** Where they worked: black brick and iron. */
    WORKS(Mat.BRICK, Mat.BRICK_CRACKED, Mat.TILE, Mat.TILE_CRACKED, Mat.PLATE, Mat.BRICK_STAIRS, Mat.BRICK_SLAB),
    /** Where they lived: paler stone. */
    LIVED(Mat.DEEP_BRICK, Mat.DEEP_CRACKED, Mat.TUFF_BRICK, Mat.TUFF_POLISHED, Mat.BEAM, Mat.TUFF_STAIRS, Mat.TUFF_SLAB),
    /** Where fire passes: iron and burnt floor. */
    BURNT(Mat.PLATE, Mat.PLATE, Mat.BASALT, Mat.COAL, Mat.BLACKSTONE, Mat.TILE_STAIRS, Mat.TILE_SLAB),
    /** Where they prayed. */
    HOLY(Mat.TUFF_BRICK, Mat.TUFF_CHISELED, Mat.DEEP_POLISHED, Mat.DEEP_POLISHED, Mat.BLACKSTONE, Mat.TUFF_STAIRS, Mat.TUFF_SLAB);

    final Mat wall;
    final Mat wallWorn;
    final Mat floor;
    final Mat floorWorn;
    final Mat trim;
    final Mat stairs;
    final Mat slab;

    Style(Mat wall, Mat wallWorn, Mat floor, Mat floorWorn, Mat trim, Mat stairs, Mat slab) {
        this.wall = wall;
        this.wallWorn = wallWorn;
        this.floor = floor;
        this.floorWorn = floorWorn;
        this.trim = trim;
        this.stairs = stairs;
        this.slab = slab;
    }
}
