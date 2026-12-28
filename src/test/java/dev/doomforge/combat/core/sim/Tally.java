package dev.doomforge.combat.core.sim;

import dev.doomforge.combat.core.twinblades.Form;
import java.util.EnumMap;
import java.util.Map;
import java.util.TreeMap;

/** What happened to one player in one duel. */
public final class Tally {
    /** What kept a blow from hurting. */
    public enum Answered { PARRY, PERFECT_PARRY, DASH, PERFECT_STEP, ROLL, GUARD }

    public final Map<Answered, Integer> answered = new EnumMap<>(Answered.class);
    /** What hurt the player, by blow. */
    public final Map<String, Integer> hurtBy = new TreeMap<>();
    /** The forms of the twin blades branch that came out. */
    public final Map<Form, Integer> forms = new EnumMap<>(Form.class);
    /** Health taken, whether or not it came back. */
    public double lost;
    public int strikes;
    public int timed;
    public int criticals;
    public int landed;
    /** Spells. */
    public int bolts;
    public int blocked;
    /** Strikes of the player's that were thrown back. */
    public int parriedBack;
    /** Times that the rival lost its posture. */
    public int breaks;
    /** What only this rival does: an oath of Oren's, a step of Ysra's from pillar to pillar. */
    public int special;
    /** Times that the guard could not be paid. */
    public int shattered;
    /** Strikes, guards, dashes and rolls asked for. A click while another one waits is answered by that one. */
    public int asked;
    /** Those that gave nothing and that nothing asked for later replaced. */
    public int unanswered;
    /** Those refused at once for want of stamina: the player is told. */
    public int tired;
    /** Those that came out. */
    public int actions;

    void answer(Answered how) { answered.merge(how, 1, Integer::sum); }
}
