package dev.doomforge.combat.core.sim;

import dev.doomforge.combat.core.DefenseAward;
import dev.doomforge.combat.core.Parry;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.BlowKind;
import dev.doomforge.foe.core.BlowShape;
import dev.doomforge.rival.core.Answer;
import dev.doomforge.rival.core.Hit;

/**
 * The rival's half of one duel: its body, its blows and what they leave in the air and on the floor. Where it stands and
 * the blow it is making are in {@link PlayerSim}, for whoever fights it sees them. {@link Duellist} does for anybody of
 * the size of a person who thinks with a mind; whoever fights in another way brings its own.
 */
abstract class Foe {
    final PlayerSim p;
    double facingX;
    double facingZ = -1;

    Foe(PlayerSim p) { this.p = p; }

    /** Its half of a tick. */
    abstract void tick();

    /** What is left, in the health of its body. */
    abstract double health();

    /** Something of the player's reaches it. */
    abstract Answer answer(Hit hit);

    /** And it was let in: so much before armour. */
    abstract void hurt(double damage, BlowKind kind);

    /** One of its blows was turned back. */
    abstract void parried(Blow blow, Parry how);

    /** The player dashed out of one that nothing stops, and is owed this. */
    abstract void stepped(DefenseAward award);

    /** A strike of the player's has pushed it. */
    void push(double strength) {}

    /** It has lost its posture, and lies open for that. */
    abstract boolean broken();

    /** The player is where its guard covers. */
    abstract boolean front();

    // The size of its body.

    /** From its middle to its side. */
    double half() { return BlowShape.PLAYER_HALF_WIDTH; }

    double tall() { return 1.95; }

    /** Between both middles when the bodies touch. */
    final double touches() { return half() + BlowShape.PLAYER_HALF_WIDTH; }

    /** Whoever walks into it moves it too. */
    boolean pushable() { return true; }

    /** Whether a blow made now reaches a player so tall, with their feet so high. */
    boolean reaches(Blow blow, double up, double height) {
        return blow.shape().catches(p.spot(p.x, p.z, up, height), tall());
    }

    // What the player sees, besides the blow under way.

    /** It would stop a strike now, or pay it back. */
    boolean guards() { return false; }

    /** It fights from afar, and gets away from whoever comes near. */
    boolean casts() { return false; }

    /** There to be struck without waiting for it to rest, if nothing is coming. */
    boolean exposed() { return false; }

    /** From this far one does not have to answer that blow. */
    double safeFrom(Blow blow) { return Double.POSITIVE_INFINITY; }

    /** That blow only sends something flying. */
    boolean throwsWith(Blow blow) { return false; }

    /** Helpless, or resting: the moment to strike. */
    boolean open() { return p.staggered() && p.staggeredUntil - p.now > 3 || p.resting(); }

    /** Whether this blow of its hurts by itself. */
    boolean harms(Blow blow) { return true; }

    /** Things of its in the air. */
    int flying() { return 0; }

    /** One of those arrives in this many ticks, or before. */
    boolean arrivesWithin(int ticks) { return false; }

    /** Blocks to keep away from it now, or 0: something is about to burst around it. */
    double burstsWithin() { return 0; }

    /** It is between two phases: nobody hurts anybody. */
    boolean away() { return false; }

    /** It walks slower than a player runs. */
    boolean lumbers() { return false; }

    /** The shock that runs along the floor towards the player, or null. */
    Ring ring() { return null; }

    /** Something that was left behind is about to cut from here, or null. */
    Shade shade() { return null; }

    /** Whether the floor there burns, or is about to and has been for so many ticks. */
    boolean hot(double x, double z, int after) { return false; }

    /** Where it does itself the most harm if it runs at the player, or null. */
    double[] post() { return null; }

    /**
     * @param began  tells one from another
     * @param radius of its front on this tick; {@code speed}, blocks per tick
     */
    record Ring(long began, double x, double z, double radius, double speed) {}

    /** @param at the tick on which it cuts */
    record Shade(long at, double x, double z, double reach) {}

    /** What stopping one of its blows costs, times the usual. */
    float guardTimes() { return 1; }

    /** Whether there is floor there, and nothing on it, for a player. */
    boolean holds(double x, double z) { return true; }

    /** The player goes that way over its floor, as far as that lets them. */
    void carry(double dx, double dz) {
        if (holds(p.x + dx, p.z)) p.x += dx;
        if (holds(p.x, p.z + dz)) p.z += dz;
    }
}
