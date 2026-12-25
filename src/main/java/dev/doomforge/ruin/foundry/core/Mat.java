package dev.doomforge.ruin.foundry.core;

/** What the rooms are made of, each with the block it becomes. */
public enum Mat {
    AIR("minecraft:cave_air", Shape.EMPTY),

    BRICK("minecraft:polished_blackstone_bricks"),
    BRICK_CRACKED("minecraft:cracked_polished_blackstone_bricks"),
    BLACKSTONE("minecraft:polished_blackstone"),
    CHISELED("minecraft:chiseled_polished_blackstone"),
    GILDED("minecraft:gilded_blackstone"),
    TILE("minecraft:deepslate_tiles"),
    TILE_CRACKED("minecraft:cracked_deepslate_tiles"),
    DEEP_BRICK("minecraft:deepslate_bricks"),
    DEEP_CRACKED("minecraft:cracked_deepslate_bricks"),
    DEEP_POLISHED("minecraft:polished_deepslate"),
    TUFF_BRICK("minecraft:tuff_bricks"),
    TUFF_POLISHED("minecraft:polished_tuff"),
    TUFF_CHISELED("minecraft:chiseled_tuff_bricks"),
    BASALT("minecraft:smooth_basalt"),
    BASALT_PILLAR("minecraft:polished_basalt", Shape.PILLAR),
    COAL("minecraft:coal_block"),
    RUBBLE("minecraft:cobbled_deepslate"),
    MAGMA("minecraft:magma_block"),
    LAVA("minecraft:lava", Shape.LIQUID),

    PLATE("doomforge:foundry_plate"),
    /** The same, but nothing breaks it while the guardian lives. */
    SEALED("doomforge:foundry_plate"),
    GRATE("doomforge:foundry_grate", Shape.GRATE),
    LAMP("doomforge:foundry_lamp"),
    /** Lights up with the crucible of its room. */
    LAMP_COLD("doomforge:foundry_lamp"),

    BRICK_STAIRS("minecraft:polished_blackstone_brick_stairs", Shape.STAIRS),
    TILE_STAIRS("minecraft:deepslate_tile_stairs", Shape.STAIRS),
    TUFF_STAIRS("minecraft:tuff_brick_stairs", Shape.STAIRS),
    WOOD_STAIRS("minecraft:dark_oak_stairs", Shape.STAIRS),
    BRICK_SLAB("minecraft:polished_blackstone_brick_slab", Shape.SLAB),
    TILE_SLAB("minecraft:deepslate_tile_slab", Shape.SLAB),
    TUFF_SLAB("minecraft:tuff_brick_slab", Shape.SLAB),
    WOOD_SLAB("minecraft:dark_oak_slab", Shape.SLAB),
    BRICK_WALL("minecraft:polished_blackstone_brick_wall", Shape.WALL),
    BARS("minecraft:iron_bars", Shape.BARS),
    CHAIN("minecraft:chain", Shape.CHAIN),
    LANTERN("minecraft:lantern", Shape.SMALL),
    CANDLES("minecraft:candle", Shape.SMALL),
    GLASS("minecraft:orange_stained_glass", Shape.GRATE),

    BEAM("minecraft:stripped_dark_oak_log", Shape.PILLAR),
    BLANKET("minecraft:red_carpet", Shape.CARPET),
    PILLOW("minecraft:light_gray_wool"),
    BARREL("minecraft:barrel"),
    HAY("minecraft:hay_block", Shape.PILLAR),
    SMITHING("minecraft:smithing_table"),
    ANVIL("minecraft:anvil", Shape.SMALL),
    FURNACE("minecraft:blast_furnace"),
    CAULDRON("minecraft:cauldron", Shape.SMALL),
    WEB("minecraft:cobweb", Shape.CROSS),
    LADDER("minecraft:ladder", Shape.LADDER),
    CAMPFIRE("minecraft:campfire", Shape.SMALL),

    /** {@code data}: ordinal of {@link Stash}. */
    CHEST("minecraft:chest", Shape.SMALL),
    /** {@code data}: beat, plus {@link #JET_UP} if it blows upwards instead of towards its side. */
    JET("doomforge:fire_jet"),
    /** {@code data}: ordinal of {@link Garrison}. */
    TRAP("doomforge:ember_trap", Shape.EMPTY),
    /** {@code data}: number of its text. */
    STELE("doomforge:stele", Shape.SMALL),
    FORGE("doomforge:forge", Shape.SMALL),
    CRUCIBLE("doomforge:crucible", Shape.SMALL),
    /** {@code data}: column plus {@link DoorShape#WIDTH} times row, seen from outside. */
    DOOR("doomforge:foundry_door", Shape.DOOR);

    public static final int JET_UP = 8;

    /** What a thing leaves free of its block, for whoever checks a drawing. */
    public enum Shape {
        FULL, EMPTY, LIQUID, GRATE, STAIRS, SLAB, WALL, BARS, CHAIN, SMALL, CARPET, CROSS, LADDER, PILLAR, DOOR
    }

    public final String id;
    public final Shape shape;

    Mat(String id) {
        this(id, Shape.FULL);
    }

    Mat(String id, Shape shape) {
        this.id = id;
        this.shape = shape;
    }

    /** One can stand on it as on a floor. */
    public boolean floor() {
        return switch (shape) {
            case FULL, GRATE, PILLAR, STAIRS, SLAB -> true;
            default -> false;
        };
    }

    /** One can be where it is. */
    public boolean open() {
        return switch (shape) {
            case EMPTY, CARPET, CROSS, LADDER, CHAIN -> true;
            default -> false;
        };
    }
}
