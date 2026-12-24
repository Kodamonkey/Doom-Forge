package dev.doomforge.anim.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class EaseTest {
    @Test void endpointsFixed() { for (Ease e : Ease.values()) { assertEquals(0f, e.apply(0f), 1e-6); assertEquals(1f, e.apply(1f), 1e-6); } }
    @Test void curves() {
        assertEquals(0.3f, Ease.LINEAR.apply(0.3f), 1e-6);
        assertEquals(0.25f, Ease.EASE_IN.apply(0.5f), 1e-6);
        assertEquals(0.75f, Ease.EASE_OUT.apply(0.5f), 1e-6);
        assertEquals(0.125f, Ease.EASE_IN_OUT.apply(0.25f), 1e-6);
        assertEquals(0.875f, Ease.EASE_IN_OUT.apply(0.75f), 1e-6);
    }
    @Test void byName() { assertEquals(Ease.EASE_OUT, Ease.byName("ease_out")); assertNull(Ease.byName("bounce")); }
}
