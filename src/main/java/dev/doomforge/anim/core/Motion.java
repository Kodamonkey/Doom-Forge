package dev.doomforge.anim.core;

/**
 * How a player has been moving, smoothed over the last ticks: what the gait needs and the game does not
 * tell the model. It works the same for the other players, of whom only the place is known.
 */
public final class Motion {
    /** Minecraft's walking amount per block moved in a tick. */
    private static final double AMOUNT_PER_BLOCK = 4;
    /** Slower than this, a player has no direction worth following. */
    private static final double STILL = 0.02;
    /** The upward speed of a jump, in blocks per tick. */
    private static final double JUMP = 0.42;
    /** Off the ground for this long is a jump or a fall, not a stair. */
    private static final int AIRBORNE = 2;
    /** Landing after this long in the air bends the knees. */
    private static final int FLIGHT = 5;

    /**
     * @param forward  share of the movement that goes where the body looks, -1 to 1
     * @param left     share that goes to its left, -1 to 1
     * @param speed    like the walking amount, without its lag: 0 still, 1 sprinting
     * @param backward 1 when walking backwards
     * @param sprint   1 when sprinting
     * @param air      1 when off the ground
     * @param rise     1 going up as in a jump, -1 falling as fast
     * @param dip      1 just after landing
     */
    public record Now(float forward, float left, float speed, float backward, float sprint, float air, float rise,
            float dip) {
        public static final Now STILL = new Now(1, 0, 0, 0, 0, 0, 0, 0);

        static Now lerp(Now a, Now b, float t) {
            return new Now(mix(a.forward, b.forward, t), mix(a.left, b.left, t), mix(a.speed, b.speed, t),
                    mix(a.backward, b.backward, t), mix(a.sprint, b.sprint, t), mix(a.air, b.air, t),
                    mix(a.rise, b.rise, t), mix(a.dip, b.dip, t));
        }
    }

    private Now before = Now.STILL;
    private Now now = Now.STILL;
    private int airTicks;
    private boolean backing;

    /** One tick moved by this many blocks, seen from the body. */
    public void tick(double forward, double left, double up, boolean grounded, boolean sprinting) {
        before = now;
        double moved = Math.hypot(forward, left);
        boolean moving = moved > STILL;
        double ahead = moving ? forward / moved : now.forward;
        double aside = moving ? left / moved : now.left;
        // Apart, so that walking sideways does not flicker between both ways of stepping.
        backing = ahead < (backing ? -0.1 : -0.35);
        float dip = grounded && airTicks >= FLIGHT ? 1 : now.dip * 0.55f;
        airTicks = grounded ? 0 : airTicks + 1;
        now = new Now(mix(now.forward, ahead, 0.4f), mix(now.left, aside, 0.4f),
                (float) Math.min(1, moved * AMOUNT_PER_BLOCK),
                approach(now.backward, backing ? 1 : 0, 0.25f),
                approach(now.sprint, sprinting && moving ? 1 : 0, 0.2f),
                approach(now.air, airTicks >= AIRBORNE ? 1 : 0, grounded ? 0.5f : 0.34f),
                grounded ? 0 : mix(now.rise, Math.clamp(up / JUMP, -1, 1), 0.5f), dip);
    }

    /** Between the last two ticks. */
    public Now at(float partialTick) {
        return Now.lerp(before, now, partialTick);
    }

    private static float mix(double a, double b, float t) { return (float) (a + (b - a) * t); }

    private static float approach(float value, float goal, float step) {
        return value < goal ? Math.min(goal, value + step) : Math.max(goal, value - step);
    }
}
