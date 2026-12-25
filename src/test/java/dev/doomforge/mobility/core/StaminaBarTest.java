package dev.doomforge.mobility.core;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class StaminaBarTest {
    @Test void hiddenWhenFull()      { assertFalse(StaminaBar.visible(true, 15f, 15f)); }
    @Test void shownWhenSpent()      { assertTrue(StaminaBar.visible(true, 12f, 15f)); }
    @Test void hiddenWhenOptionOff() { assertFalse(StaminaBar.visible(false, 12f, 15f)); }
    @Test void hiddenWithoutAMaximum() { assertFalse(StaminaBar.visible(true, 0f, 0f)); }

    // The bar sits just above the selected item name, which vanilla draws at max(hudHeight, 59).
    @Test void sitsAboveTheItemNameSlot()  { assertEquals(60, StaminaBar.bottomOffset(39)); }
    @Test void staysPutUpToTheItemName()   { assertEquals(60, StaminaBar.bottomOffset(59)); }
    @Test void risesWithTheVanillaRows()   { assertEquals(80, StaminaBar.bottomOffset(79)); }

    /** Vanilla writes the message from 5 to 13 pixels over the height it is told. */
    @Test void aMessageIsWrittenOverTheHighestBar() {
        assertEquals(59, StaminaBar.heightForMessage(59, 0), "nothing of ours shows: where it always was");
        int stamina = StaminaBar.bottomOffset(59) + 5;
        assertEquals(stamina + 2, StaminaBar.heightForMessage(59, stamina) + 5);
        assertEquals(100, StaminaBar.heightForMessage(100, stamina), "never lower than the rows ask for");
    }
}
