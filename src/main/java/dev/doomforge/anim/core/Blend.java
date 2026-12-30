package dev.doomforge.anim.core;

/** How long a body takes to go from what it was doing to something else, in ticks. */
public enum Blend {
    STRIKE(2),
    /** With daggers. */
    LIGHT_STRIKE(1.5f),
    /** The guard, a parry, a spell. */
    DEFENSE(1.5f),
    /** A dash, a roll, any jump. */
    LEAP(1.5f),
    /** Between two ways of holding the feet: a wall, a ledge, a slide, a glide. */
    STANCE(4),
    /** Hit, or thrown back. */
    REACTION(1),
    /** Back to nothing. */
    REST(6),
    /** The same when something cuts it: what does not happen is not to be seen. */
    CUT(3);

    /** It is over this long before the contact, which shows the pose as it was drawn. */
    static final float BEFORE_CONTACT = 0.5f;

    private final float ticks;

    Blend(float ticks) { this.ticks = ticks; }

    public float ticks() { return ticks; }

    /** The same for this clip, which may ask for a time of its own. */
    public float ticks(Clip clip) {
        return clip.blendTicks() == ClipPlayback.FADE_IN_TICKS ? ticks : clip.blendTicks();
    }
}
