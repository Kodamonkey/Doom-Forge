package dev.doomforge.mobility.core;

import static dev.doomforge.mobility.core.StanceRules.End.*;

import dev.doomforge.combat.core.CutMatrix.Doing;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What each {@link Stance} allows, costs and what ends it, with the new core. Client and server read this same table: a
 * new stance is a new row. If the server refuses one, the player drops it and nobody moves them.
 *
 * @param doing    what the hands and the feet may do in it, and from when; what they do then takes its place
 * @param ticks    how long it lasts by itself, or {@link #ENDLESS}
 * @param speeds   the push it gives, in blocks on each tick; empty if the keys or the fall carry the player
 * @param lowTicks how long the body is {@link Roll#LOW_HEIGHT} tall
 * @param fitsGaps it goes where only the low body fits
 * @param cost     stamina, once
 * @param tires    paying for it holds the recovery of the stamina back
 * @param waitTicks ticks from its start to the next one of any that waits
 * @param strikes  how many it gives before the next one ends it
 * @param upkeep   what lasting costs
 */
public record StanceRules(Doing doing, int ticks, List<Double> speeds, int lowTicks, boolean fitsGaps, float cost,
        boolean tires, int waitTicks, Set<End> ends, int strikes, Upkeep upkeep) {
    public static final int ENDLESS = Integer.MAX_VALUE;
    /** This long off the ground is no step or stair. */
    private static final int AIR_TICKS = 3;

    /** What ends a stance besides time and whatever takes its place. */
    public enum End {
        FLUID, LOCK, AIR, HIT,
        /** The feet on the ground. */
        GROUND,
        /** A blow that gets through. */
        HURT,
        /** Something else carries the body, or it is nobody's to stop. */
        CARRIED
    }

    /**
     * The stamina does not come back meanwhile, if it takes any.
     *
     * @param perSecond  stamina
     * @param inFight    the same while somebody fights the player
     * @param fightTicks how long it lasts then: a rival without a way to the player would hide and heal
     */
    public record Upkeep(float perSecond, float inFight, int fightTicks) {
        static final Upkeep NONE = new Upkeep(0, 0, ENDLESS);

        public float perTick(boolean fight) { return (fight ? inFight : perSecond) / 20; }

        public boolean any() { return perSecond > 0; }
    }

    private static final int ANY = Integer.MAX_VALUE;

    private static final Map<Stance, StanceRules> ROWS = new EnumMap<>(Map.of(
            Stance.ROLL, push(Doing.ROLL, Push.ROLL, Roll.LOW_TICKS, false, true, FLUID, LOCK),
            Stance.SLIDE, push(Doing.SLIDE, Push.SLIDE, Push.SLIDE.size() - 1, true, false, FLUID, LOCK, AIR, HIT),
            Stance.LEDGE, hands(Doing.HANGING, ENDLESS, 2, new Upkeep(0.5f, 1.5f, 60), GROUND),
            Stance.CLIMB_UP, hands(Doing.CLIMBING, LedgeMotion.CLIMB_TICKS, ANY, Upkeep.NONE),
            Stance.VAULT, hands(Doing.VAULTING, Vault.TICKS, ANY, Upkeep.NONE),
            Stance.PLUNGE, free(Doing.PLUNGE_FALL, ENDLESS),
            Stance.PLUNGE_LANDING, free(Doing.PLUNGE_LANDING, PlungeLanding.TICKS)));
    /** Also for the glide, whose rules are still in {@link MobilityRules}, and for those that do not exist yet. */
    private static final StanceRules STANDING = free(Doing.FREE, ENDLESS);

    private static StanceRules push(Doing doing, List<Double> speeds, int lowTicks, boolean fitsGaps, boolean tires,
            End first, End... others) {
        return new StanceRules(doing, speeds.size(), speeds, lowTicks, fitsGaps, Roll.COST, tires, Roll.WAIT_TICKS,
                EnumSet.of(first, others), ANY, Upkeep.NONE);
    }

    private static StanceRules free(Doing doing, int ticks) {
        return new StanceRules(doing, ticks, List.of(), 0, false, 0, false, 0, Set.of(), ANY, Upkeep.NONE);
    }

    private static StanceRules hands(Doing doing, int ticks, int strikes, Upkeep upkeep, End... more) {
        Set<End> ends = EnumSet.of(FLUID, LOCK, HURT, CARRIED);
        ends.addAll(List.of(more));
        return new StanceRules(doing, ticks, List.of(), 0, false, 0, false, 0, ends, strikes, upkeep);
    }

    public static StanceRules of(Stance stance) { return ROWS.getOrDefault(stance, STANDING); }

    /** @param airTicks since the player left the ground */
    public boolean endedBy(MobilityFacts facts, int airTicks) {
        return ends.contains(FLUID) && facts.has(Flag.IN_FLUID) || ends.contains(LOCK) && facts.has(Flag.MOVEMENT_LOCKED)
                || ends.contains(AIR) && !facts.has(Flag.GROUNDED) && airTicks >= AIR_TICKS
                || ends.contains(GROUND) && facts.has(Flag.GROUNDED) || ends.contains(CARRIED) && (facts.has(Flag.RIDING)
                || facts.has(Flag.FLYING) || facts.has(Flag.GLIDING) || facts.has(Flag.SPECTATOR));
    }

    public boolean endsWhenHurt() { return ends.contains(HURT); }

    public boolean endsOnHit() { return ends.contains(HIT); }
}
