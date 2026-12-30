package dev.doomforge.playtest.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ShareTest {
    private static final List<Long> LENGTHS = List.of(30L, 10L, 20L, 40L, 5L, 15L);

    private static List<Long> keep(String share) {
        return Share.of(share).of(LENGTHS, Long::longValue);
    }

    @Test
    void withoutAskingItIsEverything() {
        assertEquals(LENGTHS, keep(""));
        assertEquals(LENGTHS, keep("1/1"));
    }

    @Test
    void halvesLastAboutTheSame() {
        assertEquals(List.of(30L, 10L, 20L), keep("1/2"));
        assertEquals(List.of(40L, 5L, 15L), keep("2/2"));
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3, 4, 7, 20})
    void togetherTheyAreAllOfThemOnceAndInOrder(int shares) {
        List<Long> together = new ArrayList<>();
        for (int mine = 1; mine <= shares; mine++) {
            together.addAll(keep(mine + "/" + shares));
        }
        assertEquals(LENGTHS, together);
    }

    /** More games than scenes: whoever plays it has to notice that there is nothing to do. */
    @Test
    void aShareMayBeEmpty() {
        assertEquals(List.of(7L), Share.of("1/2").of(List.of(7L), Long::longValue));
        assertEquals(List.of(), Share.of("2/2").of(List.of(7L), Long::longValue));
        assertEquals(List.of(), Share.of("1/2").of(List.<Long>of(), Long::longValue));
    }

    /** It would play nothing and say that all went well. */
    @ParameterizedTest
    @ValueSource(strings = {"3/2", "0/2", "-1/2", "1/0", "2", "1/2/3", "a/b", "/2"})
    void refusesAShareThatDoesNotExist(String share) {
        assertThrows(IllegalArgumentException.class, () -> Share.of(share));
    }
}
