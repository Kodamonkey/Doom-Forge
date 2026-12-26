package dev.doomforge.twinblades;

import dev.doomforge.DoomForge;

/** Names of the animations of the twin blades branch, all for two blades. Written by {@code tools/twin_blades_clips.py}. */
public final class TwinBladesClips {
    /** Contact, when the cut flies off, 5; 12 ticks. */
    public static final String WIND_BLADE = DoomForge.MOD_ID + ":wind_blade";
    /** Contact 5, 14 ticks. */
    public static final String STEEL_CROSS = DoomForge.MOD_ID + ":steel_cross";
    /** The body goes through in 4 ticks and cuts in that one; 14 ticks. */
    public static final String BACK_EDGE = DoomForge.MOD_ID + ":back_edge";
    /** A cut every 3 ticks from the 4 to the 28, the last one at 32; 40 ticks. */
    public static final String BLADE_STORM = DoomForge.MOD_ID + ":blade_storm";

    private TwinBladesClips() {
    }

    /**
     * Hit number {@code index} (from 0) of the chain of a light weapon when the second blade cuts too, two ticks after the
     * first one. The same lengths and contacts as the hits of that weapon: 5 and 2, 5 and 2, 8 and 3.
     */
    public static String twin(int index) {
        return DoomForge.MOD_ID + ":twin_slash_" + (index + 1);
    }
}
