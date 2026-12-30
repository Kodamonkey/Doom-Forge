package dev.doomforge.foe.core;

/** What is drawn in the world while a blow warns, besides its light: how it comes says how to avoid it. Travels by its position: new ones go at the end. */
public enum BlowCue {
    PLAIN,
    /** Straight ahead: step aside. */
    THRUST,
    /** Along the floor: jump. */
    SWEEP_LOW,
    /** Level with the chest: roll or slide under it. */
    SWEEP_HIGH,
    /** All around. */
    RING,
    /** Nothing comes of it. */
    FEINT;

    /** A normal jump goes over whatever ends lower than this. */
    private static final double JUMPED = 1.25;

    public static BlowCue of(Blow blow) {
        BlowShape shape = blow.shape();
        if (blow.isFeint()) return FEINT;
        return switch (shape.kind()) {
            case LINE -> THRUST;
            case CONE -> shape.from() > 0 ? SWEEP_HIGH : shape.spread() >= 360 ? RING
                    : shape.height() != BlowShape.WHOLE_BODY && shape.height() < JUMPED ? SWEEP_LOW : PLAIN;
            case CONTACT, NONE -> PLAIN;
        };
    }
}
