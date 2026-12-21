package dev.doomforge.mobility.core;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class StaminaBarTest {
    @Test void hiddenWhenFull()      { assertFalse(StaminaBar.visible(true, false, 15f, 15f)); }
    @Test void shownWhenSpent()      { assertTrue(StaminaBar.visible(true, false, 12f, 15f)); }
    @Test void hiddenInBattleMode()  { assertFalse(StaminaBar.visible(true, true, 12f, 15f)); }
    @Test void hiddenWhenOptionOff() { assertFalse(StaminaBar.visible(false, false, 12f, 15f)); }
    @Test void hiddenWithoutPatch()  { assertFalse(StaminaBar.visible(true, false, 0f, 0f)); }

    // The bar sits just above the selected item name, which vanilla draws at max(hudHeight, 59).
    @Test void sitsAboveTheItemNameSlot()  { assertEquals(60, StaminaBar.bottomOffset(39)); }
    @Test void staysPutUpToTheItemName()   { assertEquals(60, StaminaBar.bottomOffset(59)); }
    @Test void risesWithTheVanillaRows()   { assertEquals(80, StaminaBar.bottomOffset(79)); }
}
