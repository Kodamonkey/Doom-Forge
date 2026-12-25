package dev.doomforge.deep.core;

/** The ending, tick by tick. It begins when he has knelt down. */
public final class EndingScript {
    public enum Beat {
        NONE,
        /** The unfinished blade leaves his hands and hangs over the anvil. */
        BLADE_RISES,
        /** One of the three blows that nobody gives, and that finish it. */
        HAMMERED,
        /** It comes to whoever has won. */
        BLADE_GIVEN,
        /** The great mouth roars and gold runs through the channels. */
        FORGE_BURNS,
        /** The sentence, and the fog of the world turns golden. */
        WORDS,
        /** The way back opens. */
        LIGHT
    }

    /** He goes down on one knee, and turns to ash while the blade is finished. */
    public static final int KNEEL = 30;
    public static final int CRUMBLE = 150;
    public static final int RISE = 40;
    private static final int[] BLOWS = {78, 98, 122};
    /** Finished, it leaves the anvil. */
    public static final int LEAVES = 130;
    public static final int GIVEN = 150;
    public static final int BURNS = 172;
    public static final int WORDS = 200;
    public static final int LIGHT = 300;
    public static final int OVER = 320;

    private EndingScript() {}

    public static Beat at(int tick) {
        for (int blow : BLOWS) {
            if (tick == blow) return Beat.HAMMERED;
        }
        return switch (tick) {
            case RISE -> Beat.BLADE_RISES;
            case GIVEN -> Beat.BLADE_GIVEN;
            case BURNS -> Beat.FORGE_BURNS;
            case WORDS -> Beat.WORDS;
            case LIGHT -> Beat.LIGHT;
            default -> Beat.NONE;
        };
    }

    /** How finished the blade is at that moment, from 0 to 1. */
    public static float finished(int tick) {
        int struck = 0;
        for (int blow : BLOWS) {
            if (tick >= blow) struck++;
        }
        return struck / (float) BLOWS.length;
    }
}
