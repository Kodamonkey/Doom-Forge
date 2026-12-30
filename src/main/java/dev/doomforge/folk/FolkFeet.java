package dev.doomforge.folk;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.phys.Vec3;

/** Takes a neighbour from one point to the next, at a person's pace. Backwards they go on looking where they looked. */
final class FolkFeet extends MoveControl {
    /** Of Minecraft's speed; on an ordinary floor, 0.16 blocks per tick. */
    private static final float PACE = 0.075F;
    private static final double THERE = 0.12;
    private static final double SLOWS = 0.3;
    private static final float TURNS = 30;
    /** A step up that needs a jump. */
    private static final double HIGH_STEP = 0.6;
    private static final int PATIENCE = 30;
    private static final int PATIENCE_PER_POINT = 15;

    private final Deque<Vec3> way = new ArrayDeque<>();
    private boolean backwards;
    private int patience;

    FolkFeet(Neighbour who) {
        super(who);
    }

    void go(List<Vec3> points, boolean backwards) {
        way.clear();
        way.addAll(points);
        this.backwards = backwards;
        patience = PATIENCE + PATIENCE_PER_POINT * points.size();
    }

    boolean walking() {
        return !way.isEmpty();
    }

    /** Where they end, or where they are. */
    Vec3 goal() {
        return way.isEmpty() ? mob.position() : way.getLast();
    }

    void stop() {
        way.clear();
    }

    @Override
    public void tick() {
        while (!way.isEmpty() && (--patience <= 0 || away(way.peek()) < THERE * (way.size() > 1 ? 3 : 1))) {
            if (patience <= 0) {
                way.clear(); // Something is in between that was not there: wherever they are will do.
            } else {
                way.poll();
            }
        }
        mob.setXxa(0);
        mob.setZza(0);
        if (way.isEmpty()) {
            return;
        }
        Vec3 to = way.peek();
        double dx = to.x - mob.getX();
        double dz = to.z - mob.getZ();
        double far = Math.hypot(dx, dz);
        if (!backwards) {
            mob.setYRot(rotlerp(mob.getYRot(), (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90, TURNS));
        }
        float sin = Mth.sin(mob.getYRot() * Mth.DEG_TO_RAD);
        float cos = Mth.cos(mob.getYRot() * Mth.DEG_TO_RAD);
        double slow = way.size() > 1 ? 1 : Math.clamp(far / SLOWS, 0.3, 1);
        mob.setSpeed(PACE);
        mob.setZza((float) ((dz * cos - dx * sin) / far * slow));
        mob.setXxa((float) ((dx * cos + dz * sin) / far * slow));
        if (to.y - mob.getY() > HIGH_STEP && far < 1.3) {
            mob.getJumpControl().jump();
        }
    }

    private double away(Vec3 point) {
        return Math.hypot(point.x - mob.getX(), point.z - mob.getZ());
    }
}
