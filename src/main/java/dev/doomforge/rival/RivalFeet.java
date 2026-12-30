package dev.doomforge.rival;

import dev.doomforge.foe.Footing;
import dev.doomforge.rival.core.Plan;
import dev.doomforge.rival.core.RivalBody;
import dev.doomforge.rival.core.Turning;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.phys.Vec3;

/** The steps of a rival: around its opponent, away and aside, at a real speed and never off a ledge or into fire. */
final class RivalFeet extends MoveControl {
    /** Blocks per tick on common ground for each unit of speed with the whole stick pushed. */
    private static final double GRIP = 0.98 / (1 - 0.6 * 0.91);
    private static final double LOOK_AHEAD = 0.9;
    private static final int KEEP_WAY_TICKS = 30;
    private static final int REPATH_TICKS = 5;
    private static final int ASIDE_TICKS = 5;
    private static final double ASIDE_SPEED = 0.5;
    private static final int LEAP_TICKS = 9;
    private static final double LEAP_SPEED = 0.55;
    private static final double LEAP_UP = 0.3;
    /** Walking slower behind the guard. */
    private static final double GUARDED = 0.6;

    private final Rival rival;
    private int way = 1;
    private int keepWay;
    private int repath;
    private int dodging;
    private Vec3 dodge = Vec3.ZERO;

    RivalFeet(Rival rival) {
        super(rival);
        this.rival = rival;
    }

    /** What Minecraft's walk needs as an attribute to go at this many blocks per second. */
    static double attribute(double blocksPerSecond) {
        return Math.sqrt(blocksPerSecond / 20 / GRIP);
    }

    /** Pushes the stick this way, seen from where it looks, at this many blocks per second. */
    private void pace(double forward, double left, double blocksPerSecond) {
        double length = Math.max(1, Math.hypot(forward, left));
        strafe((float) (forward / length), (float) (left / length));
        double attribute = Math.max(1.0E-3, rival.getAttributeBaseValue(Attributes.MOVEMENT_SPEED));
        speedModifier = blocksPerSecond * rival.walkingPace() / 20 / (GRIP * attribute);
    }

    /** Minecraft's own asks about the block its feet are in: on a slab or a path it finds a wall and walks straight ahead. */
    @Override
    public void tick() {
        if (operation == Operation.MOVE_TO) {
            float looks = rival.getYRot();
            super.tick();
            turnFirst(looks);
            return;
        }
        if (operation != Operation.STRAFE) {
            super.tick();
            return;
        }
        operation = Operation.WAIT;
        rival.setSpeed((float) (speedModifier * rival.getAttributeValue(Attributes.MOVEMENT_SPEED)));
        rival.setZza(strafeForwards);
        rival.setXxa(strafeRight);
    }

    /** On its way to a place near and behind it, whoever turns slowly takes shorter steps, or it would never reach it. */
    private void turnFirst(float looks) {
        double x = wantedX - rival.getX();
        double z = wantedZ - rival.getZ();
        double speed = rival.getSpeed() * rival.getSpeed() * GRIP;
        double share = Turning.share(Mth.wrapDegrees(yawTo(new Vec3(wantedX, 0, wantedZ)) - looks), Math.hypot(x, z), speed, rival.turnsBy());
        if (share < 1) {
            // Minecraft squares it on the way.
            rival.setSpeed((float) (rival.getSpeed() * Math.sqrt(share)));
        }
    }

    boolean dodging() {
        return dodging > 0;
    }

    void stand() {
        rival.getNavigation().stop();
        rival.setXxa(0); // Minecraft leaves the last sideways step on.
        rival.setZza(0);
    }

    /** Along a path, for whatever is not in front of it. */
    void go(Vec3 to, double blocksPerSecond) {
        if (--repath <= 0 || rival.getNavigation().isDone()) {
            repath = REPATH_TICKS;
            rival.setXxa(0);
            rival.getNavigation().moveTo(to.x, to.y, to.z, modifier(blocksPerSecond));
        }
    }

    private double modifier(double blocksPerSecond) {
        return attribute(blocksPerSecond * rival.walkingPace()) / Math.max(1.0E-3, rival.getAttributeBaseValue(Attributes.MOVEMENT_SPEED));
    }

