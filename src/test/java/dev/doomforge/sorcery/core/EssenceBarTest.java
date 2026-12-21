package dev.doomforge.sorcery.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class EssenceBarTest {
    @Test void hiddenWhenFullAndIdle()   { assertFalse(EssenceBar.visible(true, 100f, 100f, 40)); }
    @Test void shownRightAfterCast()     { assertTrue(EssenceBar.visible(true, 100f, 100f, 39)); }
    @Test void shownWhileNotFull()       { assertTrue(EssenceBar.visible(true, 50f, 100f, 999)); }
    @Test void hiddenWhenOptionOff()     { assertFalse(EssenceBar.visible(false, 50f, 100f, 0)); }
    @Test void hiddenWithoutMax()        { assertFalse(EssenceBar.visible(true, 0f, 0f, 0)); }
    @Test void sitsAboveStaminaBar() {
        // 39 is vanilla's empty HUD height: the bars sit above the selected item name slot (59).
        assertEquals(67, EssenceBar.bottomOffset(true, 39));
        assertEquals(60, EssenceBar.bottomOffset(false, 39));
    }
    @Test void risesWithTheVanillaRows() {
        // Two heart rows and armor: vanilla rows reach 79 pixels up.
        assertEquals(87, EssenceBar.bottomOffset(true, 79));
        assertEquals(80, EssenceBar.bottomOffset(false, 79));
    }
}
