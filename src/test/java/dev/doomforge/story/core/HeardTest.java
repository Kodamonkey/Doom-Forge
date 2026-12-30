package dev.doomforge.story.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class HeardTest {
    private static final UUID FIRST = new UUID(0, 1);
    private static final UUID SECOND = new UUID(0, 2);
    private static final UUID STRANGER = new UUID(0, 3);
    private static final Heard HEARD = new Heard(Map.of(FIRST, 2, SECOND, 5));

    @Test
    void whoeverDiedGoesOnFromWhereTheyDied() {
        assertEquals(2, HEARD.from(List.of(FIRST)));
        assertEquals(5, HEARD.from(List.of(SECOND)));
    }

    @Test
    void nobodyMissesWhatOnlyAnotherHeard() {
        assertEquals(2, HEARD.from(List.of(SECOND, FIRST)));
        assertEquals(0, HEARD.from(List.of(FIRST, STRANGER)));
        assertEquals(0, HEARD.from(List.of()));
        assertEquals(0, Heard.NOTHING.from(List.of(FIRST)));
    }
}
