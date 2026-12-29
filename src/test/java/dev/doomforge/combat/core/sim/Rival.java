package dev.doomforge.combat.core.sim;

import dev.doomforge.rival.core.Chance;
import dev.doomforge.rival.core.Mind;
import dev.doomforge.rival.core.RivalBody;
import java.util.SplittableRandom;
import java.util.random.RandomGenerator;

/**
 * Who a {@link PlayerSim} fights: a mind, that brings its blows, and the body they come with. One of these serves any
 * number of duels. Whoever does more than walk and strike says how in {@link #enter}.
 */
public interface Rival {
    Mind mind(Chance chance, long now);

    RivalBody body();

    /** How near it gets by stepping forward in a blow: {@code Rival#stepsUpTo} of the game. */
    default double stepsUpTo() { return 1.3; }

    /** What it keeps of a push. */
    default double pushed() { return 0.6; }

    /** Blocks between both when the duel begins. */
    double away();

    /** What whoever gets as far as it usually wears. */
    default Gear gear() { return Gear.IRON; }

    /** How many times as fast as its body says it walks, against somebody who is this much quicker than in Minecraft. */
    default double legs(double pace) { return pace; }

    /** Ticks after which nobody has won. */
    default int longest() { return PlayerSim.LONGEST; }

    /** Not {@code java.util.Random}: its first numbers for neighbouring seeds are alike. */
    default RandomGenerator dice(long seed) { return new SplittableRandom(seed); }

    /** What a critical of the body of straw is worth against it. */
    default double strawCritical() { return 2; }

    /** Its half of one duel. */
    default Foe enter(PlayerSim p) { return new Duellist(p, this, mind(p::luck, p.now)); }
}
