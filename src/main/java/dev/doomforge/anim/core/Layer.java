package dev.doomforge.anim.core;

/** Which share of the body a clip claims. */
public enum Layer {
    UPPER("upper"),
    ARMS("arms"),
    /** Legs and hips too, even while walking: dashes, jumps, landings. */
    FULL("full");

    /** Vanilla's walking amount (0 still, 1 sprinting) from which the legs only walk. */
    private static final float WALKING = 0.3f;

    private final String jsonName;

    Layer(String jsonName) { this.jsonName = jsonName; }

    public String jsonName() { return jsonName; }

    /** How much of a clip's leg and hip tracks to show at this walking amount. */
    public float legWeight(float walk) {
        return this == FULL ? 1f : Math.clamp(1f - walk / WALKING, 0f, 1f);
    }

    /** The layer with this file name, or null. */
    public static Layer byJsonName(String name) {
        for (Layer l : values()) {
            if (l.jsonName.equals(name)) return l;
        }
        return null;
    }
}
