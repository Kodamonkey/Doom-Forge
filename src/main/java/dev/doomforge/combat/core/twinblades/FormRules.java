package dev.doomforge.combat.core.twinblades;

import dev.doomforge.combat.core.ComboFlag;
import dev.doomforge.combat.core.ComboState;
import java.util.EnumSet;
import java.util.Set;

/** What keeps a form from beginning, or from going on. */
public final class FormRules {
    private static final Set<ComboFlag> STOPS = EnumSet.of(ComboFlag.NO_WEAPON, ComboFlag.BAD_STATE, ComboFlag.USING_ITEM,
            ComboFlag.HOLDING_SPELL, ComboFlag.LOCKED);

    private FormRules() {}

    /**
     * There is no form now, and the one in progress ends.
     *
     * @param combat the combat of the mod is on
     */
    public static boolean stops(Set<ComboFlag> flags, boolean combat) {
        return !combat || flags.stream().anyMatch(STOPS::contains);
    }

    /**
     * For the server, about a form that {@link #stops}: whether its blow lands all the same. The player's own side lets no
     * spell begin before the blow of a crossing, so one held that is heard of during it came after that.
     */
    public static boolean landsFirst(FormRun form, Set<ComboFlag> flags, boolean combat, long now) {
        if (!flags.contains(ComboFlag.HOLDING_SPELL) || !form.crosses(now)) return false;
        Set<ComboFlag> others = EnumSet.copyOf(flags);
        others.remove(ComboFlag.HOLDING_SPELL);
        return !stops(others, combat);
    }

    /**
     * The hands or the feet are still busy with something else: a form asked for now has to wait for it. So it does for
     * what the combo only keeps, or both would come out on the same tick.
     */
    public static boolean waits(FormRun form, ComboState combo, Set<ComboFlag> flags, long now) {
        return form.active() || combo.active() || combo.asked() || combo.owes(now)
                || flags.contains(ComboFlag.DASHING);
    }
}
