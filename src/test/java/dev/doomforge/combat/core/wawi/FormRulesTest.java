package dev.doomforge.combat.core.wawi;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.combat.core.ComboFlag;
import dev.doomforge.combat.core.ComboState;
import dev.doomforge.combat.core.ComboTuning;
import dev.doomforge.combat.core.CriticalTuning;
import java.util.EnumSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class FormRulesTest {
    private static final long T = 1000;
    private static final ComboTuning TUNING = ComboTuning.defaults();
    private static final Set<ComboFlag> FREE = EnumSet.noneOf(ComboFlag.class);

    private final FormRun form = new FormRun();
    private final ComboState combo = new ComboState();

    private boolean waits(Set<ComboFlag> flags, long now) {
        return FormRules.waits(form, combo, flags, now);
    }

    @Test
    void aFormWaitsForTheHandsAndTheFeet() {
        assertFalse(waits(FREE, T));
        assertTrue(waits(EnumSet.of(ComboFlag.DASHING), T));
        combo.interrupt(T, 3);
        assertTrue(waits(FREE, T + 2));
        assertFalse(waits(FREE, T + 3));
        combo.press(T + 3, 1, FREE, TUNING, true);
        assertTrue(waits(FREE, T + 3), "for a hit in progress");
        combo.cancel();
        form.start(T + 4, Form.STEEL_CROSS, 2);
        assertTrue(waits(FREE, T + 4), "and for another form");
    }

    /** The server moves the forms before the combo: with a press kept, both would come out on the tick the wait ends. */
    @Test
    void neverAFormAndAHitAtOnce() {
        combo.interrupt(T, 3);
        combo.press(T + 1, 1, FREE, TUNING, true);
        both(T + 1);
    }

    @Test
    void norAFormAndACritical() {
        combo.interrupt(T, 3);
        combo.requestCritical(CriticalTuning.defaults().hit(), 1);
        both(T + 1);
    }

    /** Ticks of the server with a form asked for and something else kept by the combo. */
    private void both(long from) {
        for (long now = from; now < from + 40; now++) {
            if (!waits(FREE, now)) {
                form.start(now, Form.STEEL_CROSS, 2);
            }
            form.tick(now);
            combo.tick(now, FREE, TUNING, true);
            assertFalse(form.active() && combo.active(), "tick " + (now - from));
        }
        assertTrue(form.form() != null, "the form comes once the hit is over");
    }

    @Test
    void someStatesStopAForm() {
        assertFalse(FormRules.stops(FREE, true));
        assertFalse(FormRules.stops(EnumSet.of(ComboFlag.DASHING), true), "the dash cuts it by itself");
        for (ComboFlag flag : EnumSet.complementOf(EnumSet.of(ComboFlag.DASHING))) {
            assertTrue(FormRules.stops(EnumSet.of(flag), true), flag.name());
        }
    }

    @Test
    void thereAreNoFormsWithTheCombatOff() {
        assertTrue(FormRules.stops(FREE, false));
    }
}
