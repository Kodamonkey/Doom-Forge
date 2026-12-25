package dev.doomforge.deep.core;

/**
 * Where the fight stands: asleep, waking, fighting, between two phases or falling. He cannot be hurt nor hurt
 * anybody while he changes, and no blow, however hard, takes him past a change or past the Judgement.
 */
public final class VhalStages {
    public enum Stage { ASLEEP, WAKING, FIGHTING, CHANGING, FALLING }

    /** What has just happened. */
    public enum Event {
        NONE,
        /** The fight begins. */
        FIGHT,
        /** He leaves what he was doing: a change begins. */
        CHANGE,
        /** The change is over: {@link #phase()} is the new one from here on. */
        CHANGED
    }

    public static final int WAKING = 44;
    /** Back to the anvil in one leap, three blows on it, and the metal runs. */
    public static final int LIGHTING = 64;
    /** The hammer falls and the blade comes out of the anvil. */
    public static final int DRAWING = 70;
    /** Share of his health at which he raises the blade for the Judgement. */
    public static final double JUDGEMENT = 0.1;

    private Stage stage = Stage.ASLEEP;
    private VhalPhase phase = VhalPhase.HAMMER;
    private int tick;
    private boolean judged;

    public Stage stage() { return stage; }

    public VhalPhase phase() { return phase; }

    /** Ticks since the stage began. */
    public int elapsed() { return tick; }

    public int length() {
        return switch (stage) {
            case WAKING -> WAKING;
            case CHANGING -> phase == VhalPhase.HAMMER ? LIGHTING : DRAWING;
            default -> 0;
        };
    }

    public void wake() {
        if (stage == Stage.ASLEEP) go(Stage.WAKING);
    }

    /** Everything as before the first blow. */
    public void reset() {
        phase = VhalPhase.HAMMER;
        judged = false;
        go(Stage.ASLEEP);
    }

    public boolean hurtable() { return stage == Stage.FIGHTING; }

    /** The Judgement has begun: from now on he can fall. */
    public void judge() { judged = true; }

    public boolean judgementDue(double share) {
        return stage == Stage.FIGHTING && phase == VhalPhase.LAST_BLADE && !judged && share <= JUDGEMENT + 1e-6;
    }

    /** Share of his health that nothing takes him below for now. */
    public double floor() {
        if (stage == Stage.FALLING) return 0;
        if (phase != VhalPhase.LAST_BLADE) return phase.until();
        return judged ? 0 : JUDGEMENT;
    }

    public void fall() { go(Stage.FALLING); }

    /** Once per tick. {@code share} is what is left of his health, from 0 to 1. */
    public Event tick(double share) {
        tick++;
        switch (stage) {
            case WAKING -> {
                if (tick >= WAKING) {
                    go(Stage.FIGHTING);
                    return Event.FIGHT;
                }
            }
            case FIGHTING -> {
                if (phase != VhalPhase.LAST_BLADE && share <= phase.until() + 1e-6) {
                    go(Stage.CHANGING);
                    return Event.CHANGE;
                }
            }
            case CHANGING -> {
                if (tick >= length()) {
                    phase = VhalPhase.values()[phase.ordinal() + 1];
                    go(Stage.FIGHTING);
                    return Event.CHANGED;
                }
            }
            case ASLEEP, FALLING -> { }
        }
        return Event.NONE;
    }

    private void go(Stage next) {
        stage = next;
        tick = 0;
    }
}
