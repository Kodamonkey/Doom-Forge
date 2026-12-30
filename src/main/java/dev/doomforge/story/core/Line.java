package dev.doomforge.story.core;

/**
 * Something said, without a window: the player goes on walking.
 *
 * @param speaker who says it, by a name that is never shown ({@code zarza}); what is shown is the text
 *                {@code saga.doomforge.who.<speaker>}
 * @param key     of its words
 */
public record Line(String speaker, String key) {
    /** As many letters as a line may have, in every language: two rows. */
    public static final int LETTERS = 60;
    /** As many words as anybody listens to while they fight. */
    public static final int WORDS_IN_A_FIGHT = 6;
    /** As many lines as may follow one another before something else happens. */
    public static final int IN_A_ROW = 3;

    private static final int LEAST_TICKS = 30;

    public Line {
        if (speaker.isBlank() || key.isBlank()) {
            throw new IllegalArgumentException("somebody has to say something: " + speaker + " " + key);
        }
    }

    /** How long a line of so many letters is there to be read. */
    public static int ticks(int letters) {
        return LEAST_TICKS + letters;
    }
}
