package dev.doomforge.combat.core.twinblades;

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

    /** The client holds every spell back until the blow: one held that is heard of before it only came early. */
    @Test
    void aCrossingLandsBeforeTheSpellThatIsHeld() {
        Set<ComboFlag> holding = EnumSet.of(ComboFlag.HOLDING_SPELL);
        form.start(T, Form.COUNTER_EDGE, 1);
        assertTrue(FormRules.landsFirst(form, holding, true, T));
        assertTrue(FormRules.landsFirst(form, EnumSet.of(ComboFlag.HOLDING_SPELL, ComboFlag.DASHING), true, T + 4));
        assertFalse(FormRules.landsFirst(form, holding, true, T + 5), "the blow has come");
        assertFalse(FormRules.landsFirst(form, holding, false, T), "with the combat off");
        for (ComboFlag flag : EnumSet.of(ComboFlag.NO_WEAPON, ComboFlag.BAD_STATE, ComboFlag.USING_ITEM, ComboFlag.LOCKED)) {
            assertFalse(FormRules.landsFirst(form, EnumSet.of(flag), true, T), flag.name());
            assertFalse(FormRules.landsFirst(form, EnumSet.of(flag, ComboFlag.HOLDING_SPELL), true, T), flag + " besides");
        }
        form.start(T, Form.EDGE_STORM, 2);
        assertFalse(FormRules.landsFirst(form, holding, true, T), "the others go through nobody");
    }
}
