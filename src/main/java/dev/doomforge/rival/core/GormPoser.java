package dev.doomforge.rival.core;

import java.util.HashMap;
import java.util.Map;

/**
 * How he sits, gets up, walks, warns and strikes. Every blow has two key poses, raised and struck, and shows what is
 * coming with a different part of him: a foot, the anvil, the crucible on his back or his whole shoulder.
 */
public final class GormPoser {
    /** What he does with his body besides a blow. */
    public enum Act { SEATED, RISING, OPEN, REELING, DYING }

    private record Keys(GormPose raised, GormPose struck) {}

    private static final Map<String, Keys> BLOWS = new HashMap<>();

    static final GormPose STAND = new GormPose().hips(4, 0, 0).back(20, 0, 0).head(-14, 0, 0)
            .right(-8, 0, 16, 16).left(-14, 0, -14, 24).legs(10, 14, -4, 12);
    private static final GormPose SEATED = new GormPose().hips(-4, 0, 0).back(34, 0, 0).head(16, 0, 0)
            .right(-46, 14, 10, 24).left(-30, 0, -26, 22).legs(76, 58, 64, 44);
    /** Both fists on the floor, to push himself up. */
    private static final GormPose PUSHING = new GormPose().hips(22, 0, 0).back(38, 0, 0).head(-34, 0, 0)
            .right(-66, 0, 14, 8).left(-64, 0, -14, 8).legs(74, 92, 40, 74);
    private static final GormPose ROARING = new GormPose().hips(-6, 0, 0).back(-16, 0, 0).head(-26, 0, 0)
            .right(10, 0, 56, 44).left(6, 0, -60, 40).legs(16, 12, -14, 12).gates(0.45f);
    private static final GormPose KNEELING = new GormPose().hips(-10, 0, 0).back(4, 0, 0).head(-14, 8, 12)
            .right(4, 0, 26, 12).left(4, 0, -30, 14).legs(78, 70, -4, 92).gates(1);
    private static final GormPose REELING = new GormPose().hips(-8, 14, 0).back(-14, 24, 0).head(-10, -20, 0)
            .right(16, 0, 48, 40).left(26, 0, -62, 36).legs(24, 20, -26, 14).gates(0.2f);
    private static final GormPose HEAP = new GormPose().hips(26, 0, 6).back(58, 0, 8).head(34, 0, 12)
            .right(-64, 0, 30, 10).left(-70, 0, -34, 6).legs(66, 112, 58, 112).gates(1);

    static {
        blow(GormBlows.STOMP,
                new GormPose().hips(-12, 0, -10).back(-6, -8, -10).head(10, 0, 6).right(-20, 0, 58, 40)
                        .left(8, 0, -50, 30).legs(98, 74, -10, 18),
                new GormPose().hips(16, 0, 4).back(34, 6, 4).head(-32, 0, 0).right(22, 0, 40, 20)
                        .left(20, 0, -38, 24).legs(46, 52, -28, 40).shift(3, 0));
        blow(GormBlows.STOMP_AGAIN,
                new GormPose().hips(-12, 0, 10).back(-6, 8, 10).head(10, 0, -6).right(8, 0, 52, 30)
                        .left(-20, 0, -58, 40).legs(-10, 18, 98, 74),
                new GormPose().hips(16, 0, -4).back(34, -6, -4).head(-32, 0, 0).right(20, 0, 38, 24)
                        .left(22, 0, -40, 20).legs(-28, 40, 46, 52).shift(3, 0));
        blow(GormBlows.SWEEP,
                new GormPose().hips(2, -30, 0).back(14, -56, 0).head(-8, 74, 0).right(-52, 20, 0, 66)
                        .left(-34, -40, -62, 14).legs(24, 26, -22, 24).shift(-2, 0),
                new GormPose().hips(8, 28, 0).back(28, 52, 0).head(-18, -62, 0).right(28, 0, 40, 24)
                        .left(-72, 50, 0, 4).legs(-24, 26, 32, 36).shift(3, 0));
        blow(GormBlows.SWEEP_BACK,
                new GormPose().hips(6, 30, 0).back(26, 56, 0).head(-16, -68, 0).right(20, 0, 34, 30)
                        .left(-74, 60, 0, 34).legs(-22, 26, 28, 32).shift(1, 0),
                new GormPose().hips(4, -28, 0).back(18, -54, 0).head(-10, 62, 0).right(-40, 10, 0, 50)
                        .left(-52, -40, -40, 4).legs(28, 32, -24, 28).shift(3, 0));
        blow(GormBlows.RAIN,
                new GormPose().hips(22, 0, 0).back(56, 0, 0).head(16, 0, 0).right(-62, 0, 26, 30)
                        .left(-62, 0, -26, 30).legs(48, 62, 30, 54),
                new GormPose().hips(-8, 0, 0).back(-26, 0, 0).head(-20, 0, 0).right(26, 0, 54, 24)
                        .left(26, 0, -56, 20).legs(10, 10, 6, 10).gates(0.3f));
        blow(GormBlows.CHARGE,
                new GormPose().hips(26, -16, 0).back(48, -14, 0).head(-62, 26, 0).right(-52, 0, 18, 6)
                        .left(-10, 0, -34, 44).legs(-10, 60, 60, 76).shift(-5, 0),
                new GormPose().hips(26, -26, 0).back(40, -22, 0).head(-54, 44, 0).right(-34, -20, 14, 60)
                        .left(44, 0, -32, 26).legs(20, 30, -10, 30).shift(3, 0));
    }

    private GormPoser() {}

