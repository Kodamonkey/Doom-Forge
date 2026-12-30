package dev.doomforge.folk;

import dev.doomforge.folk.core.Cell;
import dev.doomforge.folk.core.Ground;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The land around somebody, for one search: what has been looked at is not looked at again. */
final class FolkGround implements Ground {
    private static final double WIDE = 0.6;
    private static final double HIGH = 1.8;
    private static final double OTHERS_WITHIN = 12;

    private final Level level;
    private final Map<Cell, Boolean> known = new HashMap<>();
    private final List<Vec3> others;

    /** @param around whoever is near here and is not {@code self} has their own place, or the one where they are going */
    FolkGround(Level level, Vec3 around, Entity self) {
        this.level = level;
        others = level.getEntitiesOfClass(FolkBody.class, AABB.ofSize(around, 2 * OTHERS_WITHIN, 6, 2 * OTHERS_WITHIN), e -> e != self)
                .stream().map(e -> e instanceof Neighbour neighbour ? neighbour.goal() : e.position()).toList();
    }

    static Cell cell(BlockPos pos) {
        return new Cell(pos.getX(), pos.getY(), pos.getZ());
    }

    /** Where somebody's feet are. On a slab or a carpet it is still that block; just over a floor, the one above it. */
    static Cell under(Entity who) {
        return cell(BlockPos.containing(who.getX(), who.getY() + 0.01, who.getZ()));
    }

    private static BlockPos pos(Cell cell) {
        return new BlockPos(cell.x(), cell.y(), cell.z());
    }

    /** The middle of its floor. */
    Vec3 floor(Cell cell) {
        return new Vec3(cell.x() + 0.5, cell.y() + Math.max(0, height(pos(cell))), cell.z() + 0.5);
    }

    private double height(BlockPos pos) {
        double height = level.getBlockFloorHeight(pos);
        if (height < 1) {
            return height;
        }
        // As high as an open door, which is beside whoever goes through: there is the floor below it.
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP) ? 0 : Double.NEGATIVE_INFINITY;
    }

    @Override
    public boolean stands(Cell cell) {
        return known.computeIfAbsent(cell, c -> looks(pos(c)));
    }

    private boolean looks(BlockPos pos) {
        if (!level.isLoaded(pos)) {
            return false;
        }
        double height = height(pos);
        BlockState in = level.getBlockState(pos);
        BlockState below = level.getBlockState(pos.below());
        // Nobody stands on a forge, a chest or a bed, nor in the fire.
        if (Double.isInfinite(height) || !in.getFluidState().isEmpty() || in.hasBlockEntity() || in.isAir() && below.hasBlockEntity()
                || in.getBlock() instanceof DoorBlock && !in.getValue(DoorBlock.OPEN) || in.getBlock() instanceof BaseFireBlock
                || in.getBlock() instanceof SweetBerryBushBlock || below.is(Blocks.MAGMA_BLOCK)) {
            return false;
        }
        double y = pos.getY() + height;
        AABB body = new AABB(pos.getX() + 0.5 - WIDE / 2, y, pos.getZ() + 0.5 - WIDE / 2, pos.getX() + 0.5 + WIDE / 2, y + HIGH,
                pos.getZ() + 0.5 + WIDE / 2).deflate(1e-4);
        return level.noBlockCollision(null, body);
    }

    @Override
    public boolean gate(Cell cell) {
        BlockPos pos = pos(cell);
        return isGate(level.getBlockState(pos)) || isGate(level.getBlockState(pos.above())) || level.getBlockState(pos.below()).is(BlockTags.STAIRS);
    }

    private static boolean isGate(BlockState state) {
        return state.is(BlockTags.DOORS) || state.is(BlockTags.FENCE_GATES) || state.is(BlockTags.TRAPDOORS)
                || state.is(BlockTags.CLIMBABLE) || state.is(BlockTags.STAIRS);
    }

    @Override
    public boolean taken(Cell cell) {
        return others.stream().anyMatch(at -> Math.abs(at.y - cell.y()) < 2 && Math.hypot(at.x - cell.x() - 0.5, at.z - cell.z() - 0.5) < 0.8);
    }
}
