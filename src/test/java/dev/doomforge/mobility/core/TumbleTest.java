package dev.doomforge.mobility.core;

import static org.junit.jupiter.api.Assertions.*;

import dev.doomforge.mobility.core.Tumble.Kind;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class TumbleTest {
    /** Measure 16. */
    @ParameterizedTest
    @CsvSource({"0,PERFECT", "2,PERFECT", "3,ROLLED", "5,ROLLED", "6,NONE", "40,NONE"})
    void whenTheKeyCameSaysWhatItGives(int ago, Kind kind) {
        Tumble tumble = new Tumble();
        assertTrue(tumble.press(100));
        assertEquals(kind, tumble.at(100 + ago));
    }
    @Test void withoutAPressThereIsNone() { assertEquals(Kind.NONE, new Tumble().at(0)); }

    @Test void onlyTheFirstPressOfEveryTwelveTicksCounts() {
        Tumble tumble = new Tumble();
        tumble.press(100);
        for (int now = 101; now < 112; now++) assertFalse(tumble.press(now));
        assertEquals(Kind.NONE, tumble.at(111), "hammering the key is worth nothing");
        assertTrue(tumble.press(112));
        assertEquals(Kind.PERFECT, tumble.at(112));
    }
    @Test void onePressIsOneRoll() {
        Tumble tumble = new Tumble();
        tumble.press(100);
        tumble.used();
        assertEquals(Kind.NONE, tumble.at(101));
        assertFalse(tumble.press(105), "and the wait goes on");
    }

    /** The server hears on each tick how long ago the press was, by the player's own count. */
    @Test void theServerCountsFromWhatItIsTold() {
        Tumble tumble = new Tumble();
        assertTrue(tumble.told(200, 0, 2));
        assertTrue(tumble.told(201, 1, 2));
        assertTrue(tumble.told(201, 2, 2), "two messages in one tick");
        assertEquals(Kind.PERFECT, tumble.at(201));
        assertTrue(tumble.told(204, 4, 2));
        assertEquals(Kind.ROLLED, tumble.at(204));
    }
    /** The connection stops for a while with the press on its way: it is still the same press. */
    @Test void aPressTellsTheSameThroughAHaltOfTheConnection() {
        Tumble tumble = new Tumble();
        assertTrue(tumble.told(200, 0, 2));
        for (int ago = 1; ago <= 4; ago++) assertTrue(tumble.told(207, ago, 2));
        assertEquals(Kind.ROLLED, tumble.at(207));
        tumble.used();
        assertTrue(tumble.told(212, 5, 2));
        assertEquals(Kind.NONE, tumble.at(212), "and it has given its roll");
    }
    /** Somebody who lies and says at every tick that the key goes down now. */
    @Test void sayingZeroAllTheTimeIsMashing() {
        Tumble tumble = new Tumble();
        assertTrue(tumble.told(200, 0, 2));
        for (int now = 201; now < 210; now++) assertFalse(tumble.told(now, 0, 2));
        assertEquals(Kind.NONE, tumble.at(209));
    }
    @Test void aPressToldTooSoonAfterAnotherDoesNotCount() {
        Tumble tumble = new Tumble();
        tumble.told(200, 0, 2);
        assertFalse(tumble.told(207, 0, 2));
        assertEquals(Kind.NONE, tumble.at(207));
        assertTrue(tumble.told(210, 0, 2));
        assertEquals(Kind.PERFECT, tumble.at(210));
        assertFalse(tumble.told(230, -1, 2));
        assertFalse(tumble.told(230, 6, 2));
    }

    @Test void whatItLeavesOfTheFall() {
        assertEquals(1, Kind.NONE.damage());
        assertEquals(0.5f, Kind.ROLLED.damage());
        assertEquals(0.2f, Kind.PERFECT.damage());
    }
}
