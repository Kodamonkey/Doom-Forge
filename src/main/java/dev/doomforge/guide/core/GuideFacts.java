package dev.doomforge.guide.core;

import dev.doomforge.progress.core.Ability;
import java.util.List;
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
 * @param quick     what the two quick keys cast now
 * @param chooses   the player says so at a forge
 */
public record GuideFacts(NextStep next, boolean hadForge, boolean overworld, boolean finished, int seals, int embers,
        Set<Ability> known, boolean tree, boolean combat, boolean guard, boolean warned, boolean newCore, boolean murk,
        boolean golden, Loss loss, List<Ability> quick, boolean chooses) {
    /** With the usual spells on the quick keys. */
    public GuideFacts(NextStep next, boolean hadForge, boolean overworld, boolean finished, int seals, int embers,
            Set<Ability> known, boolean tree, boolean combat, boolean guard, boolean warned, boolean newCore, boolean murk,
            boolean golden, Loss loss) {
        this(next, hadForge, overworld, finished, seals, embers, known, tree, combat, guard, warned, newCore, murk, golden,
                loss, List.of(Ability.BOLT, Ability.REPULSION), false);
    }

    public GuideFacts quick(List<Ability> spells, boolean chooses) {
        return new GuideFacts(next, hadForge, overworld, finished, seals, embers, known, tree, combat, guard, warned, newCore,
                murk, golden, loss, spells, chooses);
    }

    public GuideFacts {
        known = Set.copyOf(known);
        quick = List.copyOf(quick);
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
