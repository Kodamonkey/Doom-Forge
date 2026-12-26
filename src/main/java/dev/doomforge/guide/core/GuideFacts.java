package dev.doomforge.guide.core;

import dev.doomforge.progress.core.Ability;
import java.util.Set;

/**
 * What the guide has to know of a player and of their world to say only what is true and of use to them.
 *
 * @param hadForge  they have lit a forge at some time
 * @param overworld the guide ember works where they are
 * @param finished  they have beaten the last smith
 * @param known     what they can do, whether they learnt it or the tree is off
 * @param tree      abilities are bought with embers in this world
 * @param newCore   the new core of movement and combat is on
 * @param combat    the weapons of this mod are its own: chains, critical, plunge and all the rest
 * @param guard     besides, the use button guards and parries
 * @param warned    besides, Minecraft's own monsters warn before they strike
 * @param golden    the fog of this world harms nobody any more
 */
public record GuideFacts(NextStep next, boolean hadForge, boolean overworld, boolean finished, int seals, int embers,
        Set<Ability> known, boolean tree, boolean combat, boolean guard, boolean warned, boolean newCore, boolean murk,
        boolean golden, Loss loss) {
    public GuideFacts {
        known = Set.copyOf(known);
        guard &= combat;
        warned &= combat;
    }

    /** What becomes of the things and the experience of whoever dies. */
    public enum Loss {
        TOMBSTONE,
        /** They fall to the ground, as in Minecraft. */
        DROPPED,
        NOTHING;

        /**
         * @param keeps  the world's rule that nothing is lost
         * @param graves this mod makes tombstones
         */
        public static Loss of(boolean keeps, boolean graves, boolean hardcore) {
            return hardcore ? DROPPED : keeps ? NOTHING : graves ? TOMBSTONE : DROPPED;
        }
    }
}
