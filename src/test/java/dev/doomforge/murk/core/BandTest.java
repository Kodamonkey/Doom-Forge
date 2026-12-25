package dev.doomforge.murk.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class BandTest {
    private static final List<Band> WANTED = List.of(new Band("m:big", 1), new Band("m:small", 5));

    @Test void keepsThoseThatExist() {
        assertEquals(List.of(new Band("m:small", 5)), Band.present(WANTED, "m:small"::equals, "husk"));
    }

    @Test void standsInWhenNoneDoes() {
        assertEquals(List.of(new Band("husk", 4)), Band.present(WANTED, t -> false, "husk"));
        assertEquals(List.of(new Band("husk", 1)), Band.present(List.of(), t -> true, "husk"));
    }
}
