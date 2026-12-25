package dev.doomforge.deep.core;

import java.util.HashMap;
import java.util.Map;

/**
 * How he stands, walks, warns and strikes. Every blow has two key poses, raised and struck, and says with which arm and
 * from where it comes long before it lands.
 */
public final class VhalPoser {
    /** What he does with his body besides a blow. */
    public enum Act { STAND, HAMMERING, WAKING, LIGHTING, DRAWING, FALLING, GUARD, STAGGER }

    /** Between two blows on the anvil while he sleeps. */
    public static final int BEAT = 30;
    public static final int BEAT_LANDS = 18;
    /** Ticks of each change on which something is heard: see {@code VhalStages}. */
    public static final int LEAP = 15;
    public static final int[] STRIKES_ANVIL = {27, 39, 52};
    public static final int DROPS_HAMMER = 18;
    public static final int GRIPS_BLADE = 30;
    public static final int BLADE_OUT = 46;
    /** Of waking up: the last blow stays on the anvil, and he roars. */
    public static final int ROAR = 24;

    private record Keys(VhalPose raised, VhalPose struck) {}

    private static final Map<String, Keys> BLOWS = new HashMap<>();

    static final VhalPose HAMMER = new VhalPose().hips(4, 0, 0).back(24, 6, 0).head(-20, -4, 0)
            .right(14, 0, 12, 14).weapon(152, 8, 0).left(-8, 0, -14, 38).legs(12, 16, -10, 14);
    static final VhalPose BLADE = new VhalPose().hips(6, 22, 0).back(20, 14, 0).head(-16, -34, 0)
            .right(10, 0, 22, 20).weapon(38, 22, 0).left(-28, 0, -10, 60).legs(-14, 22, 24, 26);
    private static final VhalPose GUARD = new VhalPose().hips(4, 18, 0).back(10, 10, 0).head(-8, -26, 0)
            .right(-62, -38, 0, 62).weapon(-32, 66, 0).left(-66, 26, 0, 72).legs(-16, 26, 22, 30);
    private static final VhalPose SLUMP = new VhalPose().hips(12, 0, 0).back(46, 12, 8).head(28, 10, 6)
            .right(-24, 0, 14, 10).weapon(58, 0, 0).left(-34, 0, -10, 14).legs(26, 52, -10, 46).doors(1);
    /** At the anvil, which reaches to his belt. */
    private static final VhalPose UP = new VhalPose().hips(-2, 14, 0).back(4, 22, 0).head(18, -22, 0)
            .right(-138, 0, -14, 46).weapon(62, 0, 0).left(-44, -8, 0, 46).legs(-8, 10, 18, 18);
    private static final VhalPose DOWN = new VhalPose().hips(6, -10, 0).back(26, -14, 0).head(8, 14, 0)
            .right(-62, -18, 0, 22).weapon(48, 0, 0).left(-52, -6, 0, 40).legs(-8, 14, 20, 24);
    private static final VhalPose ROARING = new VhalPose().hips(-6, 0, 0).back(-18, 0, 0).head(-26, 0, 0)
            .right(16, 0, 46, 40).weapon(120, 0, 0).left(16, 0, -52, 52).legs(16, 14, 16, 14).doors(1);
    private static final VhalPose TUCKED = new VhalPose().hips(16, 0, 0).back(36, 0, 0).head(-26, 0, 0)
            .right(-150, 0, -16, 34).weapon(-24, 0, 0).left(-140, 0, 10, 30).legs(56, 82, 34, 78);
    private static final VhalPose GRIP = new VhalPose().hips(8, 0, 0).back(38, -6, 0).head(12, 0, 0)
            .right(-64, -16, 0, 14).weapon(84, 0, 0).left(-70, 18, 0, 24).legs(20, 30, -14, 26);
    private static final VhalPose RAISED = new VhalPose().hips(-6, 10, 0).back(-16, 10, 0).head(-20, -10, 0)
            .right(-168, 0, -6, 6).weapon(98, 0, 0).left(18, 0, -44, 40).legs(-10, 12, 20, 18).doors(1);
    private static final VhalPose KNEELING = new VhalPose().hips(4, 0, 0).back(44, 0, 0).head(30, 0, 0)
            .right(-52, -14, 0, 34).weapon(78, 0, 0).left(-46, 16, 0, 40).legs(82, 92, -4, 88).doors(1);

