package dev.doomforge.foe;

import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.FoeRank;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;

/**
 * Optional, for a mob of our own that strikes through {@link Strikes}: what it adds to its blows. All of it happens
 * on the server.
 */
public interface MakesBlows {
    /** The warning of a blow begins, also of the second and later ones of a chain. */
    default void onBlowStart(Blow blow) {
    }

    /** Every tick from the start of the warning to the end of the rest; {@code elapsed} counts from 1. */
    default void onBlowTick(Blow blow, int elapsed) {
    }

    /**
     * The blow lands: the moment to loose a shot, raise a wave or shake the ground.
     *
     * @param hurt it hurt somebody. Blows with a longer active time go on hitting after this
     */
    default void onBlowImpact(Blow blow, boolean hurt) {
    }

    /**
     * With the new core, this player has turned one of its blows back, or stepped out of it at the last moment. The common
     * rewards are given by the caller, and the blow may have been cut already.
     */
    default void onAnswered(ServerPlayer by, boolean stepped) {
    }

    /** One of its blows has gone over this player, who would have been hit standing up. */
    default void onDucked(ServerPlayer by) {
    }

    /** Ticks between two of its attacks, on top of the rest. */
    default int pause() {
        return Strikes.PAUSE;
    }

    /** The attack is over, or {@code cut} by a parry, a stagger or for lack of a target. */
    default void onBlowsOver(boolean cut) {
    }

    /** What is heard when the warning begins, over the sound of its power; null for the common one. */
    @Nullable
    default SoundEvent blowSound(Blow blow) {
        return null;
    }

    /** Somebody tries to stagger it. Returns for how many ticks it allows it; 0 or less to shrug it off. */
    default int onStagger(int ticks) {
        return ticks;
    }

    /** How many times over it costs a player's guard to stop its blows now. */
    default float guardCost() {
        return 1;
    }

    /** Degrees it can turn each tick after its target while it warns. A slow one also begins from where it faces. */
    default float turnPerTick() {
        return Strikes.TURN_PER_TICK;
    }

    /**
     * With the new core most enemies turn slower than this, by their {@link #rank}. Not whoever fights a duel: the
     * numbers of those are measured with the speed they say.
     */
    default boolean turnsAsItSays() {
        return false;
    }

    /** How big it is, or null for what its health says. */
    @Nullable
    default FoeRank rank() {
        return null;
    }

    /**
     * Blocks between centres at which its step forward stops, if that is further than touching: a large body that leans
     * into its blow must not cover the eyes of whoever guards.
     */
    default double stepsUpTo() {
        return 0;
    }

    /** How many times as long as it says is the step forward of its blows, for whoever keeps up with quicker players. */
    default double pace() {
        return 1;
    }
}
