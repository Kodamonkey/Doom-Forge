package dev.doomforge.mobility.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class StanceTest {
    /** It travels by its position: this list may only grow at the end. */
    @Test void theListIsTheOneOfTheDesignInItsOrder() {
        List<String> names = Arrays.stream(Stance.values()).map(Enum::name).toList();
        assertEquals(List.of("NONE", "GLIDE", "LEDGE", "CLIMB_UP", "VAULT", "SLIDE", "ROLL", "WALL_LEFT", "WALL_RIGHT", "CHAIN",
                        "PLUNGE", "PLUNGE_LANDING"),
                names.subList(0, 12));
    }

    @Test void aNumberFromTheNetworkIsAlwaysOne() {
        for (Stance stance : Stance.values()) {
            assertEquals(stance, Stance.byId(stance.ordinal()));
        }
        assertEquals(Stance.NONE, Stance.byId(-1));
        assertEquals(Stance.NONE, Stance.byId(Stance.values().length));
    }
}
