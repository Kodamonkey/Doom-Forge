package dev.doomforge.foe;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Where a mob that steps aside or backwards, without a path, can put its feet. The floor may be lower than a whole
 * block: a slab, a village path, soul sand.
 */
public final class Footing {
    /** From the feet up to a height that is in the block over the floor, whatever the floor is made of. */
    private static final double OVER_FLOOR = 0.5;
    /** What every walking mob steps up without a jump. */
    private static final double STEP = 0.55;
    /** Share of its speed that Minecraft gives to whoever strafes, and what anybody pushes in the water. */
    private static final double STRAFES = 0.25;
    private static final double SWIMS = 0.02;

    private Footing() {
    }

    /**
     * There is ground at this place, neither burning nor under deep water. Half a block up counts too.
     *
     * @param at   on a level with its feet
     * @param down blocks it lets itself fall
     */
    public static boolean at(Mob mob, Vec3 at, int down) {
        BlockPos pos = BlockPos.containing(at.x, at.y + OVER_FLOOR, at.z);
        for (int i = -1; i <= down; i++) {
            if (stands(mob, pos.below(i))) {
                return true;
            }
        }
        return false;
    }

    private static boolean stands(Mob mob, BlockPos pos) {
        PathType type = WalkNodeEvaluator.getPathTypeStatic(mob, pos);
        // It does not go into the water by itself, but in it it can walk where its head is out.
        return type == PathType.WALKABLE || type == PathType.WATER_BORDER
                || type == PathType.WATER && mob.isInWater() && mob.level().getFluidState(pos.above()).isEmpty()
                && WalkNodeEvaluator.getPathTypeStatic(mob, pos.below()) == PathType.BLOCKED;
    }

    /** Its body fits after this step, also if that takes it up onto a slab. */
    public static boolean room(Mob mob, Vec3 step) {
        AABB there = mob.getBoundingBox().move(step);
        return mob.level().noCollision(mob, there.setMinY(there.minY + Math.min(STEP, there.getYsize() / 2)));
    }

    /**
     * A tick of walking forward and to its left, from -1 to 1, without turning. {@code MoveControl.strafe} takes a
     * floor lower than a block, or a shore, for a wall and walks straight ahead, so there it is pushed as much by hand.
     */
    static void strafe(Mob mob, float forward, float left) {
        if (WalkNodeEvaluator.getPathTypeStatic(mob, mob.blockPosition()) == PathType.WALKABLE) {
            mob.getMoveControl().strafe(forward, left);
        } else {
            double speed = mob.isInWater() ? SWIMS : STRAFES * mob.getAttributeValue(Attributes.MOVEMENT_SPEED);
            mob.moveRelative((float) speed, new Vec3(left, 0, forward));
        }
    }
}
