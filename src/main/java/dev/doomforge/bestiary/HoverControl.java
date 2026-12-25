package dev.doomforge.bestiary;

import dev.doomforge.bestiary.core.Volley;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Drifts instead of walking: it gathers speed little by little, and with nowhere to go it keeps its height. */
final class HoverControl extends MoveControl {
    /** What it keeps each tick, as in {@link LanternWraith#travel}, and what of the missing speed it gains. */
    private static final double KEEPS = 0.88;
    private static final double GAINS = 0.22;
    private static final double SLOWS_WITHIN = 1.4;
    private static final int LOOKS_EVERY = 4;
    /** With the hat. */
    private static final double TALL = 2.35;
    /** At least so much over the feet it follows, to see over the edge they stand on. */
    private static final double ABOVE = 1.5;
    private static final float TURNS = 12;
    private static final int DOWN = 8;
    private static final int UP = 6;

    private double ground = Double.NaN;
    private double ceiling = Double.POSITIVE_INFINITY;
    /** It keeps up with feet at this height, over whatever is under itself. */
    private double follows = Double.NEGATIVE_INFINITY;

    HoverControl(LanternWraith mob) {
        super(mob);
    }

    /** The height for its feet where it is now. */
    double height() {
        if (Double.isNaN(ground)) {
            return mob.getY();
        }
        boolean tired = ((LanternWraith) mob).tired();
        double floats = Volley.floats(ground, ceiling, TALL, tired);
        return tired ? floats : Math.max(floats, Math.min(follows + ABOVE, ceiling - TALL));
    }

    /** Whoever it fights stands at this height, or it fights nobody: negative infinity. */
    void follow(double feet) {
        follows = feet;
    }

    @Override
    public void tick() {
        if (Double.isNaN(ground) || (mob.tickCount + mob.getId()) % LOOKS_EVERY == 0) {
            look();
        }
        Vec3 to = mob.position();
        double speed = mob.getAttributeValue(Attributes.FLYING_SPEED);
        if (operation == Operation.MOVE_TO && !((LanternWraith) mob).tired()) {
            to = new Vec3(wantedX, wantedY, wantedZ);
            speed *= speedModifier;
        } else {
            to = new Vec3(to.x, height(), to.z);
            speed = 0.14; // Being tired takes away its strength to go, not its weight.
        }
        operation = Operation.WAIT;
        Vec3 way = to.subtract(mob.position());
        double length = way.length();
        face(way);
        Vec3 wanted = length < 1.0E-3 ? Vec3.ZERO : way.scale(speed * Math.min(1, length / SLOWS_WITHIN) / length);
        Vec3 now = mob.getDeltaMovement();
        mob.setDeltaMovement(now.add(wanted.scale(1 / KEEPS).subtract(now).scale(GAINS)));
    }

    /** Whoever it fights, or where it goes. */
    private void face(Vec3 way) {
        LivingEntity target = mob.getTarget();
        Vec3 at = target != null ? target.position().subtract(mob.position()) : way;
        if (!((LanternWraith) mob).tired() && at.horizontalDistanceSqr() > 0.04) {
            mob.setYRot(rotlerp(mob.getYRot(), (float) Math.toDegrees(Math.atan2(at.z, at.x)) - 90, TURNS));
        }
    }

    private void look() {
        Level level = mob.level();
        BlockPos.MutableBlockPos pos = mob.blockPosition().mutable();
        int feet = pos.getY();
        ground = feet - DOWN;
        for (int y = feet; y > feet - DOWN; y--) {
            VoxelShape shape = level.getBlockState(pos.setY(y)).getCollisionShape(level, pos);
            if (!shape.isEmpty()) {
                ground = y + shape.max(Direction.Axis.Y);
                break;
            }
            if (!level.getFluidState(pos).isEmpty()) {
                ground = y + 1;
                break;
            }
        }
        ceiling = Double.POSITIVE_INFINITY;
        for (int y = Math.max(feet, (int) Math.ceil(ground)); y < feet + UP; y++) {
            VoxelShape shape = level.getBlockState(pos.setY(y)).getCollisionShape(level, pos);
            if (!shape.isEmpty()) {
                ceiling = y + shape.min(Direction.Axis.Y);
                break;
            }
        }
    }
}
