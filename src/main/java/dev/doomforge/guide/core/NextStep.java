package dev.doomforge.guide.core;

import dev.doomforge.path.core.Road.Goal;
import java.util.Locale;

/** What the guide tells the player to do now: the goal of the road, as far as this world allows it. */
public enum NextStep {
    FORGE, GUARDIAN, DOOR, HEART, ECHO,
    /** The world was made without structures: there is nothing out there to look for. */
    NO_RUINS;

    /**
     * @param ruins the world was made with structures
     * @param murk  there is fog in it, and with it the hearts that it comes from
     */
    public static NextStep of(Goal goal, boolean ruins, boolean murk) {
        return switch (goal) {
            case FORGE -> ruins ? FORGE : NO_RUINS;
            case GUARDIAN -> ruins ? GUARDIAN : NO_RUINS;
            case DOOR -> DOOR;
            case HEART -> ruins && murk ? HEART : ECHO;
            case ECHO -> ECHO;
        };
    }

    public String id() { return name().toLowerCase(Locale.ROOT); }
}
