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
        assertEquals(62, EssenceBar.bottomOffset(true));
        assertEquals(55, EssenceBar.bottomOffset(false));
    }
}
