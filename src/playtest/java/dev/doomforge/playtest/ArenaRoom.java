package dev.doomforge.playtest;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The room of the arena: 24 by 24 blocks without a roof, with its panel on the wall behind the player. Places are
 * measured from its middle, on the floor; the player looks to +z.
 */
final class ArenaRoom {
    static final int NOW_LEVER = 4;
    static final List<Integer> PAUSE_LEVERS = List.of(6, 7);
    /** Behind this row of blocks is the wall of the panel. */
    static final int PANEL = -12;
    static final int HEIGHT = 5;
    private static final int NEAREST = -12;
    private static final int FURTHEST = 11;
    /** Something to fall from, on the left of the player and short of the letters: this high, from this block to that one. */
    static final int PLATFORM_HEIGHT = 4;
    static final BlockPos PLATFORM_FROM = new BlockPos(8, 0, -3);
    static final BlockPos PLATFORM_TO = new BlockPos(FURTHEST, PLATFORM_HEIGHT - 1, 4);
    /** Blocks between two lines of the floor. */
    private static final int LINES = 4;
    private static final int BUTTON_HEIGHT = 1;
    private static final int SIGN_HEIGHT = 2;
    /** Pixels of text in a line of a board. */
    private static final int BOARD_WIDTH = 400;
    /** Without its neighbours: a button would look for its wall before it is there. */
    private static final int QUIETLY = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private final ServerLevel level;
    private final BlockPos middle;

    ArenaRoom(ServerLevel level, BlockPos middle) {
        this.level = level;
        this.middle = middle;
    }

    BlockPos block(int x, int y, int z) {
        return middle.offset(x, y, z);
    }

    Vec3 place(double x, double y, double z) {
        return Vec3.atLowerCornerOf(middle).add(x, y, z);
    }

    /** From wall to wall, and as high as anybody jumps. */
    AABB inside() {
        return new AABB(place(NEAREST, -1, NEAREST), place(FURTHEST + 1, 4 * HEIGHT, FURTHEST + 1));
    }

    void build(boolean now, int pause) {
        for (int x = NEAREST - 1; x <= FURTHEST + 1; x++) {
            for (int z = NEAREST - 1; z <= FURTHEST + 1; z++) {
                boolean wall = x < NEAREST || x > FURTHEST || z < NEAREST || z > FURTHEST;
                boolean line = Math.floorMod(x, LINES) == 0 || Math.floorMod(z, LINES) == 0;
                put(x, -1, z, (line ? Blocks.SMOOTH_QUARTZ : Blocks.SMOOTH_STONE).defaultBlockState());
                for (int y = 0; y < HEIGHT; y++) {
                    put(x, y, z, (wall ? Blocks.STONE_BRICKS : Blocks.AIR).defaultBlockState());
                }
            }
        }
        platform();
        for (ArenaStation station : ArenaStation.values()) {
            put(station.button, BUTTON_HEIGHT, PANEL,
                    Blocks.STONE_BUTTON.defaultBlockState().setValue(ButtonBlock.FACING, Direction.SOUTH));
            sign(station.button, "", station.title, station.what, "");
        }
        lever(NOW_LEVER, now);
        sign(NOW_LEVER, "COMBATE", "arriba: Antes", "abajo: Ahora", "");
        for (int i = 0; i < PAUSE_LEVERS.size(); i++) {
            lever(PAUSE_LEVERS.get(i), i < pause);
        }
        sign(PAUSE_LEVERS.get(0), "PAUSA", "al golpear", "(las dos", "palancas)");
        sign(PAUSE_LEVERS.get(1), "Abajo:", "0, ninguna", "1, normal", "2, doble");
    }

    /** With its stairs on the side the player comes from. */
    private void platform() {
        BlockState brick = Blocks.STONE_BRICKS.defaultBlockState();
        for (BlockPos at : BlockPos.betweenClosed(PLATFORM_FROM, PLATFORM_TO)) {
            put(at.getX(), at.getY(), at.getZ(), at.getY() == PLATFORM_HEIGHT - 1 ? Blocks.SMOOTH_QUARTZ.defaultBlockState() : brick);
        }
        for (int x = PLATFORM_FROM.getX(); x <= PLATFORM_TO.getX(); x++) {
            for (int step = 0; step < PLATFORM_HEIGHT; step++) {
                int z = PLATFORM_FROM.getZ() - PLATFORM_HEIGHT + step;
                for (int y = 0; y < step; y++) {
                    put(x, y, z, brick);
                }
                put(x, step, z, Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH));
            }
        }
    }

    private void put(int x, int y, int z, BlockState state) {
        level.setBlock(block(x, y, z), state, QUIETLY);
    }

    private void lever(int x, boolean down) {
        put(x, BUTTON_HEIGHT, PANEL, Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACING, Direction.SOUTH)
                .setValue(LeverBlock.POWERED, down));
    }

    private void sign(int x, String... lines) {
        put(x, SIGN_HEIGHT, PANEL, Blocks.DARK_OAK_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING, Direction.SOUTH));
        if (level.getBlockEntity(block(x, SIGN_HEIGHT, PANEL)) instanceof SignBlockEntity sign) {
            SignText text = new SignText().setColor(DyeColor.WHITE).setHasGlowingText(true);
            for (int i = 0; i < lines.length; i++) {
                text = text.setMessage(i, Component.literal(lines[i]));
            }
            sign.setText(text, true);
            sign.setWaxed(true);
        }
    }

    /** Whether this button or lever is down. */
    boolean down(int x) {
        BlockState state = level.getBlockState(block(x, BUTTON_HEIGHT, PANEL));
        return state.hasProperty(LeverBlock.POWERED) && state.getValue(LeverBlock.POWERED);
    }

    /** One of its buttons or levers. */
    boolean onPanel(BlockPos at) {
        return at.getZ() == block(0, 0, PANEL).getZ() && at.getY() == block(0, BUTTON_HEIGHT, 0).getY();
    }

    /** What to do, in large letters over the heads of the enemies, and what the panel is, over it. */
    void hang(Component board) {
        letters(place(0, 2.4, FURTHEST + 0.9), 180, 2.4F, board);
        letters(place(0, 3.4, PANEL + 0.1), 0, 1.6F, ArenaTexts.panel());
    }

    private void letters(Vec3 at, float yaw, float scale, Component text) {
        CompoundTag shape = new CompoundTag();
        shape.put("translation", vector(0, 0, 0));
        shape.put("left_rotation", vector(0, 0, 0, 1));
        shape.put("scale", vector(scale, scale, scale));
        shape.put("right_rotation", vector(0, 0, 0, 1));
        CompoundTag tag = new CompoundTag();
        tag.put(Display.TAG_TRANSFORMATION, shape);
        tag.putString(Display.TextDisplay.TAG_TEXT, Component.Serializer.toJson(text, level.registryAccess()));
        tag.putInt("line_width", BOARD_WIDTH);
        tag.putInt("background", 0xC0101018);
        tag.putString("alignment", "left");
        Display.TextDisplay letters = EntityType.TEXT_DISPLAY.create(level);
        letters.load(tag);
        letters.moveTo(at.x, at.y, at.z, yaw, 0);
        level.addFreshEntity(letters);
    }

    private static ListTag vector(float... values) {
        ListTag out = new ListTag();
        for (float value : values) {
            out.add(FloatTag.valueOf(value));
        }
        return out;
    }
}