    void follow(Plan plan, LivingEntity target, RivalBody body, boolean guarded) {
        double distance = Rival.distance(rival, target);
        double slow = guarded ? GUARDED : 1;
        switch (plan.feet()) {
            case STAND -> {
                stand();
                face(target);
            }
            case CLOSE_IN -> go(target.position(), body.rush() * slow);
            case CHASE -> go(target.position(), Math.max(body.rush(), RivalBody.CHASE) * slow);
            case BACK_OFF -> around(-1, target, body.speed() * slow);
            case CIRCLE -> {
                if (distance > plan.far() + 2) {
                    go(target.position(), body.speed() * slow);
                } else {
                    int ahead = distance < plan.near() ? -1 : distance > plan.far() ? 1 : 0;
                    around(ahead, target, body.speed() * (ahead == 0 ? 0.6 : 1) * slow);
                }
            }
        }
    }

    /** Circles looking at them, and nearer or away if {@code ahead} is not 0. Turns round where there is no way on. */
    private void around(int ahead, LivingEntity target, double speed) {
        rival.getNavigation().stop();
        rival.setXxa(0);
        rival.setZza(0);
        face(target);
        if (!rival.onGround() && !rival.isInWater()) {
            return;
        }
        if (--keepWay <= 0) {
            keepWay = KEEP_WAY_TICKS + rival.getRandom().nextInt(KEEP_WAY_TICKS);
            way = rival.getRandom().nextInt(3) == 0 ? -way : way;
        }
        double[][] steps = ahead == 0 ? new double[][] {{0, way}, {0, -way}}
                : new double[][] {{ahead, 0.35 * way}, {ahead, -0.7 * way}, {0, way}, {0, -way}};
        for (double[] step : steps) {
            if (fits(step[0], step[1], LOOK_AHEAD)) {
                if (step[1] * way < 0) {
                    way = -way;
                    keepWay = KEEP_WAY_TICKS;
                }
                pace(step[0], step[1], speed);
                return;
            }
        }
    }

    void face(LivingEntity target) {
        rival.getLookControl().setLookAt(target, 30, 30);
        rival.setYRot(Mth.approachDegrees(rival.getYRot(), yawTo(target.position()), 30));
    }

    float yawTo(Vec3 at) {
        return (float) (Mth.atan2(at.z - rival.getZ(), at.x - rival.getX()) * Mth.RAD_TO_DEG) - 90;
    }

    /** A push of this length over the ground, seen from where it looks. */
    private Vec3 step(double forward, double left, double length) {
        Vec3 ahead = Vec3.directionFromRotation(0, rival.getYRot());
        return ahead.scale(forward).add(new Vec3(ahead.z, 0, -ahead.x).scale(left)).normalize().scale(length);
    }

    /** There is room for its body and ground to stand on that way. */
    private boolean fits(double forward, double left, double length) {
        Vec3 to = step(forward, left, length);
        return Footing.at(rival, rival.position().add(to), 1) && Footing.room(rival, to);
    }

    /** No way back: neither straight nor to either side. */
    boolean cornered() {
        return !fits(-1, 0, 1.4) && !fits(-1, 0.8, 1.4) && !fits(-1, -0.8, 1.4);
    }

    /** Begins a quick step aside or a long jump backwards. Nothing happens where there is no room. */
    void dodge(Plan.Dodge how, LivingEntity target) {
        face(target);
        rival.setYRot(yawTo(target.position()));
        if (how == Plan.Dodge.ASIDE) {
            way = -way;
            double side = fits(-0.4, way, 1.2) ? way : fits(-0.4, -way, 1.2) ? -way : 0;
            if (side != 0) {
                launch(step(-0.4, side, ASIDE_SPEED), ASIDE_TICKS, 0);
            }
            return;
        }
        int ticks = 0;
        while (ticks < LEAP_TICKS && fits(-1, 0, (ticks + 1) * LEAP_SPEED)) {
            ticks++;
        }
        if (ticks > 1) {
            launch(step(-1, 0, LEAP_SPEED), ticks, LEAP_UP);
        }
    }

    private void launch(Vec3 speed, int ticks, double up) {
        stand();
        dodge = speed;
        dodging = ticks;
        rival.setDeltaMovement(speed.x, rival.getDeltaMovement().y + up, speed.z);
        rival.hasImpulse = true;
    }

    /** Once a tick while it dodges. */
    void keepDodging(LivingEntity target) {
        dodging--;
        face(target);
        double keep = dodging == 0 ? 0.3 : 1;
        rival.setDeltaMovement(dodge.x * keep, rival.getDeltaMovement().y, dodge.z * keep);
    }

    void stopDodging() {
        dodging = 0;
    }
}
