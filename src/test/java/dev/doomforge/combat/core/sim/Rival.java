package dev.doomforge.combat.core.sim;

import dev.doomforge.combat.core.Move;
import dev.doomforge.combat.core.MoveSpec;
import dev.doomforge.combat.core.WeaponKind;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.rival.core.Answer;
import dev.doomforge.rival.core.Chance;
import dev.doomforge.rival.core.Mind;
import dev.doomforge.rival.core.RivalBody;

/**
 * Who a {@link PlayerSim} fights: a mind, the blows it makes and the body they come with. One of these serves any
 * number of duels. The last three methods are only asked with the new core.
 */
public interface Rival {
    /**
     * A strike of the new core that reaches it.
     *
     * @param place      in the combo, from 0
     * @param front      it comes from where a guard covers
     * @param age        ticks since it began
     * @param afterParry a parry had opened the rival
     */
    record Strike(Move move, MoveSpec spec, WeaponKind weapon, int place, boolean front, int age, boolean timed,
            boolean repeated, boolean afterParry) {}

    Mind mind(Chance chance, long now);

    RivalBody body();

    /** How near it gets by stepping forward in a blow: {@code Rival#stepsUpTo} of the game. */
    default double stepsUpTo() { return 1.3; }

    /** What it keeps of a push. */
    default double pushed() { return 0.6; }

    /** Blocks between both when the duel begins. */
    double away();

    /** One of its blows as it is with the new core. */
    default Blow blow(Blow today) { return today; }

    Answer answer(Mind mind, Strike strike, long now);

    /** One of its blows was parried, and that takes this much posture. Returns the ticks it is helpless, or 0. */
    int parried(Mind mind, float posture, long now);

    /** Something other than a strike takes this much posture. Returns the ticks it is helpless, or 0. */
    int worn(Mind mind, float posture, long now);
}