    static {
        blow(VhalBlows.ANVIL,
                new VhalPose().hips(-8, 0, 0).back(-22, 8, 0).head(6, -6, 0).right(-176, 0, -12, 32).weapon(104, 0, 0)
                        .left(-156, 0, 14, 40).legs(-18, 14, 22, 18).shift(-3, 0),
                new VhalPose().hips(18, 0, 0).back(52, -8, 0).head(-34, 6, 0).right(-68, -8, 0, 2).weapon(11, 0, 0)
                        .left(-52, 12, 0, 14).legs(-20, 34, 50, 52).shift(5, 0).doors(1));
        blow(VhalBlows.SWEEP_OUT,
                new VhalPose().hips(2, 30, 0).back(16, 54, 0).head(-8, -70, 0).right(-46, 58, 20, 18).weapon(40, 6, 0)
                        .left(-64, -30, 0, 66).legs(-22, 24, 26, 28).shift(-2, 0),
                new VhalPose().hips(8, -26, 0).back(28, -42, 0).head(-16, 50, 0).right(-70, -36, 0, 4).weapon(38, -12, 0)
                        .left(28, 0, -38, 30).legs(28, 34, -24, 28).shift(4, 0));
        blow(VhalBlows.SWEEP_BACK,
                new VhalPose().hips(6, -30, 0).back(24, -56, 0).head(-14, 66, 0).right(-62, -56, 0, 20).weapon(46, -12, 0)
                        .left(20, 0, -30, 34).legs(28, 32, -24, 28).shift(1, 0),
                new VhalPose().hips(6, 26, 0).back(22, 58, 0).head(-14, -58, 0).right(-62, 48, 10, 4).weapon(38, 8, 0)
                        .left(-40, -20, 0, 50).legs(-24, 30, 28, 34).shift(3, 0).doors(1));
        blow(VhalBlows.SLAG,
                new VhalPose().hips(-4, -24, 0).back(-6, -38, 0).head(-6, 48, 0).right(-10, 10, 26, 20).weapon(214, 0, 0)
                        .left(-150, 0, -34, 62).legs(24, 24, -20, 20).shift(-2, 0),
                new VhalPose().hips(12, 18, 0).back(36, 34, 0).head(-26, -40, 0).right(30, 0, 26, 20).weapon(140, 0, 0)
                        .left(-56, 24, 0, 4).legs(-22, 28, 34, 38).shift(4, 0).doors(1));
        blow(VhalBlows.CHARGE,
                new VhalPose().hips(14, 22, 0).back(40, 18, 0).head(-44, -26, 0).right(40, 0, 28, 24).weapon(140, 0, 0)
                        .left(-70, 34, 0, 86).legs(-34, 52, 36, 58).shift(-4, 0),
                new VhalPose().hips(24, 14, 0).back(38, 22, 0).head(-46, -30, 0).right(54, 0, 24, 18).weapon(120, 0, 0)
                        .left(-84, 38, 0, 96).legs(38, 44, -34, 40).shift(6, 0));
        blow(VhalBlows.SHOVE,
                new VhalPose().hips(-2, -20, 0).back(4, -30, 0).head(-8, 40, 0).right(-6, 0, 22, 36).weapon(140, 0, 0)
                        .left(-30, -20, 0, 110).legs(20, 22, -18, 22).shift(-1, 0),
                new VhalPose().hips(8, 16, 0).back(22, 34, 0).head(-14, -36, 0).right(16, 0, 26, 30).weapon(146, 0, 0)
                        .left(-84, 12, 0, 6).legs(-20, 28, 30, 34).shift(4, 0));
        blow(VhalBlows.CUT_DOWN,
                new VhalPose().hips(-4, 12, 0).back(-12, 18, 0).head(0, -22, 0).right(-172, 0, -8, 20).weapon(96, 0, 0)
                        .left(-40, 0, -14, 60).legs(-16, 16, 22, 20).shift(-2, 0),
                new VhalPose().hips(14, -8, 0).back(40, -14, 0).head(-26, 14, 0).right(-64, -10, 0, 4).weapon(20, 0, 0)
                        .left(30, 0, -34, 24).legs(-22, 34, 40, 44).shift(4, 0).doors(0.5f));
        blow(VhalBlows.CUT_ACROSS,
                new VhalPose().hips(2, 24, 0).back(10, 44, 0).head(-6, -56, 0).right(-74, 54, 10, 30).weapon(34, 44, 0)
                        .left(-50, -20, 0, 70).legs(-20, 24, 24, 26).shift(-1, 0),
                new VhalPose().hips(8, -22, 0).back(24, -52, 0).head(-12, 56, 0).right(-72, -54, 0, 4).weapon(54, -40, 0)
                        .left(26, 0, -36, 28).legs(28, 34, -22, 26).shift(4, 0));
        blow(VhalBlows.CUT_BACK,
                new VhalPose().hips(6, -24, 0).back(20, -58, 0).head(-12, 62, 0).right(-68, -62, 0, 40).weapon(56, -52, 0)
                        .left(20, 0, -30, 36).legs(26, 32, -22, 26).shift(0, 0),
                new VhalPose().hips(4, 24, 0).back(16, 52, 0).head(-10, -54, 0).right(-74, 58, 8, 2).weapon(50, 36, 0)
                        .left(-44, -14, 0, 56).legs(-22, 28, 28, 34).shift(4, 0));
        blow(VhalBlows.CUT_RISING,
                new VhalPose().hips(10, 26, 0).back(36, 36, 0).head(-26, -48, 0).right(30, 0, 24, 6).weapon(60, 10, 0)
                        .left(-56, 0, 0, 60).legs(-18, 42, 30, 48).shift(-1, 0),
                new VhalPose().hips(-4, -16, 0).back(-8, -24, 0).head(-6, 26, 0).right(-150, 0, 10, 4).weapon(70, 0, 0)
                        .left(30, 0, -36, 28).legs(26, 20, -16, 16).shift(4, 0));
        VhalPose drawn = new VhalPose().hips(8, 34, 0).back(18, 36, 0).head(-14, -60, 0).right(26, 24, 16, 78).weapon(32, -14, 0)
                .left(-74, 20, 0, 14).legs(-32, 46, 34, 46).shift(-4, 0);
        blow(VhalBlows.THRUST, drawn,
                new VhalPose().hips(18, -14, 0).back(34, -34, 0).head(-34, 42, 0).right(-92, -8, 0, 0).weapon(42, 6, 0)
                        .left(44, 0, -26, 18).legs(-36, 34, 48, 52).shift(6, 0));
        blow(VhalBlows.STEP,
                new VhalPose().hips(16, 40, 0).back(34, 44, 0).head(-32, -72, 0).right(26, 40, 20, 44).weapon(70, 40, 0)
                        .left(-50, 0, 0, 80).legs(-34, 58, 38, 62).shift(-3, 0),
                new VhalPose().hips(30, 30, 0).back(34, 40, 0).head(-46, -56, 0).right(44, 30, 24, 20).weapon(72, 30, 0)
                        .left(30, 0, -28, 40).legs(-30, 36, 46, 50).shift(4, 0));
        blow(VhalBlows.STEP_CUT,
                new VhalPose().hips(2, 34, 0).back(8, 58, 0).head(-6, -72, 0).right(-96, 60, 6, 26).weapon(30, 48, 0)
                        .left(-50, -20, 0, 70).legs(-26, 32, 28, 34),
                new VhalPose().hips(12, -26, 0).back(30, -58, 0).head(-18, 62, 0).right(-66, -56, 0, 2).weapon(52, -38, 0)
                        .left(30, 0, -38, 26).legs(32, 38, -26, 32).shift(4, 0).doors(1));
        blow(VhalBlows.JUDGEMENT,
                new VhalPose().hips(10, 44, 0).back(18, 74, 0).head(-14, -84, 0).right(-58, 72, 14, 6).weapon(62, 60, 0)
                        .left(-60, -40, 0, 80).legs(-34, 56, 36, 60).shift(-2, 0).doors(1),
                new VhalPose().hips(12, -44, 0).back(24, -74, 0).head(-16, 84, 0).right(-74, -66, 0, 0).weapon(62, -46, 0)
                        .left(34, 0, -44, 20).legs(40, 48, -32, 44).shift(2, 0).doors(1));
    }

