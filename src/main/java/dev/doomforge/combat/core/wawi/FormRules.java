package dev.doomforge.combat.core.wawi;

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
     * The hands or the feet are still busy with something else: a form asked for now has to wait for it. So it does for
     * what the combo only keeps, or both would come out on the same tick.
     */
    public static boolean waits(FormRun form, ComboState combo, Set<ComboFlag> flags, long now) {
        return form.active() || combo.active() || combo.asked() || combo.owes(now)
                || flags.contains(ComboFlag.DASHING);
    }
}
