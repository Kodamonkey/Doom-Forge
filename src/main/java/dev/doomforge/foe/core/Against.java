package dev.doomforge.foe.core;

/** Whom an attack is for: it is only made while they are like this. */
public enum Against {
    ANY, HIGH, BEHIND, GUARDING, STILL, CASTING;

    public boolean fits(Foe foe) {
        return switch (this) {
            case ANY -> true;
            case HIGH -> foe.high();
            case BEHIND -> foe.behind();
            case GUARDING -> foe.guarding();
            case STILL -> foe.stands();
            case CASTING -> foe.casting();
        };
    }
}
