package dev.doomforge.combat.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class StrikesBegunTest {
    private final StrikesBegun begun = new StrikesBegun();

    @Test void theLastOneCounts() {
        assertEquals(ComboState.NO_PRESS, begun.last());
        begun.begins(3);
        begun.begins(5);
        assertEquals(5, begun.last());
    }
    @Test void oneThatWasRefusedDoesNot() {
        begun.begins(3);
        begun.begins(5);
        begun.refused(5);
        assertEquals(3, begun.last());
        begun.refused(3);
        assertEquals(ComboState.NO_PRESS, begun.last());
    }
    /** The news may come during the next one, and about a click that never became a strike. */
    @Test void anyOtherNewsChangesNothing() {
        begun.begins(3);
        begun.begins(5);
        begun.refused(4);
        begun.refused(3);
        assertEquals(5, begun.last());
        begun.refused(5);
        assertEquals(ComboState.NO_PRESS, begun.last());
    }
    @Test void theOldOnesAreForgotten() {
        for (int i = 1; i <= StrikesBegun.MOST + 1; i++) begun.begins(i);
        for (int i = StrikesBegun.MOST + 1; i > 1; i--) begun.refused(i);
        assertEquals(ComboState.NO_PRESS, begun.last());
    }
}
