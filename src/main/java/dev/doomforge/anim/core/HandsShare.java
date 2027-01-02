package dev.doomforge.anim.core;

import dev.doomforge.mobility.core.Stance;

/** What the hands get to move of a body, by what its feet are doing. The feet keep the rest. */
public enum HandsShare {
    /** Standing, walking, or in the air after any jump. */
    GROUND(1, true, true),
    DASH(1, false, true),
    SLIDE(0.7f, false, false),
    WALL(0.6f, false, false),
    /** One hand holds on: a ledge, what is climbed or jumped over, the chain. */
    LEDGE(0.7f, false, false),
    GLIDE(0.5f, false, false),
    /** Curled up at first, with the hands inside: {@link #opens}. */
    ROLL(1, true, true),
    /** Sitting, swimming, asleep: Minecraft has the legs, and no clip moves them. */
    CARRIED(1, true, false);

    /** Ticks into a roll until the arms come out of it: for the guard, for a strike and for a spell. */
    private static final float GUARD_OPENS = 2;
    private static final float STRIKE_OPENS = 3;
    private static final float SPELL_OPENS = 7;

    private final float torso;
    private final boolean freeArm;
    private final boolean legs;

    HandsShare(float torso, boolean freeArm, boolean legs) {
        this.torso = torso;
        this.freeArm = freeArm;
        this.legs = legs;
    }

    public static HandsShare of(Stance stance) {
        return switch (stance) {
            case NONE, PLUNGE, PLUNGE_LANDING -> GROUND;
            case GLIDE -> GLIDE;
            case LEDGE, CLIMB_UP, VAULT, CHAIN -> LEDGE;
            case SLIDE -> SLIDE;
            case ROLL -> ROLL;
            case WALL_LEFT, WALL_RIGHT -> WALL;
        };
    }

    /** How much of the torso follows them, 0 to 1. */
    public float torso() { return torso; }

    /** The arm without the weapon goes with them, and not with the feet. */
    public boolean freeArm() { return freeArm; }

    /** That arm holds on to something, and its hand stays there whatever the torso does. */
    boolean holds() { return this == SLIDE || this == WALL || this == LEDGE; }

    /** A strike of the whole body may take the legs too, and any other while they stand still. */
    public boolean legs() { return legs; }

    /**
     * Whether what the hands do shows yet.
     *
     * @param into ticks since what the feet do began
     * @param does what the hands do. The guard shows as soon as it may stop a blow
     */
    boolean opens(float into, Clip does) {
        return this != ROLL || into >= (does.contactTick() >= 0 ? STRIKE_OPENS : does.gesture() ? SPELL_OPENS : GUARD_OPENS);
    }
}
