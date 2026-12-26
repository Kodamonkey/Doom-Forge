package dev.doomforge.guide.core;

import java.util.List;

/** One thing after another down the page of a chapter. An {@code id} is the end of a name in the language files. */
public sealed interface Piece {
    record Heading(String id) implements Piece {
    }

    /** The sentence that matters most in the page. */
    record Lead(String id, List<Arg> args) implements Piece {
    }

    record Text(String id, List<Arg> args) implements Piece {
    }

    /**
     * What a key does.
     *
     * @param name   the whole name in the language files, for most are those of the abilities
     * @param how    the same, for the line under it
     * @param keys   all at once; the first ones are held
     * @param learnt whether the player can do it already
     */
    record Control(String name, String how, List<String> keys, boolean learnt) implements Piece {
    }

    /** Something seen in the world or on the screen, drawn as it looks there. */
    record Cue(Sign sign, String id, List<Arg> args) implements Piece {
    }

    /**
     * An item of this mod.
     *
     * @param item    its identifier, without the mod's
     * @param recipes those shown under it, by identifier
     */
    record Thing(String item, String id, List<Arg> args, List<String> recipes) implements Piece {
    }

    enum Sign { PLAIN, STRONG, UNSTOPPABLE, MAGIC, BOW, ARC, STAMINA, ESSENCE, STREAK, TOMBSTONE, RIVAL, EMBERS }
}
