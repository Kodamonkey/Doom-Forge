package dev.doomforge.anim.core;

/** Which share of the body a clip claims. For now it is only validated. */
public enum Layer {
    UPPER("upper"),
    ARMS("arms");

    private final String jsonName;

    Layer(String jsonName) { this.jsonName = jsonName; }

    public String jsonName() { return jsonName; }

    /** The layer with this file name, or null. */
    public static Layer byJsonName(String name) {
        for (Layer l : values()) {
            if (l.jsonName.equals(name)) return l;
        }
        return null;
    }
}
