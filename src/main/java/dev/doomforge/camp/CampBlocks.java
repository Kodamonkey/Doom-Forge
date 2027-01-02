package dev.doomforge.camp;

import dev.doomforge.camp.core.CampPlan;
import dev.doomforge.camp.core.Held;
import dev.doomforge.camp.core.Own;
import dev.doomforge.ruin.AshVeilBlock;
import dev.doomforge.ruin.RuinRegistry;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BellAttachType;

/** What they bring, put where there was nothing but air and taken away again. No other block is ever touched, nor told of it. */
final class CampBlocks {
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    /** How far from its height in the drawing the ground around a bastion may be. */
    private static final int UNEVEN = 5;

    private CampBlocks() {
    }

    /** @return those that did find their place */
    static List<Held.Put> put(ServerLevel level, BlockPos middle, List<Own> own) {
        List<Held.Put> all = new ArrayList<>();
        // From the ground up, and first what the ways in cannot do without.
        for (Own each : own.stream().sorted(Comparator.comparing((Own o) -> o.thing() == Own.Thing.VEIL).thenComparingInt(o -> o.at().y())).toList()) {
            BlockPos at = middle.offset(each.at().x(), each.at().y(), each.at().z());
            switch (each.thing()) {
                case BELL, BALE -> put(level, at, each.thing(), all);
                case BOX -> column(level, at, all);
                case VEIL -> {
                    if (each.at().y() == 0) { // The one over it goes with it.
                        veil(level, at, all);
                    }
                }
            }
        }
        return all;
    }

    /** Its top is where the drawing says: under it, as many more as it takes to reach the ground. */
    private static void column(ServerLevel level, BlockPos top, List<Held.Put> all) {
        int ground = ground(level, top);
        if (top.getY() - ground >= UNEVEN) {
            return;
        }
        for (int y = ground; y <= top.getY(); y++) {
            put(level, top.atY(y), Own.Thing.BOX, all);
        }
    }

    /** Two cells of cloth down to the ground, which may be a step higher than in the drawing. */
    private static void veil(ServerLevel level, BlockPos low, List<Held.Put> all) {
        if (all.size() + 2 <= CampPlan.BLOCKS && level.getBlockState(low.above()).isAir()) {
            BlockPos foot = low.atY(ground(level, low.above()));
            put(level, foot.above(), Own.Thing.VEIL, all);
            put(level, foot, Own.Thing.VEIL, all);
        }
    }

    /** The lowest cell of air of this column, going down from here. */
    private static int ground(ServerLevel level, BlockPos from) {
        BlockPos.MutableBlockPos at = from.mutable();
        while (level.getBlockState(at).isAir() && from.getY() - at.getY() < UNEVEN) {
            at.move(Direction.DOWN);
        }
        return at.getY() + 1;
    }

    private static void put(ServerLevel level, BlockPos at, Own.Thing thing, List<Held.Put> all) {
        if (all.size() < CampPlan.BLOCKS && level.getBlockState(at).isAir() && level.setBlock(at, state(level, at, thing), QUIET)) {
            all.add(new Held.Put(at.asLong(), thing));
        }
    }

    private static BlockState state(ServerLevel level, BlockPos at, Own.Thing thing) {
        return switch (thing) {
            case BELL -> Blocks.BELL.defaultBlockState().setValue(BellBlock.ATTACHMENT, BellAttachType.FLOOR);
            case BOX -> Blocks.BARREL.defaultBlockState();
            case BALE -> Blocks.HAY_BLOCK.defaultBlockState();
            case VEIL -> RuinRegistry.ASH_VEIL.get().defaultBlockState().setValue(AshVeilBlock.END, !level.getBlockState(at.below()).isAir())
                    .setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH);
        };
    }

    /** @return those that nobody can get to now, for another time */
    static List<Held.Put> take(ServerLevel level, List<Held.Put> own, double alone) {
        List<Held.Put> still = new ArrayList<>();
        for (Held.Put each : own) {
            BlockPos at = BlockPos.of(each.at());
            if (!level.isLoaded(at) || level.hasNearbyAlivePlayer(at.getX(), at.getY(), at.getZ(), alone)) {
                still.add(each);
            } else if (level.getBlockState(at).is(state(level, at, each.thing()).getBlock())
                    && !(level.getBlockEntity(at) instanceof Container box && !box.isEmpty())) { // Somebody's things: it is theirs now.
                level.setBlock(at, Blocks.AIR.defaultBlockState(), QUIET);
            }
        }
        return still;
    }
}
