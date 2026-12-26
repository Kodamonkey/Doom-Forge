package dev.doomforge.combat.core.sim;

import dev.doomforge.combat.core.Move;
import dev.doomforge.combat.core.Parry;
import dev.doomforge.combat.core.Toll;
import dev.doomforge.combat.core.WeaponKind;
import dev.doomforge.rival.core.Answer;
import dev.doomforge.rival.core.Chance;
import dev.doomforge.rival.core.Mind;
import dev.doomforge.rival.core.RivalBody;

/**
 * Who a {@link PlayerSim} fights: a mind, the blows it makes and the body they come with. One of these serves any
 * number of duels. The methods after {@link #away} are only asked with the new core.
 */
public interface Rival {
    /**
     * A strike of the new core that reaches it.
     *
     * @param place in the combo, from 0
     * @param front it comes from where a guard covers
     * @param age   ticks since it began
     */
    record Strike(Move move, WeaponKind weapon, int place, boolean front, int age, Toll toll) {}

    Mind mind(Chance chance, long now);

    RivalBody body();

    /** How near it gets by stepping forward in a blow: {@code Rival#stepsUpTo} of the game. */
    default double stepsUpTo() { return 1.3; }

    /** What it keeps of a push. */
    default double pushed() { return 0.6; }

    /** Blocks between both when the duel begins. */
    double away();

    Answer answer(Mind mind, Strike strike, long now);

    /** One of its blows was parried. Returns the ticks it is helpless, or 0. */
    default int parried(Mind mind, Parry how, long now) { return mind.parried(now, how); }

    /** The player dashed out of one that nothing stops. Returns the ticks it is helpless, or 0. */
    default int stepped(Mind mind, float posture, long now) { return mind.stepped(now, posture); }
}
