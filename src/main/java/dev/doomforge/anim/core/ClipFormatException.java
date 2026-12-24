package dev.doomforge.anim.core;

/** A clip file that does not follow the format. The message names the field. */
public class ClipFormatException extends Exception {
    private static final long serialVersionUID = 1L;

    public ClipFormatException(String message) { super(message); }
}
