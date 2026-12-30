package dev.doomforge.saga.core;

import dev.doomforge.progress.core.Ability;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Eight moves that join two things already known, each learnt by cutting its knot. For ever, but one sleeps while what it
 * joins is missing. They are not in the tree and cost nothing. Saved by name: new ones go at the end.
 */
public enum Node {
    /** "Repique": a parry in the air throws them up again. */
    REBOUND(4, Set.of(Ability.DOUBLE_JUMP), Set.of()),
    /** "Caída doble": a silent death from above takes another with it. */
    TWIN_FALL(4, Set.of(), Set.of(Gift.SILENT_STRIKE)),
    /** "Reguero largo": five silent deaths in a row instead of three. */
    LONG_TRAIL(4, Set.of(), Set.of(Gift.SILENT_STRIKE)),
    /** "Filo que devuelve": the third blow sends arrows back. */
    RETURNING_EDGE(4, Set.of(Ability.AEGIS), Set.of()),
    /** "Quiebre encendido": a repulsion comes out of the break. */
    BURNING_BREAK(4, Set.of(Ability.REPULSION), Set.of(Gift.BREAK)),
    /** "Vuelo rasante": diving while gliding, and up again. */
    SKIMMING_FLIGHT(4, Set.of(Ability.ASH_GLIDE), Set.of()),
    /** "Retroceso": a repulsion against a wall throws them back. */
    RECOIL(4, Set.of(Ability.REPULSION), Set.of()),
    /** "Paso hueco": no noise from a dash or a fall. */
    HOLLOW_STEP(6, Set.of(), Set.of(Gift.SILENT_STRIKE));

    private final int delivery;
    private final Set<Ability> abilities;
    private final Set<Gift> gifts;

    Node(int delivery, Set<Ability> abilities, Set<Gift> gifts) {
        this.delivery = delivery;
        this.abilities = abilities;
        this.gifts = gifts;
    }

    public int delivery() { return delivery; }

    /** What of the tree it needs to be awake. */
    public Set<Ability> abilities() { return abilities; }

    /** What of the saga it needs to be awake. */
    public Set<Gift> gifts() { return gifts; }

    /** Whether somebody who has learnt it can do it now. */
    public boolean awake(Predicate<Ability> knows, Predicate<Gift> has) {
        return abilities.stream().allMatch(knows) && gifts.stream().allMatch(has);
    }

    public static Set<Node> allBuilt() {
        Set<Node> built = EnumSet.noneOf(Node.class);
        for (Node node : values()) {
            if (node.delivery <= Delivery.NOW) built.add(node);
        }
        return Collections.unmodifiableSet(built);
    }
}
