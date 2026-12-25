package dev.doomforge.deep.core;

import dev.doomforge.foe.core.Attack;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.BlowPower;
import dev.doomforge.foe.core.BlowShape;
import java.util.List;

/**
 * Everything he does to hurt (design, section 13), as data for the shared strikes. Distances are between centres and
 * his body takes 0.8 of them. Ids name the poses of the client.
 */
public final class VhalBlows {
    public static final String ANVIL = "vhal_anvil";
    public static final String SWEEP_OUT = "vhal_sweep_out";
    public static final String SWEEP_BACK = "vhal_sweep_back";
    public static final String SLAG = "vhal_slag";
    public static final String CHARGE = "vhal_charge";
    public static final String SHOVE = "vhal_shove";
    public static final String CUT_DOWN = "vhal_cut_down";
    public static final String CUT_ACROSS = "vhal_cut_across";
    public static final String CUT_BACK = "vhal_cut_back";
    public static final String CUT_RISING = "vhal_cut_rising";
    public static final String THRUST = "vhal_thrust";
    public static final String STEP = "vhal_step";
    public static final String STEP_CUT = "vhal_step_cut";
    public static final String JUDGEMENT = "vhal_judgement";

    /** The shock of the hammer on the floor. */
    public static final double WAVE_REACH = 10;
    public static final double WAVE_SPEED = 0.5;
    /** From his feet to where the head of the hammer comes down. */
    public static final double HAMMER_REACH = 2.6;
    public static final int SLAG_BALLS = 3;
    /** From the throw until each ball comes down; the mark is on the floor all that time. */
    public static final int SLAG_FALL = 26;
    public static final int SLAG_APART = 7;
    public static final double SLAG_RADIUS = 1.9;
    public static final int EMBERS_TICKS = 100;
    /** The line of fire of the second phase: the floor glows this long before it bursts. */
    public static final int FIRE_WARN = 18;
    public static final double FIRE_LENGTH = 9;
    public static final double FIRE_WIDTH = 1.6;
    public static final int FIRE_TICKS = 50;
    /** After his last cut, his shadow repeats it. */
    public static final int ECHO_TICKS = 20;
    /** Blocks he steps back from it, so that nobody has to guess which of the two is about to cut. */
    public static final double ECHO_BACK = 2.2;
    /** Higher than this over the floor, the Judgement goes by under the feet. */
    public static final double JUDGEMENT_HEIGHT = 0.9;
    private static final double STEP_SPEED = 0.95;
    /** How far the blade gets without a step. */
    private static final double CUT = 3.7;
    /** How far behind his target the step ends. */
    private static final double STEP_BEYOND = 2.4;
    /** For what he aims at somebody far away: a blow that touches nobody by itself. */
    private static final BlowShape THROW = new BlowShape(BlowShape.Kind.NONE, 40, 0, BlowShape.WHOLE_BODY);

    private final float harm;

    public VhalBlows(double harm) { this.harm = (float) harm; }

    private Blow blow(String id, int windup, int recovery, double reach, float damage) {
        return Blow.of(id, windup, recovery, reach).damage(damage * harm).sweeps();
    }

    public Attack anvil() {
        return Attack.of(blow(ANVIL, 22, 30, 3.9, 14).power(BlowPower.STRONG));
    }

    public Attack sweep() {
        BlowShape half = BlowShape.cone(4.1, 180);
        return Attack.of(blow(SWEEP_OUT, 16, 2, 4.1, 10).shape(half).advance(1), blow(SWEEP_BACK, 12, 26, 4.1, 10).shape(half));
    }

    public Attack slag() {
        return Attack.of(blow(SLAG, 20, 18, 1, 0).shape(THROW).advance(0));
    }

    public Attack charge() {
        return Attack.of(blow(CHARGE, 20, 36, 1, 13).charge(0.8, 15).power(BlowPower.UNSTOPPABLE));
    }

    /** For whoever drinks in his face or stays under his arms. */
    public Attack shove() {
        return Attack.of(blow(SHOVE, 10, 14, 3.4, 5));
    }

