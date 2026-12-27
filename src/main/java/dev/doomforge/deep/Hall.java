package dev.doomforge.deep;

import dev.doomforge.DoomForge;
import dev.doomforge.deep.core.HallPlan;
import dev.doomforge.deep.core.HallPlan.Part;
import dev.doomforge.foe.core.Lunge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Where the hall of {@link HallPlan} stands in the Deep Forge, and its blocks. */
public final class Hall {
    public static final ResourceKey<Level> DEEP = ResourceKey.create(Registries.DIMENSION,
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "deep_forge"));
    /** Height of the blocks of the floor. */
    public static final int FLOOR = 64;
    /** On the floor, in the middle. */
    public static final Vec3 MIDDLE = new Vec3(0.5, FLOOR + 1, 0.5);
    /** At the west end of his anvil: whoever comes down sees him from the side, against the fire. */
    public static final Vec3 SMITH = MIDDLE.add(-4.7, 0, 0);
    static final float SMITH_YAW = -90;
    public static final Vec3 ARRIVAL = MIDDLE.add(0, 0, HallPlan.ARRIVAL);
    public static final Vec3 LIGHT = MIDDLE.add(0, 0, HallPlan.EXIT);
    /** Beside where they come in, out of his sight. */
    static final Vec3 GRAVES = MIDDLE.add(3.5, 0, HallPlan.ARRIVAL - 0.5);
    /** Over the anvil. */
    static final Vec3 OVER_ANVIL = MIDDLE.add(0, 2.4, 0);
    private static final int OUT = HallPlan.SHAFT + 3;
    /** Nobody needs to be told of each block, and nothing next to it changes with it. */
    private static final int QUIETLY = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

    private Hall() {
    }

    public static boolean is(Level level) {
        return level.dimension() == DEEP;
    }

    /** On the floor or in the air over it. */
    public static boolean holds(Vec3 at) {
        return HallPlan.holds(at.x - MIDDLE.x, at.y - MIDDLE.y, at.z - MIDDLE.z);
    }

    /** There is floor under it. */
    static boolean bears(Vec3 at) {
        return HallPlan.bears(at.x - MIDDLE.x, at.z - MIDDLE.z);
    }

    /** Whether his anvil stops a straight run of somebody that wide, {@code half} to each side. */
    static boolean anvilBars(Vec3 from, Vec3 to, double half) {
        return HallPlan.anvilBars(from.x - MIDDLE.x, from.z - MIDDLE.z, to.x - MIDDLE.x, to.z - MIDDLE.z, half);
    }

    /** Whether the border is only beside somebody who runs that way, and not in front of him. */
    static boolean scrapesRim(Vec3 at, Vec3 way) {
        double x = at.x - MIDDLE.x;
        double z = at.z - MIDDLE.z;
        return HallPlan.leansOnRim(x, z) && !Lunge.headOn(HallPlan.intoRim(x, z, way.x, way.z));
    }

    static Vec3 backFrom(Vec3 at) {
        double[] to = HallPlan.backFrom(at.x - MIDDLE.x, at.z - MIDDLE.z);
        return MIDDLE.add(to[0], 0, to[1]);
    }

    /** Puts back every block that is not as it should be. The first time, all of them. */
    static void build(ServerLevel level) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = -OUT; x <= OUT; x++) {
            for (int z = -OUT; z <= OUT; z++) {
                for (int up = HallPlan.BOTTOM; up <= HallPlan.TOP; up++) {
                    Part part = HallPlan.at(x, up, z);
                    BlockState wanted = part == Part.FIRE ? DeepRegistry.FIRE.get().piece(x, up) : state(part);
                    pos.set(x, FLOOR + up, z);
                    if (level.getBlockState(pos) != wanted) {
                        level.setBlock(pos, wanted, QUIETLY);
                    }
                }
            }
        }
    }

    /** How hot the metal of one third of the floor runs, or of all three with -1. */
    static void heat(ServerLevel level, int third, int heat) {
        if (!is(level)) {
            return;
        }
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = -HallPlan.FLOOR; x <= HallPlan.FLOOR; x++) {
            for (int z = -HallPlan.FLOOR; z <= HallPlan.FLOOR; z++) {
                if (HallPlan.at(x, 0, z) == Part.CHANNEL && (third < 0 || HallPlan.third(x, z) == third)) {
                    warm(level, pos.set(x, FLOOR, z), heat);
                }
            }
        }
    }

    /** The great mouth. */
    static void stoke(ServerLevel level, int heat) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = -15; x <= 15; x++) {
            for (int z = -OUT; z <= -HallPlan.SHAFT + 11; z++) {
                for (int up = -9; up <= 33; up++) {
                    if (HallPlan.at(x, up, z) == Part.FIRE) {
                        warm(level, pos.set(x, FLOOR + up, z), heat);
                    }
                }
            }
        }
    }

    /** How hot the great mouth burns, or -1 if there is none. */
    public static int mouth(Level level) {
        BlockState state = level.getBlockState(new BlockPos(0, FLOOR + 5, -HallPlan.FIRE));
        return state.getBlock() instanceof HallFireBlock ? state.getValue(HallBlock.HEAT) : -1;
    }

    private static void warm(ServerLevel level, BlockPos pos, int heat) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof HallBlock && state.getValue(HallBlock.HEAT) != heat) {
            level.setBlock(pos, state.setValue(HallBlock.HEAT, heat), QUIETLY);
        }
    }

    private static BlockState state(Part part) {
        return switch (part) {
            case AIR -> Blocks.AIR.defaultBlockState();
            case PLATE -> of(DeepRegistry.PLATE.get());
            case TILE, ANVIL_BASE -> of(DeepRegistry.TILE.get());
            case RIM, GATE, MAW -> of(DeepRegistry.TRIM.get());
            case CHANNEL -> of(DeepRegistry.CHANNEL.get());
            case ANVIL -> of(DeepRegistry.ANVIL.get());
            case ANVIL_LIP, CHAIN, TOOTH -> of(DeepRegistry.IRON.get());
            case KEEL, WALL, BED -> of(DeepRegistry.BRICK.get());
            case RIB -> of(DeepRegistry.RIB.get());
            case EMBER -> of(DeepRegistry.EMBERS.get());
            case FIRE -> of(DeepRegistry.FIRE.get());
            case LAVA -> Blocks.LAVA.defaultBlockState();
        };
    }

    private static BlockState of(Block block) {
        return block.defaultBlockState();
    }
}