    private VhalPoser() {}

    private static void blow(String id, VhalPose raised, VhalPose struck) { BLOWS.put(id, new Keys(raised, struck)); }

    public static boolean knows(String blow) { return BLOWS.containsKey(blow); }

    /** The way he stands with that weapon, walking or not. {@code walk} counts steps and {@code pace} goes from 0 to 1. */
    public static VhalPose stand(VhalPose out, boolean blade, float age, float walk, float pace) {
        out.from(blade ? BLADE : HAMMER);
        float breath = (float) Math.sin(age * 0.09f);
        out.nudge(VhalPose.Joint.CHEST, 2.2f * breath, 0, 0).nudge(VhalPose.Joint.HEAD, -2.4f * breath, 0, 0)
                .nudge(VhalPose.Joint.ARM_LEFT, 0, 0, -1.5f * breath).nudge(VhalPose.Joint.ARM_RIGHT, 0, 0, 1.5f * breath);
        if (pace > 0.01f) {
            float swing = (float) Math.sin(walk) * pace;
            float other = (float) Math.cos(walk) * pace;
            VhalPose legs = out.copy().legs(swing * 34, 12 + Math.max(0, other) * 46 * pace, -swing * 34, 12 + Math.max(0, -other) * 46 * pace);
            float[] keep = {out.get(VhalPose.Joint.HIPS, 1)};
            out.towards(legs, Math.min(1, pace * 2));
            out.set(VhalPose.Joint.HIPS, 6 + 4 * pace, keep[0] * (1 - pace), swing * 3);
            // The whole weight goes from one foot to the other.
            out.nudge(VhalPose.Joint.BELLY, 0, swing * 6, -swing * 4).nudge(VhalPose.Joint.CHEST, 0, swing * 5, 0)
                    .nudge(VhalPose.Joint.HEAD, 0, -swing * 8, swing * 2).nudge(VhalPose.Joint.ARM_LEFT, swing * 26, 0, 0)
                    .nudge(VhalPose.Joint.ARM_RIGHT, -swing * 7, 0, 0);
        }
        return out;
    }