    private Blow cut(String id, int windup, int recovery) {
        return blow(id, windup, recovery, CUT, 7).shape(BlowShape.cone(CUT, 120)).advance(1.4);
    }

    /** Three, four or five cuts; no two of them have the same rhythm. The long rest after them is the time to answer. */
    public List<Attack> chains() {
        return List.of(
                Attack.of(cut(CUT_ACROSS, 11, 2), cut(CUT_BACK, 9, 7), cut(CUT_DOWN, 12, 40)),
                Attack.of(cut(CUT_RISING, 12, 0), cut(CUT_DOWN, 12, 9), cut(CUT_BACK, 9, 40)),
                Attack.of(cut(CUT_BACK, 10, 1), cut(CUT_ACROSS, 10, 1), cut(CUT_BACK, 9, 10), cut(CUT_DOWN, 12, 40)),
                Attack.of(cut(CUT_DOWN, 12, 5), cut(CUT_ACROSS, 9, 2), cut(CUT_BACK, 10, 11), cut(CUT_RISING, 10, 40)),
                Attack.of(cut(CUT_ACROSS, 11, 1), cut(CUT_BACK, 10, 1), cut(CUT_ACROSS, 10, 10), cut(CUT_RISING, 9, 2),
                        cut(CUT_DOWN, 12, 44)));
    }

    /** Runs its target through from afar. */
    public Attack thrust() {
        return Attack.of(blow(THRUST, 16, 28, 1, 9).charge(1.1, 10).power(BlowPower.STRONG));
    }

    /** He goes by, without touching, and cuts from behind. {@code distance} to whom he crosses. */
    public Attack step(double distance) {
        int ticks = (int) Math.ceil((distance + STEP_BEYOND) / STEP_SPEED);
        return Attack.of(blow(STEP, 11, 0, 1, 0).charge(STEP_SPEED, ticks).shape(THROW), blow(STEP_CUT, 11, 26, 3.8, 8)
                .shape(BlowShape.cone(3.8, 120)).advance(1));
    }

    public Attack judgement() {
        return Attack.of(blow(JUDGEMENT, 40, 50, 1, 16).power(BlowPower.UNSTOPPABLE)
                .shape(BlowShape.around(60).upTo(JUDGEMENT_HEIGHT)).advance(0));
    }

    /** The same attack with his anvil in between: his feet cannot step forward, so his arms go that much further. */
    public static Attack over(Attack attack) {
        return new Attack(attack.blows().stream().map(VhalBlows::over).toList());
    }

    private static Blow over(Blow blow) {
        BlowShape s = blow.shape();
        return s.kind() != BlowShape.Kind.CONE ? blow
                : blow.shape(new BlowShape(s.kind(), s.reach() + blow.advance(), s.spread(), s.height())).advance(0);
    }

    /** What the shock along the floor does to those it catches. It is jumped, or crossed with a dash. */
    public Blow wave() {
        return blow("vhal_wave", 1, 0, 1, 6).shape(BlowShape.none()).defences(false, false);
    }

    /** Whether his shadow repeats this one: the last cut of a chain, parried or not. {@code index} counts from 0. */
    public static boolean leavesEcho(VhalPhase phase, Blow blow, int index) {
        return phase == VhalPhase.LAST_BLADE && index >= 2 && blow.recovery() >= 26 && blow.power().steel()
                && blow.shape().kind() == BlowShape.Kind.CONE;
    }

    /** The same cut again, by his shadow, whose arms are never longer than the blade. */
    public Blow echo(Blow last) {
        BlowShape s = last.shape();
        return new Blow(last.id(), ECHO_TICKS, 1, 10, 6, new BlowShape(s.kind(), Math.min(CUT, s.reach()), s.spread(), s.height()), 0, last.lunge(), BlowPower.NORMAL, true, true,
                true, last.damage(), 1);
    }

    /** Health that a ball takes where it comes down, and that the embers or the fire take every time they bite. */
    public float slagDamage() { return 8 * harm; }

    public float fireDamage() { return 3 * harm; }
}
