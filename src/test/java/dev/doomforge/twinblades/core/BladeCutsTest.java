package dev.doomforge.twinblades.core;

import static org.junit.jupiter.api.Assertions.*;

import dev.doomforge.anim.core.Clip;
import dev.doomforge.anim.core.ClipPlayback;
import dev.doomforge.anim.core.Layer;
import dev.doomforge.combat.core.SilentStrike;
import dev.doomforge.combat.core.WeaponKind;
import java.util.Locale;
import java.util.Map;
import org.junit.jupiter.api.Test;

class BladeCutsTest {
    @Test void aBladeShinesOnlyWhileItCuts() {
        assertEquals(0f, BladeCuts.strength("wind_blade", false, 1));
        assertEquals(1f, BladeCuts.strength("wind_blade", false, 5));
        assertEquals(1f, BladeCuts.strength("wind_blade", true, 4.4f));
        assertEquals(0f, BladeCuts.strength("wind_blade", true, 9));
        assertEquals(0f, BladeCuts.strength("sword_slash_1", false, 3));
    }
    @Test void aBlowOfAnyWeaponShinesAsItLandsAndSoonStops() {
        assertTrue(BladeCuts.isPlain("sword_slash_1") && !BladeCuts.known("sword_slash_1"));
        assertFalse(BladeCuts.isPlain("sword_bounce") || BladeCuts.isPlain("wind_blade"));
        assertEquals(0f, BladeCuts.plain("sword_slash_1", 1));
        assertEquals(1f, BladeCuts.plain("sword_slash_1", 3));
        assertEquals(0f, BladeCuts.plain("sword_slash_1", 5));
        assertEquals(1f, BladeCuts.plain("sword_slash_3", 5));
        assertEquals(1f, BladeCuts.plain("sword_critical", 6));
        assertEquals(0f, BladeCuts.plain("sword_bounce", 1));
    }
    @Test void theBlowsOfTheAirAndOfASlideShineAroundTheirContactToo() {
        Map<String, Integer> contacts = Map.of("launch", 4, "air_slash_1", 3, "air_slash_2", 3, "slam", 4, "slide_hit", 2, "wall_hit", 3,
                "sword_cut_1", 3, "sword_cut_2", 3, "sword_cut_3", 5, "sword_answer", 2);
        contacts.forEach((clip, contact) -> {
            assertTrue(BladeCuts.isPlain(clip), clip);
            assertEquals(1f, BladeCuts.plain(clip, contact), clip);
            assertEquals(0f, BladeCuts.plain(clip, contact - 1.5f), clip + " as the blade goes back");
            assertEquals(0f, BladeCuts.plain(clip, contact + 3.2f), clip + " once it has passed");
        });
    }
    @Test void aBlowCutShortLeavesNoTrailBehind() {
        Clip clip = new Clip(8, 3, Layer.UPPER, false, Map.of(), Map.of());
        ClipPlayback blow = new ClipPlayback(clip, 100, 3, 8, null);
        assertEquals(1f, BladeCuts.plain("sword_slash_1", blow, 103.5, 0));
        assertEquals(1f, BladeCuts.plain("sword_slash_1", blow, 104.5, 1));
        assertEquals(1f, BladeCuts.plain("sword_slash_1", blow, 105, 1.5), "it goes on fading after the cut");
        blow.stop(103.5);
        assertEquals(0f, BladeCuts.plain("sword_slash_1", blow, 103.5, 0));
        assertEquals(0f, BladeCuts.plain("sword_slash_1", blow, 105, 0));
        assertEquals(0f, BladeCuts.plain("sword_slash_1", blow, 105, 2));
    }
    @Test void everyStrikeOfTheSwordLeavesItsTrail() {
        for (SilentStrike.Way way : SilentStrike.Way.values()) {
            String clip = "silent_" + way.name().toLowerCase(Locale.ROOT);
            assertEquals(1f, BladeCuts.plain(clip, 4), clip);
            assertEquals(0f, BladeCuts.plain(clip, 7), clip);
        }
    }
    /** Like the daggers when another weapon takes their place in the middle of a form. */
    @Test void twoBladesCutShortLeaveNoTrailBehindEither() {
        Clip clip = new Clip(14, 5, Layer.UPPER, false, Map.of(), Map.of());
        ClipPlayback blow = new ClipPlayback(clip, 100, 5, 14, null);
        assertEquals(1f, BladeCuts.strength("wind_blade", blow, false, 105, 0));
        blow.stop(105);
        assertEquals(0f, BladeCuts.strength("wind_blade", blow, false, 105, 0));
        assertEquals(0f, BladeCuts.strength("wind_blade", blow, false, 106, 1));
    }
    @Test void onlyAWeaponLeavesATrail() {
        for (WeaponKind kind : WeaponKind.values()) {
            assertTrue(BladeCuts.leaves("sword_slash_1", true, kind), "a blow with a weapon: " + kind);
            assertFalse(BladeCuts.leaves("sword_slash_1", false, kind), "the same with empty hands");
            assertFalse(BladeCuts.leaves("wind_blade", false, kind));
            assertFalse(BladeCuts.leaves("sword_bounce", true, kind), "this one has none");
        }
        assertTrue(BladeCuts.leaves("wind_blade", true, WeaponKind.LIGHT));
        assertFalse(BladeCuts.leaves("wind_blade", true, WeaponKind.NORMAL), "the violet light is of two blades");
        assertFalse(BladeCuts.leaves("twin_slash_1", true, WeaponKind.HEAVY));
    }
    @Test void itLightsUpAndGoesOutLittleByLittle() {
        float before = 0;
        for (float t = 3.5f; t <= 5; t += 0.05f) {
            float now = BladeCuts.strength("wind_blade", false, t);
            assertTrue(now >= before && now - before < 0.25f, "at " + t);
            before = now;
        }
        assertEquals(1f, before);
    }
    @Test void theStormCutsNineTimesWithOneHandAfterTheOtherAndOnceWithBoth() {
        for (int i = 0; i < 9; i++) {
            int tick = 4 + 3 * i;
            assertEquals(1f, BladeCuts.strength("blade_storm", i % 2 == 1, tick), "cut " + i);
            assertEquals(0f, BladeCuts.strength("blade_storm", i % 2 == 0, tick), "the other hand in cut " + i);
        }
        assertEquals(1f, BladeCuts.strength("blade_storm", false, 32));
        assertEquals(1f, BladeCuts.strength("blade_storm", true, 32));
    }
}
