package dev.doomforge.combat.core.twinblades;

import dev.doomforge.progress.core.Ability;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

/**
 * The strikes that a light weapon gives from behind the guard. They travel by their position: new ones go at the end.
 * Which one comes out is up to {@link FormChoice}; its numbers are in {@link FormSpec}.
 */
public enum Form {
    /** A cut of air that flies. */
    WIND_BLADE(Ability.WIND_BLADE),
    /** Both blades, crossed. */
    STEEL_CROSS(Ability.STEEL_CROSS),
    /** Through the enemy, and a cut on its back. */
    COUNTER_EDGE(Ability.COUNTER_EDGE),
    /** Nine quick cuts and a last one. */
    EDGE_STORM(Ability.EDGE_STORM);

    private final Ability ability;

    Form(Ability ability) { this.ability = ability; }

    /** What has to be learnt for it. */
    public Ability ability() { return ability; }

    public static Optional<Form> of(Ability ability) {
        for (Form form : values()) {
            if (form.ability == ability) return Optional.of(form);
        }
        return Optional.empty();
    }

    /** The ones of somebody who knows these abilities. */
    public static Set<Form> known(Predicate<Ability> knows) {
        Set<Form> known = EnumSet.noneOf(Form.class);
        for (Form form : values()) {
            if (knows.test(form.ability)) known.add(form);
        }
        return known;
    }
}
