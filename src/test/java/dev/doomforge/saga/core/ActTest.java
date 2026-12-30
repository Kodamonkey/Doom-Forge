package dev.doomforge.saga.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import dev.doomforge.combat.core.Move;
import dev.doomforge.combat.core.twinblades.Form;
import dev.doomforge.saga.core.Act.Kind;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ActTest {
    /** The list of the design. What comes later goes after it. */
    @Test
    void theListOfTheDesignInItsOrder() {
        List<String> names = Arrays.stream(Kind.values()).map(Kind::name).toList();
        List<String> design = List.of(("CHAIN DASH ROLL SLIDE LIFT AIR SLAM PLUNGE WALL NECK ANSWER CHARGED CRITICAL BREAK SILENT HUNG "
                + "FOURTH BOLT REPULSION AEGIS FARNESS CONVERGENCE EDGE BLOW STEP JUST_STEP TUMBLE GLIDE GUARD PARRY JUST_PARRY COVER "
                + "FAREWELL LAND").split(" "));
        assertEquals(design, names.subList(0, design.size()));
    }

    @Test
    void noTwoStrikesAreTheSameAct() {
        Set<Kind> seen = new HashSet<>();
        for (Move move : Move.values()) {
            assertNotNull(Kind.of(move));
            seen.add(Kind.of(move));
        }
        for (Form form : Form.values()) {
            seen.add(Kind.of(form));
        }
        assertEquals(Move.values().length + Form.values().length, seen.size());
        assertEquals(Kind.LIFT, Kind.of(Move.LAUNCH));
        assertEquals(Kind.NECK, Kind.of(Move.THROAT));
        assertEquals(Kind.BREAK, Kind.of(Move.FINISHER));
    }
}
