package dev.doomforge.saga.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.doomforge.path.core.Hint;
import dev.doomforge.path.core.PlaceKind;
import dev.doomforge.progress.core.Ability;
import dev.doomforge.progress.core.EmberSource;
import dev.doomforge.progress.core.Seal;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * What the worlds of the owner already have written in them. These lists are copied by hand from what was released: a
 * name that changes or moves here is something lost there. Only ever add at the end.
 */
class SavedNamesTest {
    private static void begins(List<String> released, Enum<?>[] now) {
        List<String> names = Stream.of(now).map(Enum::name).toList();
        assertEquals(released, names.subList(0, Math.min(released.size(), names.size())));
    }

    @Test
    void theFirstVersionKeepsItsNamesAndTheirOrder() {
        // Exactly three: the door to Vhal counts them.
        assertEquals(List.of("OREN", "YSRA", "GORM"), Stream.of(Seal.values()).map(Enum::name).toList());
        // Exactly these: a gift that became an ability would break the tree and the deed of having it whole.
        assertEquals(List.of("DOUBLE_JUMP", "AIR_DASH", "WALL_JUMP", "ASH_GLIDE", "LONG_BREATH", "FIRM_GUARD",
                "STEADY_PULSE", "PLUNGE", "DEEP_FINISH", "ARCANE_EDGE", "BOLT", "REPULSION", "AEGIS", "FARNESS",
                "CONVERGENCE", "ESSENCE_WELL", "DEEP_FLASK", "DOUBLE_EDGE", "WIND_BLADE", "STEEL_CROSS", "COUNTER_EDGE",
                "EDGE_STORM"), Stream.of(Ability.values()).map(Enum::name).toList());
        begins(List.of("FORGE", "HEART", "KNIGHT", "ARCANIST", "OREN", "YSRA", "GORM", "VHAL"), EmberSource.values());
        begins(List.of("MAP", "SWORD", "DASH", "CRITICAL", "FLASK", "MURK", "ROAD", "FORMS", "GUIDE"), Hint.values());
        assertEquals("bastion", PlaceKind.BASTION.id());
        assertEquals("tower", PlaceKind.TOWER.id());
        assertEquals("foundry", PlaceKind.FOUNDRY.id());
        assertEquals("heart", PlaceKind.HEART.id());
    }

    @Test
    void soDoesTheSaga() {
        begins(List.of("LOOSE_BODY", "SILENT_STRIKE", "BREATH", "BREAK", "WALL_RUN", "FOOTHOLD", "FAREWELL", "EMBER_HEART",
                "CALL", "NECK_LEAP", "FOOTHOLD_SWEEP", "HUNG_CUT", "MOULT", "OPEN_FARNESS", "EMBER_CHAIN", "COVER",
                "WHITE_HEAT", "LEARNT_BLOW"), Gift.values());
        begins(List.of("REBOUND", "TWIN_FALL", "LONG_TRAIL", "RETURNING_EDGE", "BURNING_BREAK", "SKIMMING_FLIGHT",
                "RECOIL", "HOLLOW_STEP"), Node.values());
        begins(List.of("STORY", "GIFTS", "LESSONS", "FOLK", "DEATHS", "TRAVEL"), Section.values());
        begins(List.of("KESHNA", "TOVREL", "BETRAYED", "ENDING", "CALAMO_NAME"), Choice.values());
        begins(List.of("FORGE", "WALL", "BRIDGE"), Site.values());
    }
}