    private static void blow(String id, GormPose raised, GormPose struck) { BLOWS.put(id, new Keys(raised, struck)); }

    public static boolean knows(String blow) { return BLOWS.containsKey(blow); }

    /** The way he stands, walking or not. {@code walk} counts steps and {@code pace} goes from 0 to 1. */
    public static GormPose stand(GormPose out, float age, float walk, float pace) {
        out.from(STAND);
        breathe(out, age, 1);
        if (pace > 0.01f) {
            walk(out, walk, pace);
        }
        return out;
    }

    private static void breathe(GormPose out, float age, float deep) {
        float breath = (float) Math.sin(age * 0.07f) * deep;
        out.nudge(GormPose.Joint.CHEST, 2.2f * breath, 0, 0).nudge(GormPose.Joint.HEAD, -2.4f * breath, 0, 0)
                .nudge(GormPose.Joint.ARM_LEFT, 0, 0, -2 * breath).nudge(GormPose.Joint.ARM_RIGHT, 0, 0, 2 * breath);
    }

    /** All his weight goes from one foot to the other, and his arms hang behind it. */
    private static void walk(GormPose out, float walk, float pace) {
        float swing = (float) Math.sin(walk) * pace;
        float other = (float) Math.cos(walk) * pace;
        GormPose legs = out.copy().legs(swing * 38, 12 + Math.max(0, other) * 52 * pace, -swing * 38, 12 + Math.max(0, -other) * 52 * pace);
        out.towards(legs, Math.min(1, pace * 2));
        out.nudge(GormPose.Joint.HIPS, 3 * pace, 0, swing * 5).nudge(GormPose.Joint.BELLY, 0, swing * 7, -swing * 7)
                .nudge(GormPose.Joint.CHEST, 0, swing * 7, -swing * 4).nudge(GormPose.Joint.HEAD, 0, -swing * 12, swing * 5)
                .nudge(GormPose.Joint.ARM_LEFT, swing * 24, 0, 0).nudge(GormPose.Joint.ARM_RIGHT, -swing * 24, 0, 0);
    }

    /** @param raised,struck how far into each key pose he is, from 0 to 1 */
    public static GormPose blow(GormPose out, String id, float raised, float struck) {
        Keys keys = BLOWS.get(id);
        if (keys == null) return out;
        if (raised > 0) out.towards(keys.raised, raised);
        if (struck > 0) out.towards(keys.struck, struck);
        return out;
    }

    /** Over the pose of the charge, his legs. {@code t} are ticks since he began to run, at two steps every ten. */
    public static GormPose run(GormPose out, float t, float share) {
        float swing = (float) Math.sin(t * 0.63f);
        float other = (float) Math.cos(t * 0.63f);
        GormPose legs = out.copy().legs(26 + swing * 52, 30 + Math.max(0, other) * 60, 26 - swing * 52, 30 + Math.max(0, -other) * 60)
                .nudge(GormPose.Joint.ARM_LEFT, swing * 22, 0, 0).nudge(GormPose.Joint.HIPS, 0, 0, swing * 5);
        return out.towards(legs, share);
    }

    /** The foot he scrapes the floor with before he runs. {@code t} are ticks of warning. */
    public static GormPose scrape(GormPose out, float t, float share) {
        float back = (float) Math.sin(t * Math.PI / 8);
        return out.nudge(GormPose.Joint.LEG_RIGHT, 24 * back * share, 0, 0).nudge(GormPose.Joint.HEAD, 0, 0, 6 * back * share);
    }

    /**
     * Something else than a blow, over the pose he stands in.
     *
     * @param t      ticks since it began; for {@link Act#SEATED} and {@link Act#OPEN}, his age
     * @param amount how far into it he is, where it is not told by {@code t}
     */
    public static GormPose act(GormPose out, Act act, float t, float amount) {
        switch (act) {
            case SEATED -> {
                out.towards(SEATED, amount);
                breathe(out, t * 0.7f, amount * 1.3f);
            }
            case RISING -> {
                out.from(SEATED).nudge(GormPose.Joint.HEAD, -44 * ease(t / 10), 0, 0); // He looks up first.
                out.towards(PUSHING, ease((t - 10) / 9));
                out.towards(ROARING, ease((t - 22) / 8));
                if (t > 28) out.nudge(GormPose.Joint.HEAD, 2 * (float) Math.sin(t * 2.4f) * (1 - ease((t - 38) / 6)), 0, 0);
                out.towards(STAND, ease((t - 42) / 9));
            }
            case OPEN -> {
                out.towards(KNEELING, amount);
                float breath = (float) Math.sin(t * 0.24f) * amount;
                out.nudge(GormPose.Joint.CHEST, 3 * breath, 0, 0).nudge(GormPose.Joint.HEAD, -2 * breath, 0, 2 * breath);
            }
            case REELING -> out.towards(REELING, amount);
            case DYING -> {
                out.towards(KNEELING, ease(t / 7));
                out.nudge(GormPose.Joint.HEAD, -30 * ease((t - 6) / 8) * (1 - ease((t - 18) / 8)), 0, 0);
                out.towards(HEAP, fall((t - 17) / 9));
                if (t > 26) out.nudge(GormPose.Joint.CHEST, 5 * (float) (Math.exp(-(t - 26) * 0.3) * Math.sin((t - 26) * 0.9)), 0, 0);
            }
        }
        return out;
    }

    private static float ease(float t) {
        t = Math.clamp(t, 0f, 1f);
        return t * t * (3 - 2 * t);
    }

    /** Faster and faster, and then the floor. */
    private static float fall(float t) {
        t = Math.clamp(t, 0f, 1f);
        return t * t;
    }
}
