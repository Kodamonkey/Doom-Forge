package dev.doomforge.combat.core.sim;

import dev.doomforge.combat.core.WeaponKind;
import dev.doomforge.combat.core.twinblades.Form;
import java.util.List;
import java.util.Set;

/**
 * @param damage  of the item, before what each strike makes of it
 * @param doubled its other blade repeats each hit of the chain; {@code forms}, those of the twin blades branch that its owner knows
 */
public record Weapon(WeaponKind kind, double damage, boolean doubled, Set<Form> forms) {
    public static final Weapon STONE = new Weapon(WeaponKind.NORMAL, 5);
    public static final Weapon IRON = new Weapon(WeaponKind.NORMAL, 6);
    public static final Weapon DIAMOND = new Weapon(WeaponKind.NORMAL, 7);
    public static final Weapon DAGGERS = new Weapon(WeaponKind.LIGHT, 5);
    public static final Weapon GREATSWORD = new Weapon(WeaponKind.HEAVY, 9.5);

    public Weapon(WeaponKind kind, double damage) { this(kind, damage, false, Set.of()); }

    /** The daggers of whoever has learnt so many abilities of the twin blades branch, from 0 to 5. */
    public static Weapon twinBlades(int learnt) {
        List<Form> order = List.of(Form.WIND_BLADE, Form.STEEL_CROSS, Form.COUNTER_EDGE, Form.EDGE_STORM);
        return new Weapon(WeaponKind.LIGHT, 5, learnt > 0, Set.copyOf(order.subList(0, Math.max(0, learnt - 1))));
    }
}
