package dev.doomforge.sorcery;

import dev.doomforge.config.ServerConfig;
import dev.doomforge.sorcery.core.Spell;
import javax.annotation.Nullable;

/** What a spell being held leaves the other hand to do. The same on both sides. */
public final class SpellHands {
    private SpellHands() {
    }

    /** With the new core the sword strikes while a bolt charges, and the charge waits for it. */
    public static boolean leaveSwordFree(@Nullable Spell held) {
        return held == Spell.BOLT && ServerConfig.newCore();
    }
}