    /** @param raised,struck how far into each key pose he is, from 0 to 1 */
    public static VhalPose blow(VhalPose out, String id, float raised, float struck) {
        Keys keys = BLOWS.get(id);
        if (keys == null) return out;
        if (raised > 0) out.towards(keys.raised, raised);
        if (struck > 0) out.towards(keys.struck, struck);
        return out;
    }

    /**
     * Something else than a blow, over the pose he stands in.
     *
     * @param t      ticks since it began; for {@link Act#HAMMERING}, the clock of the world
     * @param amount for a guard and a stagger, how far into it he is
     */
    public static VhalPose act(VhalPose out, Act act, float t, float amount) {
        switch (act) {
            case HAMMERING -> beat(out, t % BEAT, BEAT_LANDS, BEAT);
            case WAKING -> {
                out.from(DOWN);
                out.nudge(VhalPose.Joint.HEAD, -34 * ease(t / 12), 0, 0); // He looks up first.
                out.towards(ROARING, ease((t - 14) / 9) * (1 - ease((t - 36) / 8)));
                if (t > 36) out.towards(HAMMER, ease((t - 36) / 8));
            }
            case LIGHTING -> {
                out.towards(TUCKED, ease(t / 5) * (1 - ease((t - LEAP + 2) / 5)));
                if (t > LEAP - 2) {
                    int from = LEAP - 2;
                    for (int lands : STRIKES_ANVIL) {
                        if (t <= lands + 4 || lands == STRIKES_ANVIL[STRIKES_ANVIL.length - 1]) {
                            if (lands != STRIKES_ANVIL[0]) out.from(DOWN);
                            float up = ease((t - from) / 6), down = ease((t - lands + 2.5f) / 3);
                            out.towards(UP, up).towards(DOWN, down);
                            break;
                        }
                        from = lands + 4;
                    }
                }
                if (t > 56) out.towards(HAMMER, ease((t - 56) / 8));
            }
            case DRAWING -> {
                out.towards(TUCKED, ease(t / 5) * (1 - ease((t - LEAP + 2) / 5)));
                out.towards(GRIP, ease((t - LEAP + 2) / 8));
                float pull = ease((t - GRIPS_BLADE) / (BLADE_OUT - GRIPS_BLADE));
                if (t > GRIPS_BLADE && t < BLADE_OUT) {
                    out.nudge(VhalPose.Joint.CHEST, -8 * pull + (float) Math.sin(t * 2.6f) * 1.6f, 0, 0);
                }
                out.towards(RAISED, ease((t - BLADE_OUT) / 6));
                if (t > 62) out.towards(BLADE, ease((t - 62) / 8));
            }
            case FALLING -> {
                out.towards(SLUMP, ease(t / 6));
                out.towards(KNEELING, ease((t - 10) / 18));
                // Once the blade has left him there is nothing to lean on.
                float empty = ease((t - EndingScript.RISE) / 20);
                out.nudge(VhalPose.Joint.HEAD, 14 * empty, 0, 0).nudge(VhalPose.Joint.ARM_RIGHT, 34 * empty, 0, 0)
                        .nudge(VhalPose.Joint.ARM_LEFT, 26 * empty, 0, 0);
            }
            case GUARD -> out.towards(GUARD, amount);
            case STAGGER -> {
                out.towards(SLUMP, amount);
                out.nudge(VhalPose.Joint.HIPS, 0, 0, amount * 3 * (float) Math.sin(t * 0.3f));
            }
            case STAND -> { }
        }
        return out;
    }

    private static void beat(VhalPose out, float t, int lands, int over) {
        out.from(DOWN).towards(UP, ease((t - 2) / 9));
        out.towards(DOWN, ease((t - lands + 2) / 2.5f));
        // The blow shakes him a little.
        if (t > lands) out.nudge(VhalPose.Joint.HEAD, 4 * (float) Math.exp(-(t - lands) * 0.6f), 0, 0);
    }

    private static float ease(float t) {
        t = Math.clamp(t, 0f, 1f);
        return t * t * (3 - 2 * t);
    }
}
