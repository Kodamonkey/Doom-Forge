package dev.doomforge.combat.core.sim;

import dev.doomforge.foe.core.Blow;
import java.util.Map;

/**
 * The player of straw that Gorm and Vhal were tuned with: it only knows how to run, jump, dash, parry, strike and
 * drink. What they give with it is what they give today; each one has its own, because each one was tuned with its own.
 */
public abstract class Straw implements Style {
    /**
     * Who fights. Shares go from 0 to 1.
     *
     * @param reaction ticks to understand a warning
     * @param slips    warnings that it gets wrong
     * @param greed    how often it strikes without an opening, on each tick
     */
    public record Skill(int reaction, double parries, double slips, double greed, boolean dodges, boolean baits, boolean shoots) {}

    /**
     * How one fight went.
     *
     * @param bossLeft health, or for Vhal the share of it
     * @param opened   times that he went down on his knees: Gorm for a pillar, Vhal for his posture
     * @param charges  of Gorm's
     * @param overlaps blows of Vhal's that nothing stops and that landed as the floor burst
     */
    public record Result(boolean won, int ticks, double healthLeft, double bossLeft, int drinks, Map<String, Integer> hurtBy,
            int opened, int charges, int pillarsLeft, int overlaps) {
        public double seconds() { return ticks / 20.0; }

        public double minutes() { return ticks / 1200.0; }
    }

    static final double RUN = 0.28;
    static final double WALK = 0.216;
    static final int FLASK = 4;
    static final double THIRSTY = 11;
    static final int NEVER = -1;

    final Skill skill;
    PlayerSim p;
    StrawHands hands;
    /** When the blow began that it has already seen, and the one that it has already answered. */
    long seen = NEVER;
    long decided = NEVER;
    boolean plansParry;
    boolean slips;
    double lastGap;

    Straw(Skill skill) { this.skill = skill; }

    @Override
    public final void act(PlayerSim sim) {
        p = sim;
        hands = (StrawHands) sim.hands;
        notice();
        if (!hands.busy()) think();
    }

    /** What it takes in even while a dash carries it. */
    void notice() {}

    /** With its hands and its feet free. */
    abstract void think();

    /** When the blow under way began, or {@link #NEVER}. A new one is read once: whether to parry it, and whether well. */
    final long read() {
        Blow blow = p.blow();
        if (blow == null) return NEVER;
        long at = p.now - p.cycle.elapsed();
        if (at != seen) {
            seen = at;
            plansParry = blow.parryable() && p.random.nextDouble() < skill.parries();
            slips = p.random.nextDouble() < skill.slips();
        }
        return at;
    }

}
