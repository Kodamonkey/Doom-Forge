package dev.doomforge.bestiary.core;

/**
 * How the stalker chooses its moment: it goes around out of sight, comes when a back is turned and gives way to
 * whoever stares at it. One call to {@link #tick} per game tick while it is not striking.
 */
public final class Stalk {
    public enum Mood {
        /** Goes around, far. */
        CIRCLE,
        /** Comes to strike. */
        RUSH,
        /** Backs away. */
        RETREAT
    }

    /**
     * What it sees.
     *
     * @param distance to its prey
     * @param offLook  degrees between where the prey looks and where the stalker is: 0 is face to face
     * @param stared   somebody looks straight at it with nothing in between
     */
    public record Sight(double distance, double offLook, boolean stared) {}

    public static final double NEAR = 10;
    public static final double FAR = 16;
    /** Closer than this it no longer takes fright: the blow is already coming. */
    public static final double COMMITTED = 5;
    static final double BEHIND = 120;
    /** Not even a player with a wall at their back is left alone for ever. */
    static final double BESIDE = 45;
    static final int PATIENT = 160;
    static final int BOLD = 440;
    static final int GLANCE = 6;
    static final int CORNERED = 14;
    static final int REST = 50;
    private static final int BACK_TURNED = 8;
    private static final double HAND_TO_HAND = 3.5;
    private static final int LONGEST_RUSH = 110;
    private static final int LONGEST_RETREAT = 60;

    private Mood mood = Mood.CIRCLE;
    private int inMood;
    private int stared;
    private int backTurned;
    private int waited;
    private int rest;
    private int close;
    private boolean bold;

    public Mood mood() { return mood; }

    /** It no longer takes fright. */
    public boolean bold() { return bold; }

    /** Its blow is over, whatever came of it. */
    public void struck() {
        rest = REST;
        waited = 0;
        become(Mood.RETREAT);
    }

    /** How far from the prey's look it has to be to dare: less, the longer it has waited. */
    public double daresFrom() {
        double impatience = Math.clamp((waited - PATIENT) / (double) (BOLD - PATIENT), 0, 1);
        return BEHIND + (BESIDE - BEHIND) * impatience;
    }

    public Mood tick(Sight sight) {
        inMood++;
        stared = sight.stared() ? stared + 1 : Math.max(0, stared - 2);
        backTurned = sight.offLook() >= daresFrom() ? backTurned + 1 : 0;
        close = sight.distance() < HAND_TO_HAND ? close + 1 : 0;
        if (rest > 0) rest--;
        if (mood != Mood.RUSH) waited++;
        switch (mood) {
            case CIRCLE -> {
                if (close >= CORNERED || waited >= BOLD) {
                    dare(true);
                } else if (stared >= GLANCE && sight.distance() < FAR) {
                    become(Mood.RETREAT);
                } else if (rest == 0 && backTurned >= BACK_TURNED) {
                    dare(false);
                }
            }
            case RUSH -> {
                if (!bold && stared >= GLANCE && sight.distance() > COMMITTED || inMood > LONGEST_RUSH) {
                    rest = REST;
                    become(Mood.RETREAT);
                }
            }
            case RETREAT -> {
                if (close >= CORNERED) {
                    dare(true);
                } else if (sight.distance() >= FAR - 2 || stared == 0 && sight.distance() >= NEAR
                        || inMood > LONGEST_RETREAT) {
                    become(Mood.CIRCLE);
                }
            }
        }
        return mood;
    }

    private void dare(boolean noMatterWhat) {
        become(Mood.RUSH);
        bold = noMatterWhat;
    }

    private void become(Mood next) {
        mood = next;
        inMood = 0;
        close = 0;
        backTurned = 0;
        bold = false;
    }
}
