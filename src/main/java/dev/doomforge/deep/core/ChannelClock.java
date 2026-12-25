package dev.doomforge.deep.core;

import java.util.random.RandomGenerator;

/** When each third of the hall burns: it warns, burns and rests, and the next one is always another. */
public final class ChannelClock {
    public static final int WARN = 40;
    public static final int BURN = 60;
    public static final int REST = 70;
    private static final int FIRST = 50;

    public enum Stage { COLD, REST, WARN, BURN }

    private Stage stage = Stage.COLD;
    private int left;
    private int third = -1;

    /** The metal begins to run. */
    public void light() {
        if (stage == Stage.COLD) {
            stage = Stage.REST;
            left = FIRST;
        }
    }

    public void cool() { stage = Stage.COLD; }

    /**
     * @param mayWarn nothing that is already on its way would land when this one catches fire
     * @return true on the ticks on which the stage has changed
     */
    public boolean tick(boolean mayWarn, RandomGenerator dice) {
        if (stage == Stage.COLD) return false;
        if (left > 0) left--;
        if (left > 0) return false;
        switch (stage) {
            case REST -> {
                if (!mayWarn) return false;
                third = third < 0 ? dice.nextInt(HallPlan.THIRDS) : (third + 1 + dice.nextInt(HallPlan.THIRDS - 1)) % HallPlan.THIRDS;
                stage = Stage.WARN;
                left = WARN;
            }
            case WARN -> {
                stage = Stage.BURN;
                left = BURN;
            }
            case BURN -> {
                stage = Stage.REST;
                left = REST;
            }
            case COLD -> { }
        }
        return true;
    }

    public Stage stage() { return stage; }

    /** The one that warns or burns, or the last that did. */
    public int third() { return third; }

    /** Ticks until the third that is warning catches fire, or -1 if none is. */
    public int untilFire() { return stage == Stage.WARN ? left : -1; }
}
