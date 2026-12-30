package dev.doomforge.foe;

import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.FaceOff;
import net.minecraft.server.level.ServerPlayer;

/**
 * A mob of our own that takes a {@link FaceOff}. It has a {@link FaceOffGoal} above whatever walks or strikes, and tells it
 * of its ticks, its blows and its wounds.
 */
public interface FacesOff extends FaceOff.Taker {
    FaceOffGoal faceOff();

    /** Whatever phase it is in, or whatever else keeps it from one, is for each to say. */
    @Override
    default boolean facesOff() {
        return true;
    }

    /** The blow that means it. */
    Blow faceBlow();

    /** Names the pose of the ones that do not. */
    String faceFeint();

    /** This player has won: the common ones fall. */
    void beaten(ServerPlayer by);
}
