package dev.doomforge.mobility;

import dev.doomforge.mobility.core.Wall;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Looks for walls beside a player, only when a wall jump is asked for. Common code: runs on both sides.
 *
 * <p>A wall has to be there for the legs and for the shoulders: the edge of a single block, which the player is
 * rather trying to get on top of, is none.
 */
public final class WallFinder {
    /** Shares of the player's height. */
    private static final double LEGS_FROM = 0.05;
    private static final double LEGS_TO = 0.35;
    private static final double SHOULDERS_FROM = 0.6;
    private static final double SHOULDERS_TO = 0.85;
    /** Left out at each end of the player's side, so that a corner barely touched does not count. */
    private static final double CORNER = 0.1;

    private WallFinder() {
    }

    public static List<Wall> around(Player player, double reach) {
        List<Wall> walls = new ArrayList<>(2);
        AABB box = player.getBoundingBox();
        for (Direction side : Direction.Plane.HORIZONTAL) {
            double legs = face(player, side, slice(box, side, reach, LEGS_FROM, LEGS_TO));
            if (Double.isNaN(legs) || Double.isNaN(face(player, side, slice(box, side, reach, SHOULDERS_FROM, SHOULDERS_TO)))) {
                continue;
            }
            walls.add(Wall.at(-side.getStepX(), -side.getStepZ(), legs));
        }
        return walls;
    }

    /** The block of that wall beside the player's feet, for its sound and its dust. */
    public static BlockPos block(Player player, Wall wall) {
        double inside = wall.plane() / 16.0;
        double x = wall.nx() == 0 ? player.getX() : inside - wall.nx() * 0.05;
        double z = wall.nz() == 0 ? player.getZ() : inside - wall.nz() * 0.05;
        return BlockPos.containing(x, player.getY() + player.getBbHeight() * 0.2, z);
    }

    private static AABB slice(AABB box, Direction side, double reach, double from, double to) {
        boolean x = side.getAxis() == Direction.Axis.X;
        double height = box.getYsize();
        double minX = side.getStepX() > 0 ? box.maxX : side.getStepX() < 0 ? box.minX - reach : box.minX + CORNER;
        double maxX = side.getStepX() > 0 ? box.maxX + reach : side.getStepX() < 0 ? box.minX : box.maxX - CORNER;
        double minZ = x ? box.minZ + CORNER : side.getStepZ() > 0 ? box.maxZ : box.minZ - reach;
        double maxZ = x ? box.maxZ - CORNER : side.getStepZ() > 0 ? box.maxZ + reach : box.minZ;
        return new AABB(minX, box.minY + height * from, minZ, maxX, box.minY + height * to, maxZ);
    }

    /** Where the nearest solid face looking at the player is on that axis, or NaN if there is nothing solid. */
    private static double face(Player player, Direction side, AABB slice) {
        double nearest = Double.NaN;
        boolean positive = side.getAxisDirection() == Direction.AxisDirection.POSITIVE;
        for (VoxelShape shape : player.level().getBlockCollisions(player, slice)) {
            double face = positive ? shape.min(side.getAxis()) : shape.max(side.getAxis());
            if (Double.isNaN(nearest) || (positive ? face < nearest : face > nearest)) {
                nearest = face;
            }
        }
        return nearest;
    }
}
